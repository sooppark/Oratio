package com.soo.oratio.platform.reminder

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.soo.oratio.feature.reminder.Reminder
import com.soo.oratio.platform.NotificationSettingsTarget
import com.soo.oratio.platform.ReminderNotifier
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/** 알람을 거는 방식. 순수 함수 [alarmMode]가 고른다. */
internal enum class AlarmMode {
    /** 정한 시각에 울린다. Doze 중에도 울린다(`setExactAndAllowWhileIdle`). */
    EXACT,

    /**
     * 시스템이 정한 시각보다 미룰 수 있지만 Doze 중에도 울린다(`setAndAllowWhileIdle`). 미룰 수 있는 상한은 알람까지
     * 남은 시간의 0.75배이고 최대 한 시간이다(에뮬레이터 `dumpsys alarm`의 window로 확인). `setWindow`는 Doze에서
     * 다음 유지보수 창까지 미뤄져 아침 알림이 크게 밀릴 수 있어서 쓰지 않는다(docs/02 §8-6 임시 규칙 P5).
     */
    INEXACT_IDLE,
}

/**
 * API [sdkInt]에서 알람을 거는 방식(docs/04 §5-1). 정확한 알람 권한은 Android 12(API 31)부터 있으므로 그보다
 * 낮으면 늘 [AlarmMode.EXACT]이고, 31 이상이면 [canScheduleExact]일 때만 [AlarmMode.EXACT]이다.
 */
internal fun alarmMode(sdkInt: Int, canScheduleExact: Boolean): AlarmMode =
    if (sdkInt < Build.VERSION_CODES.S || canScheduleExact) AlarmMode.EXACT else AlarmMode.INEXACT_IDLE

/** 기기의 현지 벽시계 시각을 epoch 밀리초로 바꾼다. 알람과 알림 시각이 이 값을 쓴다. */
internal fun LocalDateTime.toEpochMillis(zone: TimeZone = TimeZone.currentSystemDefault()): Long =
    toInstant(zone).toEpochMilliseconds()

/**
 * [ReminderNotifier]의 Android 실행기(docs/04 §5-1, docs/02 §8-6 임시 규칙 P4·P5). 알람은 계획에서 가장 이른
 * 다음 알림에 하나만 건다. 울리면 [ReminderReceiver]가 깨어나 데이터를 다시 읽어 계획하고 [post]로 알림을
 * 올린 뒤 다음 알람을 건다. 고정된 PendingIntent 하나(같은 요청 코드·액션)라서 다시 걸면 교체되고, 알림이
 * 두 번 울릴 알람이 남는 일이 없다.
 *
 * 채널은 시작할 때 만든다. 알림 권한을 요청하거나 첫 알림이 올라가기 전에도 시스템 설정의 알림 화면에
 * 채널이 미리 보인다.
 *
 * @param context 애플리케이션 컨텍스트(그래프가 프로세스보다 오래 살기 때문이다).
 * @param smallIconRes 상태 막대용 단색 아이콘.
 */
internal class AndroidReminderNotifier(
    private val context: Context,
    private val smallIconRes: Int,
) : ReminderNotifier {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    init {
        createChannels()
    }

    override suspend fun schedule(reminders: List<Reminder>, now: LocalDateTime) {
        val next = reminders.filter { it.at > now }.minByOrNull { it.at }
        if (next == null) {
            // 걸린 알람이 없으면 NO_CREATE가 null을 돌려주므로 아무것도 만들지 않는다.
            PendingIntent.getBroadcast(context, ALARM_REQUEST_CODE, alarmIntent(), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
                ?.let { alarms.cancel(it) }
            logDebug("reminders next=none")
            return
        }
        val triggerAt = next.at.toEpochMillis()
        val operation = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            alarmIntent().putExtra(ReminderReceiver.EXTRA_SCHEDULED_AT, next.at.toString()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        var mode = alarmMode(Build.VERSION.SDK_INT, canScheduleExact = canRingOnTime())
        if (mode == AlarmMode.EXACT) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            } catch (_: SecurityException) {
                // 권한을 읽은 뒤에 사용자가 거두었다. 몇 분 어긋나도 울리는 알람으로 다시 건다.
                mode = AlarmMode.INEXACT_IDLE
            }
        }
        if (mode == AlarmMode.INEXACT_IDLE) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
        }
        logDebug("reminders next=${next.id} at=$triggerAt mode=$mode")
    }

    /** API 33+에서는 POST_NOTIFICATIONS를 거부해도 false로 나온다. */
    override suspend fun notificationsAllowed(): Boolean = notifications.areNotificationsEnabled()

    override fun canRingOnTime(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    override fun openSettings(target: NotificationSettingsTarget) {
        val appUri = Uri.fromParts("package", context.packageName, null)
        val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appUri)
        val intent = when (target) {
            NotificationSettingsTarget.NOTIFICATIONS ->
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            // 알람 및 리마인더 화면은 Android 12부터 있다. 그 아래에서는 정확한 알람을 따로 허용할 필요가 없다.
            NotificationSettingsTarget.EXACT_ALARM ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, appUri) else appDetails
        }
        // 애플리케이션 컨텍스트에서 액티비티를 시작하므로 NEW_TASK가 필요하다.
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            // 이 기기에 그 설정 화면이 없다: 앱 상세 설정에서 직접 찾게 한다.
            context.startActivity(appDetails.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /**
     * [reminder]를 알림으로 올린다([ReminderReceiver]가 부른다). 같은 흐름의 지우지 않은 알림은 태그와 id가 같아
     * 새 알림이 교체한다. 알림이 막혀 있으면 올리지 않는다. 누르면 앱만 연다(임시 규칙 P7).
     */
    fun post(reminder: Reminder) {
        if (!notifications.areNotificationsEnabled()) return
        // 사용자가 시스템 설정에서 채널을 지웠을 수 있다. 같은 id로 만들면 되살아난다.
        createChannels()
        val openApp = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.let { PendingIntent.getActivity(context, OPEN_APP_REQUEST_CODE, it, PendingIntent.FLAG_IMMUTABLE) }
        val notification = Notification.Builder(context, channelFor(reminder.kind).id)
            .setSmallIcon(smallIconRes)
            .setContentTitle(reminder.title)
            .setContentText(reminder.body)
            // 알람이 늦게 울려도 알림에는 정해 둔 시각이 보인다.
            .setWhen(reminder.at.toEpochMillis())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(openApp)
            .build()
        notifications.notify(reminder.stream, NOTIFICATION_ID, notification)
    }

    /** 채널 셋을 만든다. 이미 있으면 이름과 설명만 갱신되고 사용자가 바꾼 설정은 그대로다. */
    private fun createChannels() {
        notifications.createNotificationChannels(
            ReminderChannel.entries.map { channel ->
                NotificationChannel(channel.id, channel.label, NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = channel.description
                    // 빨간 배지를 쓰지 않는다(docs/02 §8-6).
                    setShowBadge(false)
                }
            },
        )
    }

    private fun alarmIntent(): Intent = Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_ALARM)

    /** 에뮬레이터 logcat 확인용이라 디버그 빌드에서만 남긴다. */
    private fun logDebug(message: String) {
        if (debuggable) Log.d(LOG_TAG, message)
    }

    private companion object {
        const val LOG_TAG = "Oratio"
        const val ALARM_REQUEST_CODE = 1
        const val OPEN_APP_REQUEST_CODE = 2

        /** 같은 흐름은 태그(흐름 이름)가 같으므로 id는 하나로 둔다. */
        const val NOTIFICATION_ID = 0
    }
}
