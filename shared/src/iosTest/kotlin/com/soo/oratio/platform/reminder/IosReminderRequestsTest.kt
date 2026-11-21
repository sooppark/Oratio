package com.soo.oratio.platform.reminder

import com.soo.oratio.feature.reminder.IosRequest
import com.soo.oratio.feature.reminder.IosTrigger
import com.soo.oratio.feature.reminder.ReminderKind
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import platform.Foundation.NSDateComponentUndefined
import platform.UserNotifications.UNCalendarNotificationTrigger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [toNotificationRequest]가 계획의 [IosRequest]를 iOS 알림 요청으로 바르게 바꾸는지 본다. 알림 센터에는 닿지
 * 않는 값 변환이라 앱 번들이 없는 테스트 프로세스에서 돈다(`UNUserNotificationCenter` 자체는 쓰지 않는다).
 */
class IosReminderRequestsTest {

    private fun request(id: String, stream: String, trigger: IosTrigger) = IosRequest(
        id = id,
        kind = ReminderKind.ROSARY,
        stream = stream,
        trigger = trigger,
        title = "묵주기도",
        body = "오늘도 잠시 함께해요.",
    )

    /** 두 종류의 요청 모두 식별자·제목·본문·스레드·기본 알림음이 담기고 배지는 비어 있다(빨간 배지 금지). */
    @Test
    fun contentCarriesTextAndThreadWithDefaultSoundAndNoBadge() {
        // given
        val requests = listOf(
            request("rosary", "rosary", IosTrigger.Daily(LocalTime(20, 30))),
            request("rosary-2026-04-05", "rosary", IosTrigger.Dated(LocalDateTime(2026, 4, 5, 20, 30))),
        )

        for (request in requests) {
            // when
            val converted = request.toNotificationRequest()

            // then
            assertEquals(request.id, converted.identifier)
            assertEquals(request.title, converted.content.title)
            assertEquals(request.body, converted.content.body)
            assertEquals(request.stream, converted.content.threadIdentifier)
            assertNotNull(converted.content.sound)
            assertNull(converted.content.badge)
        }
    }

    /** 매일 반복 요청은 시·분만 가진 구성요소로 반복하고, 날짜와 calendar·timeZone은 지정하지 않는다. */
    @Test
    fun dailyRequestRepeatsEveryDayWithOnlyHourAndMinute() {
        // given: 시와 분이 달라야 서로 바뀐 것을 잡아낸다.
        val request = request("rosary", "rosary", IosTrigger.Daily(LocalTime(20, 30)))

        // when
        val trigger = assertIs<UNCalendarNotificationTrigger>(request.toNotificationRequest().trigger)

        // then
        val components = trigger.dateComponents
        assertTrue(trigger.repeats)
        assertEquals(20L, components.hour)
        assertEquals(30L, components.minute)
        assertEquals(NSDateComponentUndefined, components.year)
        assertEquals(NSDateComponentUndefined, components.month)
        assertEquals(NSDateComponentUndefined, components.day)
        assertNull(components.calendar)
        assertNull(components.timeZone)
    }

    /** 날짜 지정 요청은 년·월·일·시·분으로 한 번만 울리고, calendar·timeZone은 지정하지 않는다. */
    @Test
    fun datedRequestFiresOnceAtTheGivenMinute() {
        // given: 월·일이 한 자리여야 월이 0부터 세어진 것을 잡아낸다.
        val request = request("rosary-2026-04-05", "rosary", IosTrigger.Dated(LocalDateTime(2026, 4, 5, 6, 15)))

        // when
        val trigger = assertIs<UNCalendarNotificationTrigger>(request.toNotificationRequest().trigger)

        // then
        val components = trigger.dateComponents
        assertFalse(trigger.repeats)
        assertEquals(2026L, components.year)
        assertEquals(4L, components.month)
        assertEquals(5L, components.day)
        assertEquals(6L, components.hour)
        assertEquals(15L, components.minute)
        assertNull(components.calendar)
        assertNull(components.timeZone)
    }
}
