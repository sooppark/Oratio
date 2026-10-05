package io.github.sooppark.oratio.core.data.novena

/**
 * How many novenas may run at once (docs/02 §8-4: "동시 진행 개수 상한은 iOS 알림 예산에 맞춰"),
 * from the iOS budget of pending local notifications (docs/04 §5-1).
 *
 * The reserve constants are **provisional, owned by F5** (reminders): F5 needs dated, rolling
 * requests for the rosary too, because a reminder already answered that day must be cancelled
 * without cancelling the following days (review S2). Budget: 4 novenas × 12 days + 3 + 7 + 4 = 62 ≤ 64.
 */
object NovenaLimits {
    /** iOS keeps at most 64 pending local notifications per app. */
    const val IOS_PENDING_NOTIFICATION_LIMIT: Int = 64

    /** 삼종기도 6·12·18시: three repeating triggers (provisional, F5). */
    const val RESERVED_ANGELUS: Int = 3

    /** 묵주기도: one week of dated reminders (provisional, F5). */
    const val RESERVED_ROSARY: Int = 7

    /** Headroom for F5 (e.g. the 부활 삼종기도 switch) (provisional, F5). */
    const val RESERVED_SPARE: Int = 4

    /** Dated reminders queued per novena, refilled when the app starts (provisional, F5). */
    const val ROLLING_DAYS: Int = 12

    /** Novenas that may be active at once ([Novena.isActive]). */
    const val MAX_ACTIVE: Int = 4
}
