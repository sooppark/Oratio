package com.soo.oratio.platform.reminder

import com.soo.oratio.core.data.novena.NovenaLimits
import com.soo.oratio.feature.reminder.Reminder
import com.soo.oratio.feature.reminder.packForIos
import com.soo.oratio.platform.NotificationSettingsTarget
import com.soo.oratio.platform.ReminderNotifier
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.LocalDateTime
import platform.Foundation.NSError
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSettings
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume
import kotlin.experimental.ExperimentalNativeApi

/**
 * `UNUserNotificationCenter`에 알림 계획을 올리는 [ReminderNotifier](docs/04 §5-1). 무엇을 알릴지는 정하지 않고
 * [packForIos]가 묶어 준 요청을 그대로 등록한다. 알림 센터의 delegate는 두지 않는다 — 앱이 열려 있는 동안에는
 * 배너를 띄우지 않는 기본 동작이다(docs/02 §8-6 P7).
 *
 * 알림 센터는 쓸 때마다 가져온다. 앱 번들이 없는 프로세스(테스트)에서는 알림 센터를 쓸 수 없으므로, 이 객체를
 * 만드는 것만으로는 알림 센터에 닿지 않게 한다.
 */
internal class IosReminderNotifier : ReminderNotifier {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    @OptIn(ExperimentalNativeApi::class)
    override suspend fun schedule(reminders: List<Reminder>, now: LocalDateTime) {
        val desired = packForIos(reminders, now)
        val wanted = desired.mapTo(HashSet()) { it.id }
        val before = pendingIds()
        val stale = before.filter { it !in wanted }
        // 보통은 먼저 더하고 나중에 지운다. 같은 identifier는 교체되고 알림이 비는 순간이 없다. 다만 새 id까지 더하면
        // 대기 한도를 넘는 경우에는 먼저 지운다 — 넘으면 iOS가 가장 늦게 울릴 요청부터 조용히 버려서, 곧 지울 요청은
        // 남고 새 요청이 버려질 수 있다.
        val known = before.toHashSet()
        val overflows = before.size + desired.count { it.id !in known } > NovenaLimits.IOS_PENDING_NOTIFICATION_LIMIT
        if (overflows) removePending(stale)
        for (request in desired) {
            val error = awaitHandler<NSError?> { center.addNotificationRequest(request.toNotificationRequest(), it) }
            // 한 요청이 실패해도 나머지는 계속 올린다. 빠진 것은 다음 동기화(앱 시작·복귀)가 다시 채운다.
            if (error != null && Platform.isDebugBinary) {
                println("Oratio reminders add failed id=${request.id} error=${error.localizedDescription}")
            }
        }
        if (!overflows) removePending(stale)
        // 기기 확인을 위한 시뮬레이터 증거. 적용이 끝난 뒤의 대기 목록을 다시 읽어 남긴다.
        if (Platform.isDebugBinary) {
            val pending = pendingIds().sorted()
            println("Oratio reminders pending=${pending.size} ids=$pending")
        }
    }

    override suspend fun notificationsAllowed(): Boolean {
        val settings = awaitHandler<UNNotificationSettings?> { center.getNotificationSettingsWithCompletionHandler(it) }
        return when (settings?.authorizationStatus) {
            UNAuthorizationStatusAuthorized, UNAuthorizationStatusProvisional, UNAuthorizationStatusEphemeral -> true
            else -> false
        }
    }

    override fun canRingOnTime(): Boolean = true

    /**
     * 알림 허용은 이 앱의 알림 설정(iOS 15.4+의 전용 주소, 앱은 iOS 16 이상)을 바로 연다. 정확한 알람은 Android에만
     * 있어서 그 target은 이 앱의 일반 설정을 연다.
     */
    override fun openSettings(target: NotificationSettingsTarget) {
        val address = when (target) {
            NotificationSettingsTarget.NOTIFICATIONS -> UIApplicationOpenNotificationSettingsURLString
            NotificationSettingsTarget.EXACT_ALARM -> UIApplicationOpenSettingsURLString
        }
        val url = NSURL.URLWithString(address) ?: return
        dispatch_async(dispatch_get_main_queue()) {
            UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any?>(), completionHandler = null)
        }
    }

    private fun removePending(ids: List<String>) {
        if (ids.isNotEmpty()) center.removePendingNotificationRequestsWithIdentifiers(ids)
    }

    private suspend fun pendingIds(): List<String> =
        awaitHandler<List<*>?> { center.getPendingNotificationRequestsWithCompletionHandler(it) }
            .orEmpty()
            .mapNotNull { (it as? UNNotificationRequest)?.identifier }
}

/** 완료 핸들러를 받는 UserNotifications 호출을 중단 함수로 바꾼다. 핸들러는 임의의 스레드에서 한 번 불린다. */
private suspend fun <T> awaitHandler(call: (handler: (T) -> Unit) -> Unit): T =
    suspendCancellableCoroutine { continuation ->
        call { value -> if (continuation.isActive) continuation.resume(value) }
    }
