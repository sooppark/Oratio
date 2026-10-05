package io.github.sooppark.oratio.core.data.novena

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * docs/02 §8-4 acceptance 1–4 and 이어 가기. Expected dates were computed by hand (and checked with
 * Python's `date + timedelta`), not with this code; the jvm oracle test sweeps every start.
 */
class NovenaScheduleTest {
    private fun date(iso: String) = LocalDate.parse(iso)

    private fun planned(start: String, day: Int, shifts: List<NovenaShift> = emptyList()) =
        NovenaSchedule.plannedDate(date(start), shifts, day)

    @Test
    fun docs02ExampleStartingJuly3() {
        // Marigold review: "8월 25일이 54일".
        val dates = NovenaSchedule.plannedDates(date("2026-07-03"), emptyList(), 54)
        assertEquals(date("2026-07-03"), dates[0])
        assertEquals(date("2026-07-29"), dates[26])
        assertEquals(NovenaPhase.PETITION, NovenaSchedule.phaseOf(NovenaKind.FIFTY_FOUR, 27))
        assertEquals(date("2026-07-30"), dates[27])
        assertEquals(NovenaPhase.THANKSGIVING, NovenaSchedule.phaseOf(NovenaKind.FIFTY_FOUR, 28))
        assertEquals(date("2026-08-25"), dates[53])
        assertEquals(54, dates.size)
    }

    @Test
    fun nineDayNovenaFollowsTheSameRule() {
        val dates = NovenaSchedule.plannedDates(date("2026-12-27"), emptyList(), 9)
        assertEquals(date("2026-12-27"), dates.first())
        assertEquals(date("2027-01-04"), dates.last())
        (1..9).forEach { assertNull(NovenaSchedule.phaseOf(NovenaKind.NINE, it)) }
    }

    @Test
    fun crossesMonthAndYearEnds() {
        assertEquals(date("2026-12-31"), planned("2026-12-01", 31))
        assertEquals(date("2027-01-01"), planned("2026-12-01", 32))
        assertEquals(date("2027-01-23"), planned("2026-12-01", 54))

        assertEquals(date("2026-12-25"), planned("2026-11-29", 27))
        assertEquals(date("2026-12-26"), planned("2026-11-29", 28))
        assertEquals(date("2027-01-21"), planned("2026-11-29", 54))
    }

    @Test
    fun leapDay2028() {
        assertEquals(date("2028-02-29"), planned("2028-02-01", 29))
        assertEquals(date("2028-03-01"), planned("2028-02-01", 30))
        assertEquals(date("2028-03-25"), planned("2028-02-01", 54))

        assertEquals(date("2028-02-29"), planned("2028-01-10", 51))
        assertEquals(date("2028-03-01"), planned("2028-01-10", 52))
        assertEquals(date("2028-03-03"), planned("2028-01-10", 54))
        // The same start a year earlier has no 29th: one day later.
        assertEquals(date("2027-03-04"), planned("2027-01-10", 54))

        assertEquals(date("2028-02-29"), planned("2028-02-21", 9))
    }

    @Test
    fun startingOnALeapDay() {
        assertEquals(date("2028-02-29"), planned("2028-02-29", 1))
        assertEquals(date("2028-04-22"), planned("2028-02-29", 54))
    }

    @Test
    fun phasesSplitAfterDay27AndNineDayHasNone() {
        assertEquals((1..27).map { NovenaPhase.PETITION }, (1..27).map { NovenaSchedule.phaseOf(NovenaKind.FIFTY_FOUR, it) })
        assertEquals((28..54).map { NovenaPhase.THANKSGIVING }, (28..54).map { NovenaSchedule.phaseOf(NovenaKind.FIFTY_FOUR, it) })
        assertEquals(List(9) { null }, (1..9).map { NovenaSchedule.phaseOf(NovenaKind.NINE, it) })
    }

    @Test
    fun dayOnIsTheInverseOfPlannedDate() {
        val dates = NovenaSchedule.plannedDates(date("2026-07-03"), emptyList(), 54)
        (1..54).forEach { day -> assertEquals(day, NovenaSchedule.dayOn(dates, dates[day - 1])) }
        assertNull(NovenaSchedule.dayOn(dates, date("2026-07-02")))
        assertNull(NovenaSchedule.dayOn(dates, date("2026-08-26")))
    }

    @Test
    fun continuingMovesTheRestAndKeepsEarlierDays() {
        val shifts = listOf(NovenaShift(seq = 1, fromDay = 12, newDate = date("2026-07-17")))
        val dates = NovenaSchedule.plannedDates(date("2026-07-03"), shifts, 54)
        assertEquals(date("2026-07-13"), dates[10]) // day 11 keeps its date
        assertEquals(date("2026-07-17"), dates[11]) // day 12 moved from 07-14
        assertEquals(date("2026-08-28"), dates[53]) // the end moved by three days
        listOf("2026-07-14", "2026-07-15", "2026-07-16").forEach { assertNull(NovenaSchedule.dayOn(dates, date(it)), it) }
        assertEquals(12, NovenaSchedule.dayOn(dates, date("2026-07-17")))
    }

    @Test
    fun laterShiftsOverrideEarlierOnes() {
        val shifts = listOf(
            NovenaShift(seq = 2, fromDay = 15, newDate = date("2026-07-25")),
            NovenaShift(seq = 1, fromDay = 12, newDate = date("2026-07-17")),
        )
        assertEquals(date("2026-07-19"), planned("2026-07-03", 14, shifts))
        assertEquals(date("2026-07-25"), planned("2026-07-03", 15, shifts))
        assertEquals(date("2026-08-03"), planned("2026-07-03", 24, shifts))
    }

    @Test
    fun importStartIsTodayMinusDaysBefore() {
        assertEquals(date("2026-07-03"), NovenaSchedule.startForToday(date("2026-07-25"), 23))
        assertEquals(date("2026-07-25"), NovenaSchedule.startForToday(date("2026-07-25"), 1))
        assertEquals(23, NovenaSchedule.dayNumber(date("2026-07-03"), date("2026-07-25")))
        assertEquals(1, NovenaSchedule.dayNumber(date("2026-07-25"), date("2026-07-25")))
    }

    @Test
    fun startDateFromMonthAndDayIsTheLatestOnOrBeforeThePrayerDay() {
        val latest = NovenaSchedule::latestOnOrBefore
        assertEquals(date("2026-07-03"), latest(date("2026-07-25"), 7, 3))
        assertEquals(date("2026-07-25"), latest(date("2026-07-25"), 7, 25))
        // Across the new year: 12월 20일 typed on 2027-01-10 is last December.
        assertEquals(date("2026-12-20"), latest(date("2027-01-10"), 12, 20))
        // A date after the prayer day is last year's.
        assertEquals(date("2025-07-26"), latest(date("2026-07-25"), 7, 26))
        // 2월 29일 only exists in a leap year.
        assertEquals(date("2028-02-29"), latest(date("2028-03-10"), 2, 29))
        assertNull(latest(date("2027-03-10"), 2, 29))
        assertNull(latest(date("2026-07-25"), 13, 1))
        assertNull(latest(date("2026-07-25"), 6, 31))
    }
}
