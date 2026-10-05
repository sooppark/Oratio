package io.github.sooppark.oratio.core.data.novena

import kotlin.test.Test
import kotlin.test.assertTrue

/** docs/02 §8-4 acceptance 6: the cap fits the iOS budget of 64 pending notifications (reserves provisional, F5). */
class NovenaLimitsTest {
    @Test
    fun capFitsTheIosPendingNotificationBudget() {
        with(NovenaLimits) {
            val used = MAX_ACTIVE * ROLLING_DAYS + RESERVED_ANGELUS + RESERVED_ROSARY + RESERVED_SPARE
            assertTrue(used <= IOS_PENDING_NOTIFICATION_LIMIT, "$used pending notifications > $IOS_PENDING_NOTIFICATION_LIMIT")
            assertTrue(MAX_ACTIVE >= 1 && ROLLING_DAYS >= 7, "at least one novena with a week of reminders")
        }
    }
}
