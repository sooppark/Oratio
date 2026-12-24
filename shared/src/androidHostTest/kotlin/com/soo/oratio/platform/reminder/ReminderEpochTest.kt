package com.soo.oratio.platform.reminder

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * 기기의 현지 벽시계 시각이 알람·알림의 epoch 밀리초가 되는 변환을 확인한다. 기대값은 코드와 같은 변환을 쓰지 않고
 * UTC 시각 문자열에서 만든다.
 */
class ReminderEpochTest {

    /** 서울은 UTC+9이고 서머타임이 없다. 아침 6시는 전날 21시(UTC)다. */
    @Test
    fun seoulWallClockBecomesEpochMillis() {
        // given
        val at = LocalDateTime(2026, 11, 22, 6, 0)

        // when
        val millis = at.toEpochMillis(TimeZone.of("Asia/Seoul"))

        // then
        assertEquals(Instant.parse("2026-11-21T21:00:00Z").toEpochMilliseconds(), millis)
    }

    /** 뉴욕은 겨울에 UTC−5, 여름(서머타임)에 UTC−4다. 같은 벽시계 6시가 계절마다 다른 순간이 된다. */
    @Test
    fun newYorkWallClockFollowsDaylightSavingTime() {
        // given
        val newYork = TimeZone.of("America/New_York")

        // when & then
        assertEquals(
            Instant.parse("2026-11-22T11:00:00Z").toEpochMilliseconds(),
            LocalDateTime(2026, 11, 22, 6, 0).toEpochMillis(newYork),
        )
        assertEquals(
            Instant.parse("2026-07-04T10:00:00Z").toEpochMilliseconds(),
            LocalDateTime(2026, 7, 4, 6, 0).toEpochMillis(newYork),
        )
    }
}
