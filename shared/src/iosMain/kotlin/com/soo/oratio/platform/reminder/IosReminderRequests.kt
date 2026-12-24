package com.soo.oratio.platform.reminder

import com.soo.oratio.feature.reminder.IosRequest
import com.soo.oratio.feature.reminder.IosTrigger
import kotlinx.datetime.number
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound

/**
 * 계획이 정한 [IosRequest]를 iOS의 알림 요청으로 바꾼다(docs/04 §5-1, docs/02 §8-6). 알림 센터는 건드리지 않는
 * 순수한 값 변환이라 앱 번들이 없는 테스트 프로세스에서도 돌 수 있다.
 *
 * - 내용: 제목, 본문, 기본 알림음. 같은 흐름([IosRequest.stream])은 같은 스레드로 묶여 알림 센터에서 함께 보인다.
 *   **배지는 설정하지 않는다**(빨간 배지 금지).
 * - 트리거: [IosTrigger.Daily]는 시·분만 가진 구성요소로 매일 반복하고, [IosTrigger.Dated]는 년·월·일·시·분으로
 *   한 번이다. calendar와 timeZone은 지정하지 않는다. 시간대 없는 구성요소라 알림이 울릴 때의 기기 벽시계를 따른다.
 * - 식별자는 [IosRequest.id]다. 같은 id로 다시 등록하면 iOS가 기존 요청을 교체하므로 두 번 울리지 않는다.
 */
internal fun IosRequest.toNotificationRequest(): UNNotificationRequest {
    // apply로 묶지 않는다: 안쪽에서 title·body가 알림 내용의 값으로 읽혀 이 요청의 문구를 가린다.
    val content = UNMutableNotificationContent()
    content.setTitle(title)
    content.setBody(body)
    content.setThreadIdentifier(stream)
    content.setSound(UNNotificationSound.defaultSound)

    val components = NSDateComponents()
    val repeats = when (trigger) {
        is IosTrigger.Daily -> {
            components.hour = trigger.time.hour.toLong()
            components.minute = trigger.time.minute.toLong()
            true
        }
        is IosTrigger.Dated -> {
            components.year = trigger.at.year.toLong()
            components.month = trigger.at.month.number.toLong()
            components.day = trigger.at.day.toLong()
            components.hour = trigger.at.hour.toLong()
            components.minute = trigger.at.minute.toLong()
            false
        }
    }
    return UNNotificationRequest.requestWithIdentifier(
        id,
        content,
        UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(components, repeats),
    )
}
