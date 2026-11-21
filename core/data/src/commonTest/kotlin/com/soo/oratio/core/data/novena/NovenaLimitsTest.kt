package com.soo.oratio.core.data.novena

import kotlin.test.Test
import kotlin.test.assertTrue

/** docs/02 §8-4 인수 조건 6을 검증한다. 상한은 iOS 대기 알림 64개 예산에 들어간다(예약분은 잠정, F5). */
class NovenaLimitsTest {
    /** 상한은 iOS 대기 알림 예산에 들어간다. */
    @Test
    fun capFitsTheIosPendingNotificationBudget() {
        with(NovenaLimits) {
            // given
            val used = MAX_ACTIVE * ROLLING_DAYS + RESERVED_ANGELUS + RESERVED_ROSARY + RESERVED_SPARE

            // when & then
            assertTrue(used <= IOS_PENDING_NOTIFICATION_LIMIT, "$used pending notifications > $IOS_PENDING_NOTIFICATION_LIMIT")
            assertTrue(MAX_ACTIVE >= 1 && ROLLING_DAYS >= 7, "at least one novena with a week of reminders")
        }
    }

    /** 삼종기도 3개와 묵주기도 1개는 평소 반복 요청 하나씩이고, 날짜 지정으로 바뀔 때의 여유분이 있다. */
    @Test
    fun usualRepeatingRequestsAndSpareRoomAreReserved() {
        with(NovenaLimits) {
            // when & then
            assertTrue(RESERVED_ANGELUS == 3, "삼종기도 6·12·18시")
            assertTrue(RESERVED_ROSARY >= 1, "묵주기도 반복 요청 하나")
            assertTrue(RESERVED_SPARE >= ROLLING_DAYS, "묵주기도 한 흐름이 날짜 지정으로 바뀌어도 들어간다")
        }
    }
}
