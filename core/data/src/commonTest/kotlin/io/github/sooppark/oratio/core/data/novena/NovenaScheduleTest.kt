package io.github.sooppark.oratio.core.data.novena

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * docs/02 §8-4 인수 조건 1–4와 이어 가기를 검증한다. 기대 날짜는 이 코드가 아니라 손으로 계산했고
 * (Python의 `date + timedelta`로도 확인했다), jvm 오라클 테스트가 모든 시작일을 훑는다.
 */
class NovenaScheduleTest {
    private fun date(iso: String) = LocalDate.parse(iso)

    private fun planned(start: String, day: Int, shifts: List<NovenaShift> = emptyList()) =
        NovenaSchedule.plannedDate(date(start), shifts, day)

    /** docs/02의 예시: 7월 3일에 시작한다. */
    @Test
    fun docs02ExampleStartingJuly3() {
        // when: Marigold 리뷰의 "8월 25일이 54일".
        val dates = NovenaSchedule.plannedDates(date("2026-07-03"), emptyList(), 54)

        // then
        assertEquals(date("2026-07-03"), dates[0])
        assertEquals(date("2026-07-29"), dates[26])
        assertEquals(NovenaPhase.PETITION, NovenaSchedule.phaseOf(NovenaKind.FIFTY_FOUR, 27))
        assertEquals(date("2026-07-30"), dates[27])
        assertEquals(NovenaPhase.THANKSGIVING, NovenaSchedule.phaseOf(NovenaKind.FIFTY_FOUR, 28))
        assertEquals(date("2026-08-25"), dates[53])
        assertEquals(54, dates.size)
    }

    /** 9일기도도 같은 규칙을 따른다. */
    @Test
    fun nineDayNovenaFollowsTheSameRule() {
        // when
        val dates = NovenaSchedule.plannedDates(date("2026-12-27"), emptyList(), 9)

        // then
        assertEquals(date("2026-12-27"), dates.first())
        assertEquals(date("2027-01-04"), dates.last())
        (1..9).forEach { assertNull(NovenaSchedule.phaseOf(NovenaKind.NINE, it)) }
    }

    /** 월말과 연말을 넘어간다. */
    @Test
    fun crossesMonthAndYearEnds() {
        // when & then
        assertEquals(date("2026-12-31"), planned("2026-12-01", 31))
        assertEquals(date("2027-01-01"), planned("2026-12-01", 32))
        assertEquals(date("2027-01-23"), planned("2026-12-01", 54))

        assertEquals(date("2026-12-25"), planned("2026-11-29", 27))
        assertEquals(date("2026-12-26"), planned("2026-11-29", 28))
        assertEquals(date("2027-01-21"), planned("2026-11-29", 54))
    }

    /** 2028년 윤일을 지난다. */
    @Test
    fun leapDay2028() {
        // when & then
        assertEquals(date("2028-02-29"), planned("2028-02-01", 29))
        assertEquals(date("2028-03-01"), planned("2028-02-01", 30))
        assertEquals(date("2028-03-25"), planned("2028-02-01", 54))

        assertEquals(date("2028-02-29"), planned("2028-01-10", 51))
        assertEquals(date("2028-03-01"), planned("2028-01-10", 52))
        assertEquals(date("2028-03-03"), planned("2028-01-10", 54))
        // 1년 앞선 같은 시작일에는 29일이 없어 하루 늦다.
        assertEquals(date("2027-03-04"), planned("2027-01-10", 54))

        assertEquals(date("2028-02-29"), planned("2028-02-21", 9))
    }

    /** 윤일에 시작한다. */
    @Test
    fun startingOnALeapDay() {
        // when & then
        assertEquals(date("2028-02-29"), planned("2028-02-29", 1))
        assertEquals(date("2028-04-22"), planned("2028-02-29", 54))
    }

    /** 단계는 27일 뒤에 나뉘고 9일기도에는 없다. */
    @Test
    fun phasesSplitAfterDay27AndNineDayHasNone() {
        // when & then
        assertEquals((1..27).map { NovenaPhase.PETITION }, (1..27).map { NovenaSchedule.phaseOf(NovenaKind.FIFTY_FOUR, it) })
        assertEquals((28..54).map { NovenaPhase.THANKSGIVING }, (28..54).map { NovenaSchedule.phaseOf(NovenaKind.FIFTY_FOUR, it) })
        assertEquals(List(9) { null }, (1..9).map { NovenaSchedule.phaseOf(NovenaKind.NINE, it) })
    }

