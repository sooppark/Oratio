package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 묵주기도의 기도일 규칙(docs/02 §8-3 결정). 날짜는 손으로 계산했고, 서울 시간에 경계는 03:00이다. */
class RosaryDaysTest {

    @Test
    fun defaultSetFollowsThePrayerDayNotTheCalendarDate() {
        // when & then
        // 2026-10-03은 토요일이지만 01:00에는 기도일이 아직 금요일 10-02이다.
        assertEquals(RosaryMystery.SORROWFUL, defaultMystery(snapshotAt("2026-10-03T01:00")))
        assertEquals(RosaryMystery.JOYFUL, defaultMystery(snapshotAt("2026-10-03T03:00")))
        assertEquals(RosaryMystery.LUMINOUS, defaultMystery(snapshotAt("2026-10-08T12:00")))
        assertEquals(RosaryMystery.GLORIOUS, defaultMystery(snapshotAt("2026-10-05T02:59"))) // 월요일 새벽 = 일요일
    }

    @Test
    fun userChoiceThenRequestedThenDefault() {
        // given
        val friday = snapshotAt("2026-10-02T20:00")

        // when & then
        assertEquals(RosaryMystery.SORROWFUL, chosenMystery(userChoice = null, requested = null, snapshot = friday))
        assertEquals(RosaryMystery.LUMINOUS, chosenMystery(userChoice = null, requested = RosaryMystery.LUMINOUS, snapshot = friday))
        assertEquals(RosaryMystery.GLORIOUS, chosenMystery(userChoice = RosaryMystery.GLORIOUS, requested = RosaryMystery.LUMINOUS, snapshot = friday))
    }

    @Test
    fun resumingOnAnotherPrayerDayMovesTheRecordToThatDay() {
        // given
        val fromFriday = RosaryProgress(RosaryMystery.SORROWFUL, section = 2, bead = 4, prayerDay = LocalDate(2026, 10, 2))

        // when & then
        assertEquals(LocalDate(2026, 10, 4), redatedDay(fromFriday, snapshotAt("2026-10-04T08:00")))
        // 일요일 01:00은 아직 토요일의 기도이다.
        assertEquals(LocalDate(2026, 10, 3), redatedDay(fromFriday, snapshotAt("2026-10-04T01:00")))
        // 시계를 목요일로 되돌린 경우: 더 이른 날이라도 화면에 보이는 날에 기록한다.
        assertEquals(LocalDate(2026, 10, 1), redatedDay(fromFriday, snapshotAt("2026-10-01T20:00")))
    }

    @Test
    fun resumingOnTheSamePrayerDayKeepsTheDay() {
        // given: 토요일 02:50에 시작한다. 금요일의 기도이고 십자가 자리이다.
        val started = newProgress(RosaryMystery.SORROWFUL, snapshotAt("2026-10-03T02:50"))
        assertEquals(RosaryProgress(RosaryMystery.SORROWFUL, RosarySection.OPENING, 0, LocalDate(2026, 10, 2)), started)

        // when & then
        // 경계 전인 02:58에 이어 바쳐도 금요일의 기도로 남는다.
        assertNull(redatedDay(started, snapshotAt("2026-10-03T02:58")))
    }
}
