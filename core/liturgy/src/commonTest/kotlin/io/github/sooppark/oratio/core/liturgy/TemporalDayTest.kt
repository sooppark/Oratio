package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.TemporalDay.Advent
import io.github.sooppark.oratio.core.liturgy.TemporalDay.ChristmasOctave
import io.github.sooppark.oratio.core.liturgy.TemporalDay.ChristmasTime
import io.github.sooppark.oratio.core.liturgy.TemporalDay.Easter
import io.github.sooppark.oratio.core.liturgy.TemporalDay.EasterOctave
import io.github.sooppark.oratio.core.liturgy.TemporalDay.HolyWeek
import io.github.sooppark.oratio.core.liturgy.TemporalDay.Lent
import io.github.sooppark.oratio.core.liturgy.TemporalDay.Ordinary
import kotlinx.datetime.DayOfWeek.FRIDAY
import kotlinx.datetime.DayOfWeek.MONDAY
import kotlinx.datetime.DayOfWeek.SATURDAY
import kotlinx.datetime.DayOfWeek.SUNDAY
import kotlinx.datetime.DayOfWeek.THURSDAY
import kotlinx.datetime.DayOfWeek.TUESDAY
import kotlinx.datetime.DayOfWeek.WEDNESDAY
import kotlin.test.Test
import kotlin.test.assertEquals

/** The day of the Proper of Time (temporal cycle) of a date: week, weekday and the part of the year. */
class TemporalDayTest {

    @Test
    fun designFixtures2026() {
        // [derived] week formulas of docs/04 §7-6 and the design, checked by hand (2026-10-03).
        assertTemporal("2026-09-28", Ordinary(26, MONDAY)) // docs/04 §8-3 연중 제26주간 월요일
        assertTemporal("2026-05-25", Ordinary(8, MONDAY)) // docs/04 §8-3 제7주간 생략
        assertTemporal("2026-02-17", Ordinary(6, TUESDAY)) // docs/04 §8-3 전반부 마지막
        assertTemporal("2026-07-05", Ordinary(14, SUNDAY))
        assertTemporal("2026-09-20", Ordinary(25, SUNDAY))
        assertTemporal("2026-11-22", Ordinary(34, SUNDAY)) // 그리스도왕 = 연중 제34주일
        assertTemporal("2026-12-17", Advent(3, THURSDAY, decemberDay = 17))
        assertTemporal("2026-03-17", Lent(4, TUESDAY))
        assertTemporal("2026-04-24", Easter(3, FRIDAY))
    }

    @Test
    fun eachPartOfTheYear2026() {
        assertTemporal("2026-01-01", ChristmasOctave(8, THURSDAY))
        assertTemporal("2026-01-02", ChristmasTime(januaryDay = 2, afterEpiphany = false, dayOfWeek = FRIDAY))
        assertTemporal("2026-01-04", ChristmasTime(januaryDay = 4, afterEpiphany = false, dayOfWeek = SUNDAY)) // 공현
        assertTemporal("2026-01-05", ChristmasTime(januaryDay = 5, afterEpiphany = true, dayOfWeek = MONDAY))
        assertTemporal("2026-01-11", ChristmasTime(januaryDay = 11, afterEpiphany = true, dayOfWeek = SUNDAY)) // 세례
        assertTemporal("2026-01-12", Ordinary(1, MONDAY))
        assertTemporal("2026-01-18", Ordinary(2, SUNDAY))
        assertTemporal("2026-02-18", Lent(0, WEDNESDAY)) // 재의 수요일
        assertTemporal("2026-02-19", Lent(0, THURSDAY))
        assertTemporal("2026-02-21", Lent(0, SATURDAY))
        assertTemporal("2026-02-22", Lent(1, SUNDAY))
        assertTemporal("2026-03-28", Lent(5, SATURDAY))
        assertTemporal("2026-03-29", HolyWeek(SUNDAY)) // 성지 주일
        assertTemporal("2026-03-30", HolyWeek(MONDAY))
        assertTemporal("2026-04-04", HolyWeek(SATURDAY))
        assertTemporal("2026-04-05", EasterOctave(SUNDAY))
        assertTemporal("2026-04-08", EasterOctave(WEDNESDAY))
        assertTemporal("2026-04-11", EasterOctave(SATURDAY))
        assertTemporal("2026-04-12", Easter(2, SUNDAY))
        assertTemporal("2026-05-24", Easter(8, SUNDAY)) // 성령 강림
        assertTemporal("2026-11-28", Ordinary(34, SATURDAY))
        assertTemporal("2026-11-29", Advent(1, SUNDAY, decemberDay = null))
        assertTemporal("2026-12-16", Advent(3, WEDNESDAY, decemberDay = null))
        assertTemporal("2026-12-20", Advent(4, SUNDAY, decemberDay = null)) // a Sunday is never "December 20"
        assertTemporal("2026-12-24", Advent(4, THURSDAY, decemberDay = 24))
        assertTemporal("2026-12-25", ChristmasOctave(1, FRIDAY))
        assertTemporal("2026-12-29", ChristmasOctave(5, TUESDAY))
        assertTemporal("2026-12-31", ChristmasOctave(7, THURSDAY))
    }

