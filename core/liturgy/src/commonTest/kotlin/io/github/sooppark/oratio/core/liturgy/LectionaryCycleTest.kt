package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.SundayCycle.A
import io.github.sooppark.oratio.core.liturgy.SundayCycle.B
import io.github.sooppark.oratio.core.liturgy.SundayCycle.C
import io.github.sooppark.oratio.core.liturgy.WeekdayCycle.I
import io.github.sooppark.oratio.core.liturgy.WeekdayCycle.II
import kotlin.test.Test
import kotlin.test.assertEquals

/** docs/04 §7-7: 전례 연도는 대림 제1주일에 시작하고, 끝나는 해의 양력 연도로 이름 붙인다. */
class LectionaryCycleTest {

    /** 전례 연도가 대림 제1주일(2025-11-30, 2026-11-29)을 기준으로 바뀐다. */
    @Test
    fun liturgicalYearTurnsOnAdventSundayI() {
        // when & then
        assertEquals(2026, LiturgicalCalendar.liturgicalYear(date("2025-11-30")))
        assertEquals(2025, LiturgicalCalendar.liturgicalYear(date("2025-11-29")))
        assertEquals(2026, LiturgicalCalendar.liturgicalYear(date("2026-11-28")))
        assertEquals(2027, LiturgicalCalendar.liturgicalYear(date("2026-11-29")))
        assertEquals(2027, LiturgicalCalendar.liturgicalYear(date("2026-12-31")))
    }

    /** 2026년 전후의 주일·평일 독서 주기를 확인한다. */
    @Test
    fun cycles2026() {
        // when & then
        // docs/04 §7-7: 2026 = 가해 · 2해, 조사 ③에서 CBCK와 일치 — https://missa.cbck.or.kr/DailyMissa/20260928, not yet compared
        assertCycles("2026-09-28", A, II)
        assertCycles("2026-01-01", A, II)
        // docs/04 §8-3 [derived]: 2026 대림 제1주일부터 나해 · 1해 — https://missa.cbck.or.kr/DailyMissa/20261129, not yet compared
        assertCycles("2026-11-29", B, I)
        assertCycles("2025-11-29", C, I)
        assertCycles("2027-12-25", C, II)
    }

    /** 모든 날이 주일 주기와 평일 주기를 갖는다. */
    @Test
    fun everyDayHasBothCycles() {
        // 지원하는 모든 해는 CalendarSweepTest에서 돌리고, 여기서는 짧은 범위만 확인한다.
        for (year in SeasonBoundaryTest.SAMPLE_YEARS) {
            // given
            val days = LiturgicalCalendar.daysIn(year)

            // when & then
            checkCycles(days)
        }
    }

    private fun assertCycles(iso: String, sunday: SundayCycle, weekday: WeekdayCycle) {
        val day = LiturgicalCalendar.dayOf(date(iso))
        assertEquals(sunday to weekday, day.sundayCycle to day.weekdayCycle, iso)
    }

    internal companion object {
        fun checkCycles(days: List<LiturgicalDay>) {
            val year = days.first().date.year
            val advent1 = LiturgicalCalendar.advent1(year)
            assertEquals(year, LiturgicalCalendar.liturgicalYear(advent1.minusDays(1)))
            assertEquals(year + 1, LiturgicalCalendar.liturgicalYear(advent1))
            for (day in days) {
                val ly = if (day.date >= advent1) year + 1 else year
                checkEquals(SundayCycle.entries[(ly + 2) % 3], day.sundayCycle) { "sundayCycle ${day.date}" }
                checkEquals(if (ly % 2 == 1) I else II, day.weekdayCycle) { "weekdayCycle ${day.date}" }
            }
        }
    }
}
