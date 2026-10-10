package io.github.sooppark.oratio.core.data.novena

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
}