    @Test
    fun weekProperty() {
        assertEquals(26, LiturgicalCalendar.dayOf(date("2026-09-28")).week)
        assertEquals(0, LiturgicalCalendar.dayOf(date("2026-02-19")).week)
        assertEquals(1, LiturgicalCalendar.dayOf(date("2026-04-08")).week) // Easter octave = Easter week 1
        assertEquals(null, LiturgicalCalendar.dayOf(date("2026-03-30")).week) // Holy Week has no number
        assertEquals(null, LiturgicalCalendar.dayOf(date("2026-12-29")).week)
        assertEquals(null, LiturgicalCalendar.dayOf(date("2026-01-05")).week)
    }

    @Test
    fun baptismOnMondayStartsOrdinaryTimeOnTuesdayInWeek1() {
        // 2024: Epiphany 1/7, Baptism Monday 1/8 → Tuesday 1/9 is week 1; Sunday 1/14 is week 2.
        assertTemporal("2024-01-08", ChristmasTime(januaryDay = 8, afterEpiphany = true, dayOfWeek = MONDAY))
        assertTemporal("2024-01-09", Ordinary(1, TUESDAY))
        assertTemporal("2024-01-14", Ordinary(2, SUNDAY))
    }

    @Test
    fun yearsWithAndWithoutASkippedOrdinaryWeek() {
        // [derived] 2026 skips week 7 (Feb 17 = week 6, May 25 = week 8). 2025: Mar 4 = week 8, Jun 9 = week 10.
        assertTemporal("2025-03-04", Ordinary(8, TUESDAY))
        assertTemporal("2025-06-09", Ordinary(10, MONDAY))
    }

    @Test
    fun weeksStayInRangeAndAdvanceOnlyOnSundays() {
        // Every supported year runs in CalendarSweepTest; a short range here.
        for (year in SeasonBoundaryTest.SAMPLE_YEARS) checkWeeks(year, LiturgicalCalendar.daysIn(year))
    }

    private fun assertTemporal(iso: String, expected: TemporalDay) {
        assertEquals(expected, LiturgicalCalendar.dayOf(date(iso)).temporal, "temporal($iso)")
    }

    internal companion object {
        /** Week ranges (Advent 1–4, Lent 0–5, Easter 2–8, OT 1–34), weeks change only on Sundays, OT ends with week 34. */
        fun checkWeeks(year: Int, days: List<LiturgicalDay>) {
            val ranges = mapOf(Advent::class to 1..4, Lent::class to 0..5, Easter::class to 2..8, Ordinary::class to 1..34)
            var previous: TemporalDay? = null
            for (day in days) {
                val temporal = day.temporal ?: error("no temporal day on ${day.date}")
                checkEquals(day.date.dayOfWeek, temporal.dayOfWeek) { "dayOfWeek on ${day.date}" }
                ranges[temporal::class]?.let { range ->
                    val week = temporal.week!!
                    check(week in range) { "week $week on ${day.date}" }
                    val prev = previous
                    if (prev != null && prev::class == temporal::class && day.date.dayOfWeek != SUNDAY) {
                        checkEquals(prev.week, week) { "week changes only on Sunday: ${day.date}" }
                    }
                }
                previous = temporal
            }
            val advent1 = LiturgicalCalendar.advent1(year)
            checkEquals(Ordinary(34, SUNDAY), days[advent1.minusDays(7).dayOfYear - 1].temporal) { "$year: last OT Sunday" }
            val baptism = LiturgicalCalendar.baptism(year)
            checkEquals(Ordinary(1, baptism.plusDays(1).dayOfWeek), days[baptism.dayOfYear].temporal) { "$year: day after Baptism" }
            val weeksBeforeLent = (days[LiturgicalCalendar.ashWednesday(year).dayOfYear - 2].temporal as Ordinary).week
            val weekAfterPentecost = (days[LiturgicalCalendar.pentecost(year).dayOfYear].temporal as Ordinary).week
            check(weekAfterPentecost - weeksBeforeLent in 1..2) { "$year: OT resumes in the next or next-but-one week" }
        }
    }
}
