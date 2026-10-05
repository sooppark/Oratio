package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.time.PrayerDay
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Prayer-day rules of a rosary (docs/02 §8-3 결정); dates computed by hand, Seoul, boundary 03:00. */
class RosaryDaysTest {

    @Test
    fun defaultSetFollowsThePrayerDayNotTheCalendarDate() {
        // 2026-10-03 is a Saturday; at 01:00 the prayer day is still Friday 10-02.
        assertEquals(RosaryMystery.SORROWFUL, defaultMystery(snapshotAt("2026-10-03T01:00")))
        assertEquals(RosaryMystery.JOYFUL, defaultMystery(snapshotAt("2026-10-03T03:00")))
        assertEquals(RosaryMystery.LUMINOUS, defaultMystery(snapshotAt("2026-10-08T12:00")))
        assertEquals(RosaryMystery.GLORIOUS, defaultMystery(snapshotAt("2026-10-05T02:59"))) // Monday night = Sunday
    }

    @Test
    fun userChoiceThenRequestedThenDefault() {
        val friday = snapshotAt("2026-10-02T20:00")
        assertEquals(RosaryMystery.SORROWFUL, chosenMystery(userChoice = null, requested = null, snapshot = friday))
        assertEquals(RosaryMystery.LUMINOUS, chosenMystery(userChoice = null, requested = RosaryMystery.LUMINOUS, snapshot = friday))
        assertEquals(RosaryMystery.GLORIOUS, chosenMystery(userChoice = RosaryMystery.GLORIOUS, requested = RosaryMystery.LUMINOUS, snapshot = friday))
    }

    @Test
    fun resumingOnALaterPrayerDayMovesTheRecordToThatDay() {
        val fromFriday = RosaryProgress(RosaryMystery.SORROWFUL, section = 2, bead = 4, prayerDay = LocalDate(2026, 10, 2))
        assertEquals(LocalDate(2026, 10, 4), redatedDay(fromFriday, snapshotAt("2026-10-04T08:00")))
        // Sunday 01:00 is still Saturday's prayer.
        assertEquals(LocalDate(2026, 10, 3), redatedDay(fromFriday, snapshotAt("2026-10-04T01:00")))
    }

    @Test
    fun resumingOnTheSamePrayerDayKeepsTheDay() {
        // Started at 02:50 on Saturday: Friday's prayer, at the cross.
        val started = newProgress(RosaryMystery.SORROWFUL, snapshotAt("2026-10-03T02:50"))
        assertEquals(RosaryProgress(RosaryMystery.SORROWFUL, RosarySection.OPENING, 0, LocalDate(2026, 10, 2)), started)
        // Resumed at 02:58, still before the boundary: it stays Friday's.
        assertNull(redatedDay(started, snapshotAt("2026-10-03T02:58")))
    }

    private fun snapshotAt(local: String): TodaySnapshot {
        val dateTime = LocalDateTime.parse(local)
        val boundary = LocalTime(3, 0)
        return TodaySnapshot(dateTime.date, PrayerDay.of(dateTime, boundary), TimeZone.of("Asia/Seoul"), boundary)
    }
}
