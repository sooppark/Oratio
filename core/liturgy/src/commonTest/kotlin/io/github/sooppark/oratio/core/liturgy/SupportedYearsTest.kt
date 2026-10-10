package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** 지원 연도(1583~4099) 경계에서 각 함수가 맞게 동작하는지 확인한다. */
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
            "trinity" to ::trinity,
            "sacredHeart" to ::sacredHeart,
            "christTheKing" to ::christTheKing,
            "holyFamily" to ::holyFamily,
        )
    }

    /** 지원 연도 범위는 1583~4099다. */
    @Test
    fun rangeIs1583To4099() {
        // when & then
        assertEquals(1583..4099, LiturgicalCalendar.supportedYears)
    }

    /** 연도 함수는 지원하지 않는 연도를 거부한다. */
    @Test
    fun yearFunctionsRejectUnsupportedYears() {
        for (year in listOf(Int.MIN_VALUE, -1, 0, 1582, 4100, Int.MAX_VALUE)) {
            for ((name, function) in yearFunctions) {
                // when & then
                assertFailsWith<IllegalArgumentException>("$name($year)") { function(year) }
            }
        }
    }

    /** 연도 함수는 지원하는 첫 해와 마지막 해를 받아들인다. */
    @Test
    fun yearFunctionsAcceptTheFirstAndLastSupportedYears() {
        for (year in listOf(1583, 4099)) {
            for ((name, function) in yearFunctions) {
                // when
                val result = function(year)

                // then
                assertEquals(year, result.year, "$name($year)")
            }
        }
    }

    /** dayOf와 liturgicalYear는 지원 연도 밖의 날짜를 거부한다. */
    @Test
    fun dayOfRejectsDatesOutsideSupportedYears() {
        // when & then
        assertFailsWith<IllegalArgumentException> { LiturgicalCalendar.dayOf(date("1582-12-31")) }
        assertFailsWith<IllegalArgumentException> { LiturgicalCalendar.dayOf(date("4100-01-01")) }
        assertFailsWith<IllegalArgumentException> { LiturgicalCalendar.liturgicalYear(date("1582-12-31")) }
        assertFailsWith<IllegalArgumentException> { LiturgicalCalendar.liturgicalYear(date("4100-01-01")) }
    }

    /** daysIn은 지원하지 않는 연도를 거부하고, 지원하는 해는 한 해 전체를 돌려준다. */
    @Test
    fun daysInRejectsUnsupportedYearsAndCoversWholeYears() {
        // when & then
        assertFailsWith<IllegalArgumentException> { LiturgicalCalendar.daysIn(1582) }
        assertFailsWith<IllegalArgumentException> { LiturgicalCalendar.daysIn(4100) }
        assertEquals(365, LiturgicalCalendar.daysIn(1583).size)
        assertEquals(366, LiturgicalCalendar.daysIn(2028).size)
        assertEquals(365, LiturgicalCalendar.daysIn(4099).size)
    }

    /** dayOf는 지원하는 첫 날과 마지막 날을 받아들인다. */
    @Test
    fun dayOfAcceptsTheFirstAndLastSupportedDays() {
        // when & then
        assertDay("1583-01-01", LiturgicalSeason.CHRISTMAS, LiturgicalColor.WHITE)
        assertDay("4099-12-31", LiturgicalSeason.CHRISTMAS, LiturgicalColor.WHITE)
    }
}
