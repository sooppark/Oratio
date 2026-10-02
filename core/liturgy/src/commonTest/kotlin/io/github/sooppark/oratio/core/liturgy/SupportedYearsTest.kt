package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SupportedYearsTest {

    private val yearFunctions: Map<String, (Int) -> LocalDate> = with(LiturgicalCalendar) {
        mapOf(
            "easter" to ::easter,
            "epiphany" to ::epiphany,
            "baptism" to ::baptism,
            "ashWednesday" to ::ashWednesday,
            "palmSunday" to ::palmSunday,
            "goodFriday" to ::goodFriday,
            "ascension" to ::ascension,
            "pentecost" to ::pentecost,
            "corpusChristi" to ::corpusChristi,
            "advent1" to ::advent1,
        )
    }

    @Test
    fun rangeIs1583To4099() {
        assertEquals(1583..4099, LiturgicalCalendar.supportedYears)
    }

    @Test
    fun yearFunctionsRejectUnsupportedYears() {
        for (year in listOf(Int.MIN_VALUE, -1, 0, 1582, 4100, Int.MAX_VALUE)) {
            for ((name, function) in yearFunctions) {
                assertFailsWith<IllegalArgumentException>("$name($year)") { function(year) }
            }
        }
    }

    @Test
    fun yearFunctionsAcceptTheFirstAndLastSupportedYears() {
        for (year in listOf(1583, 4099)) {
            for ((name, function) in yearFunctions) {
                assertEquals(year, function(year).year, "$name($year)")
            }
        }
    }

    @Test
    fun dayOfRejectsDatesOutsideSupportedYears() {
        assertFailsWith<IllegalArgumentException> { LiturgicalCalendar.dayOf(date("1582-12-31")) }
        assertFailsWith<IllegalArgumentException> { LiturgicalCalendar.dayOf(date("4100-01-01")) }
    }

    @Test
    fun dayOfAcceptsTheFirstAndLastSupportedDays() {
        assertDay("1583-01-01", LiturgicalSeason.CHRISTMAS, LiturgicalColor.WHITE)
        assertDay("4099-12-31", LiturgicalSeason.CHRISTMAS, LiturgicalColor.WHITE)
    }
}
