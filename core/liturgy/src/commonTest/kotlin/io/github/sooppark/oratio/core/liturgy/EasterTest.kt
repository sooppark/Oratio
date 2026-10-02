package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EasterTest {

    @Test
    fun matchesSkeletonFixtures() {
        // docs/04 §8-1. 2024, 2025 and 2027 come from the master plan.
        assertEquals(date("2024-03-31"), LiturgicalCalendar.easter(2024))
        assertEquals(date("2025-04-20"), LiturgicalCalendar.easter(2025))
        // 2026: research ③ (2026-09-28) reports a match with the CBCK announcement (https://missa.cbck.or.kr/Liturgy/2026).
        // No person has compared it yet (docs/04 §8-4) — https://missa.cbck.or.kr/DailyMissa/20260405, not yet compared
        assertEquals(date("2026-04-05"), LiturgicalCalendar.easter(2026))
        assertEquals(date("2027-03-28"), LiturgicalCalendar.easter(2027))
    }

    @Test
    fun earliestPossibleEasterIsMarch22() {
        assertEquals(date("1818-03-22"), LiturgicalCalendar.easter(1818))
        assertEquals(date("2285-03-22"), LiturgicalCalendar.easter(2285))
    }

    @Test
    fun latestPossibleEasterIsApril25() {
        assertEquals(date("1943-04-25"), LiturgicalCalendar.easter(1943))
        assertEquals(date("2038-04-25"), LiturgicalCalendar.easter(2038))
    }

    @Test
    fun firstAndLastSupportedYears() {
        assertEquals(date("1583-04-10"), LiturgicalCalendar.easter(1583))
        assertEquals(date("4099-04-19"), LiturgicalCalendar.easter(4099))
    }

    @Test
    fun isASundayBetweenMarch22AndApril25InEverySupportedYear() {
        for (year in LiturgicalCalendar.supportedYears) {
            val easter = LiturgicalCalendar.easter(year)
            assertEquals(DayOfWeek.SUNDAY, easter.dayOfWeek, "easter($year) = $easter")
            assertTrue(easter in LocalDate(year, 3, 22)..LocalDate(year, 4, 25), "easter($year) = $easter")
        }
    }

    @Test
    fun agreesWithAnIndependentComputusInEverySupportedYear() {
        for (year in LiturgicalCalendar.supportedYears) {
            assertEquals(oudinEaster(year), LiturgicalCalendar.easter(year), "year $year")
        }
    }

    /**
     * Test oracle: Oudin's (1940) Gregorian computus as given in the Explanatory Supplement to the
     * Astronomical Almanac — a different derivation from the engine's Meeus/Jones/Butcher formula.
     * All intermediate values are non-negative for years 1583..4099, so `/` and `%` behave as floor ops.
     */
    private fun oudinEaster(year: Int): LocalDate {
        val g = year % 19
        val c = year / 100
        val h = (c - c / 4 - (8 * c + 13) / 25 + 19 * g + 15) % 30
        val i = h - (h / 28) * (1 - (h / 28) * (29 / (h + 1)) * ((21 - g) / 11))
        val j = (year + year / 4 + i + 2 - c + c / 4) % 7
        val p = i - j
        return LocalDate(year, 3 + (p + 26) / 30, 1 + (p + 27 + (p + 6) / 40) % 31)
    }
}