    /** dayOn은 plannedDate의 역이다. */
    @Test
    fun dayOnIsTheInverseOfPlannedDate() {
        // given
        val dates = NovenaSchedule.plannedDates(date("2026-07-03"), emptyList(), 54)

        // when & then
        (1..54).forEach { day -> assertEquals(day, NovenaSchedule.dayOn(dates, dates[day - 1])) }
        assertNull(NovenaSchedule.dayOn(dates, date("2026-07-02")))
        assertNull(NovenaSchedule.dayOn(dates, date("2026-08-26")))
    }

    /** 이어 가면 나머지 날이 밀리고 앞선 날은 그대로다. */
    @Test
    fun continuingMovesTheRestAndKeepsEarlierDays() {
        // given
        val shifts = listOf(NovenaShift(seq = 1, fromDay = 12, newDate = date("2026-07-17")))

        // when
        val dates = NovenaSchedule.plannedDates(date("2026-07-03"), shifts, 54)

        // then
        assertEquals(date("2026-07-13"), dates[10]) // 11일차는 날짜를 유지한다
        assertEquals(date("2026-07-17"), dates[11]) // 12일차는 07-14에서 옮겨졌다
        assertEquals(date("2026-08-28"), dates[53]) // 끝이 사흘 밀렸다
        listOf("2026-07-14", "2026-07-15", "2026-07-16").forEach { assertNull(NovenaSchedule.dayOn(dates, date(it)), it) }
        assertEquals(12, NovenaSchedule.dayOn(dates, date("2026-07-17")))
    }

    /** 나중 이동이 앞선 이동을 덮어쓴다. */
    @Test
    fun laterShiftsOverrideEarlierOnes() {
        // given
        val shifts = listOf(
            NovenaShift(seq = 2, fromDay = 15, newDate = date("2026-07-25")),
            NovenaShift(seq = 1, fromDay = 12, newDate = date("2026-07-17")),
        )

        // when & then
        assertEquals(date("2026-07-19"), planned("2026-07-03", 14, shifts))
        assertEquals(date("2026-07-25"), planned("2026-07-03", 15, shifts))
        assertEquals(date("2026-08-03"), planned("2026-07-03", 24, shifts))
    }

    /** 가져오기의 시작일은 오늘에서 이전 일수를 뺀 날이다. */
    @Test
    fun importStartIsTodayMinusDaysBefore() {
        // when & then
        assertEquals(date("2026-07-03"), NovenaSchedule.startForToday(date("2026-07-25"), 23))
        assertEquals(date("2026-07-25"), NovenaSchedule.startForToday(date("2026-07-25"), 1))
        assertEquals(23, NovenaSchedule.dayNumber(date("2026-07-03"), date("2026-07-25")))
        assertEquals(1, NovenaSchedule.dayNumber(date("2026-07-25"), date("2026-07-25")))
    }

    /** 월과 일로 정한 시작일은 기도일 이전 가운데 가장 늦은 날이다. */
    @Test
    fun startDateFromMonthAndDayIsTheLatestOnOrBeforeThePrayerDay() {
        // given
        val latest = NovenaSchedule::latestOnOrBefore

        // when & then
        assertEquals(date("2026-07-03"), latest(date("2026-07-25"), 7, 3))
        assertEquals(date("2026-07-25"), latest(date("2026-07-25"), 7, 25))
        // 해를 넘긴다. 2027-01-10에 친 12월 20일은 지난 12월이다.
        assertEquals(date("2026-12-20"), latest(date("2027-01-10"), 12, 20))
        // 기도일보다 뒤의 날짜는 작년이다.
        assertEquals(date("2025-07-26"), latest(date("2026-07-25"), 7, 26))
        // 2월 29일은 윤년에만 있다.
        assertEquals(date("2028-02-29"), latest(date("2028-03-10"), 2, 29))
        assertNull(latest(date("2027-03-10"), 2, 29))
        assertNull(latest(date("2026-07-25"), 13, 1))
        assertNull(latest(date("2026-07-25"), 6, 31))
    }
}
