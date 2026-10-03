package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.SundayCycle.A
import io.github.sooppark.oratio.core.liturgy.SundayCycle.B
import io.github.sooppark.oratio.core.liturgy.SundayCycle.C
import io.github.sooppark.oratio.core.liturgy.WeekdayCycle.I
import io.github.sooppark.oratio.core.liturgy.WeekdayCycle.II
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** docs/04 §7-7: the liturgical year starts on Advent Sunday I and is named after the civil year it ends in. */
class LectionaryCycleTest {

    @Test
    fun liturgicalYearTurnsOnAdventSundayI() {
        assertEquals(2026, LiturgicalCalendar.liturgicalYear(date("2025-11-30")))
        assertEquals(2025, LiturgicalCalendar.liturgicalYear(date("2025-11-29")))
        assertEquals(2026, LiturgicalCalendar.liturgicalYear(date("2026-11-28")))
        assertEquals(2027, LiturgicalCalendar.liturgicalYear(date("2026-11-29")))
        assertEquals(2027, LiturgicalCalendar.liturgicalYear(date("2026-12-31")))
    }

    @Test
    fun cycles2026() {
        // docs/04 §7-7: 2026 = 가해 · 2해, matching CBCK per research ③ — https://missa.cbck.or.kr/DailyMissa/20260928, not yet compared
        assertCycles("2026-09-28", A, II)
        assertCycles("2026-01-01", A, II)
        // docs/04 §8-3 [derived]: from Advent Sunday I 2026 it is 나해 · 1해 — https://missa.cbck.or.kr/DailyMissa/20261129, not yet compared
        assertCycles("2026-11-29", B, I)
        assertCycles("2025-11-29", C, I)
        assertCycles("2027-12-25", C, II)
    }

    @Test
    fun everyDayHasBothCycles() {
        for (year in 1900..2200) {
            for (day in LiturgicalCalendar.daysIn(year)) {
                val ly = LiturgicalCalendar.liturgicalYear(day.date)
                assertEquals(SundayCycle.entries[(ly + 2) % 3], assertNotNull(day.sundayCycle), "sundayCycle ${day.date}")
                assertEquals(if (ly % 2 == 1) I else II, assertNotNull(day.weekdayCycle), "weekdayCycle ${day.date}")
            }
        }
    }

    private fun assertCycles(iso: String, sunday: SundayCycle, weekday: WeekdayCycle) {
        val day = LiturgicalCalendar.dayOf(date(iso))
        assertEquals(sunday to weekday, day.sundayCycle to day.weekdayCycle, iso)
    }
}
