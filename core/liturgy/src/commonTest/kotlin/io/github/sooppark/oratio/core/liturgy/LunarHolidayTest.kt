package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.VotiveMassId.CHUSEOK
import io.github.sooppark.oratio.core.liturgy.VotiveMassId.SEOLLAL
import io.github.sooppark.oratio.core.liturgy.data.LunarHolidayTable
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 생성한 표(tools/lunar, korean_lunar_calendar 0.4.0)에서 가져온 설·한가위. KASI 대조는 아직 하지 않았다. */
class LunarHolidayTest {

    /** 표의 연도 범위는 2020~2050이다. */
    @Test
    fun tableRangeIs2020To2050() {
        // when & then
        assertEquals(2020..2050, LiturgicalCalendar.lunarHolidayYears)
    }

    /** 알려진 설·한가위 날짜에 기원 미사가 붙는다. */
    @Test
    fun knownDates() {
        // when & then
        // docs/04 §7-9: [cbck] 설 — https://missa.cbck.or.kr/DailyMissa/20260217, not yet compared
        assertEquals(listOf(SEOLLAL), lunarOn("2026-02-17"))
        // docs/04 §7-9: [cbck] 한가위 — https://missa.cbck.or.kr/DailyMissa/20260925, not yet compared
        assertEquals(listOf(CHUSEOK), lunarOn("2026-09-25"))
        // 공휴일 달력으로 점검: 2023 설 1/22, 한가위 9/29.
        assertEquals(listOf(SEOLLAL), lunarOn("2023-01-22"))
        assertEquals(listOf(CHUSEOK), lunarOn("2023-09-29"))
    }

    /** 해마다 설과 한가위가 하나씩, 정해진 기간 안에 있고 순위 5단계 이하인 날에만 제시된다. */
    @Test
    fun exactlyOneOfEachEveryYearInItsWindow() {
        // given
        val table = LunarHolidayTable

        // when & then
        assertEquals(table.years.count(), table.seollal.size)
        assertEquals(table.years.count(), table.chuseok.size)
        assertEquals(table.seollal.sorted(), table.seollal)
        assertEquals(table.chuseok.sorted(), table.chuseok)
        for ((i, year) in table.years.withIndex()) {
            assertTrue(table.seollal[i] in LocalDate(year, 1, 20)..LocalDate(year, 2, 21), "$year 설 ${table.seollal[i]}")
            assertTrue(table.chuseok[i] in LocalDate(year, 9, 7)..LocalDate(year, 10, 9), "$year 한가위 ${table.chuseok[i]}")
            val days = LiturgicalCalendar.daysIn(year)
            for ((id, date) in listOf(SEOLLAL to table.seollal[i], CHUSEOK to table.chuseok[i])) {
                val offeredOn = days.filter { day -> day.votiveMasses.any { it.id == id } }.map { it.date }
                val expected = if (days[date.dayOfYear - 1].rank.level >= 5) listOf(date) else emptyList()
                assertEquals(expected, offeredOn, "$year $id")
            }
        }
    }

    /** 기원 미사는 백색 선택 미사이고 그날의 전례일을 바꾸지 않는다. */
    @Test
    fun votivesAreWhiteOptionalAndNeverChangeTheDay() {
        // given
        val d = day("2026-02-17")

        // then
        assertEquals(listOf(VotiveMass(SEOLLAL, VotiveKind.OPTIONAL_VOTIVE, LiturgicalColor.WHITE)), d.votiveMasses)
        assertEquals(null, d.celebration)
        assertEquals(LiturgicalColor.GREEN, d.color)
        assertEquals(LiturgicalColor.GREEN, d.themeColor(), "design §4: a votive does not change the theme")
    }

    /** 표 범위 밖의 해에는 설·한가위 기원 미사가 없다. */
    @Test
    fun noLunarVotiveOutsideTheTable() {
        for (year in listOf(2019, 2051)) {
            // when
            val ids = LiturgicalCalendar.daysIn(year).flatMap { day -> day.votiveMasses.map { it.id } }.toSet()

            // then
            assertTrue(SEOLLAL !in ids && CHUSEOK !in ids, "$year: outside the table")
        }
    }

    private fun lunarOn(iso: String): List<VotiveMassId> =
        day(iso).votiveMasses.map { it.id }.filter { it == SEOLLAL || it == CHUSEOK }
}
