package com.soo.oratio.platform.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.soo.oratio.app.AppGraph
import com.soo.oratio.app.AppGraphOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration.Companion.seconds

/**
 * 알림 알람과 시스템 방송을 받는다(docs/04 §5-1, docs/02 §8-6 임시 규칙 P4).
 *
 * - [ACTION_ALARM]: 알람이 울렸다. 데이터를 다시 읽어 계획하고, 정해 둔 시각의 알림을 올리고, 다음 알람을 건다.
 * - 그 밖의 액션(재부팅, 앱 업데이트, 시각·시간대 변경, 정확한 알람 권한 변경): 알람이 사라졌거나 어긋났을 수 있으니
 *   계획을 다시 올린다.
 *
 * 앱 화면 없이 프로세스만 깨어날 수 있어서 [AppGraphOwner]인 Application의 그래프를 쓴다(DataStore는 프로세스당
 * 인스턴스가 하나여야 하므로 리시버가 그래프를 따로 만들지 않는다). 알람 사슬이 끊기면 모든 알림이 멈추므로 어느
 * 경로의 예외도 밖으로 내보내지 않고, 끝나면 반드시 [BroadcastReceiver.PendingResult.finish]를 부른다.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val owner = context.applicationContext as? AppGraphOwner ?: return
        val action = intent.action
        val scheduledAt = intent.getStringExtra(EXTRA_SCHEDULED_AT)
        val pendingResult = goAsync()
        scope.launch {
            try {
                withTimeout(TIMEOUT) { handle(owner.graph, action, scheduledAt) }
            } catch (e: Exception) {
                Log.w(LOG_TAG, "reminder receiver failed: action=$action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handle(graph: AppGraph, action: String?, scheduledAtText: String?) {
        val scheduledAt = scheduledAtOf(action, scheduledAtText)
        if (scheduledAt == null) {
            graph.reminders.sync()
            return
        }
        val notifier = graph.notifier as? AndroidReminderNotifier
        try {
            graph.reminders.onAlarm(scheduledAt) { due ->
                // 알림 하나가 실패해도 나머지는 올린다.
                due.forEach { reminder ->
                    runCatching { notifier?.post(reminder) }
                        .onFailure { Log.w(LOG_TAG, "reminder post failed: id=${reminder.id}", it) }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // 데이터를 읽지 못해 다음 알람을 걸지 못했을 수 있다: 한 번 더 계획해 건다.
            Log.w(LOG_TAG, "reminder alarm failed, syncing again", e)
            graph.reminders.sync()
        }
    }

    internal companion object {
        /** 알람이 울렸을 때의 액션. [EXTRA_SCHEDULED_AT]이 함께 실린다. */
        const val ACTION_ALARM = "com.soo.oratio.reminder.ALARM"

        /** 그 알람을 건 알림 시각(현지 `LocalDateTime`의 ISO 문자열). */
        const val EXTRA_SCHEDULED_AT = "scheduledAt"

        private const val LOG_TAG = "Oratio"

        /** goAsync()로 쓸 수 있는 시간(약 10초)이 다 가기 전에 끝낸다. */
        private val TIMEOUT = 9.seconds

        /** 리시버 인스턴스는 방송마다 새로 생기므로 프로세스 범위로 둔다. */
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}

/**
 * 방송에서 알람이 걸렸던 알림 시각을 읽는다. [AndroidReminderNotifier]가 [LocalDateTime.toString]으로 실은 ISO
 * 문자열이다. 알람이 아니거나 시각이 없거나 읽을 수 없으면 null이고, 그때는 다음 알람이라도 걸 수 있게 계획을
 * 다시 올린다(알람 사슬을 잇는다).
 */
internal fun scheduledAtOf(action: String?, text: String?): LocalDateTime? =
    text?.takeIf { action == ReminderReceiver.ACTION_ALARM }
        ?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
