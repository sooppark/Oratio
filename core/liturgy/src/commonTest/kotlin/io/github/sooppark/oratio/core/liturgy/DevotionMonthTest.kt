package io.github.sooppark.oratio.core.liturgy

import kotlin.test.Test
import kotlin.test.assertEquals

/** docs/04 §7-10: devotion months are text only and never change a colour. */
class DevotionMonthTest {

    @Test
    fun monthsOfTheKoreanChurch() {
        val expected = mapOf(
            3 to DevotionMonth.ST_JOSEPH, 5 to DevotionMonth.MARY, 6 to DevotionMonth.SACRED_HEART,
            9 to DevotionMonth.MARTYRS, 10 to DevotionMonth.ROSARY, 11 to DevotionMonth.HOLY_SOULS,
        )
        for (month in 1..12) {
            val day = LiturgicalCalendar.dayOf(kotlinx.datetime.LocalDate(2026, month, 15))
            assertEquals(expected[month], day.devotionMonth, "month $month")
        }
    }

    @Test
    fun devotionMonthDoesNotChangeTheColor() {
        // 2026-09-28: 순교자 성월, but an Ordinary Time weekday — green.
        val day = LiturgicalCalendar.dayOf(date("2026-09-28"))
        assertEquals(DevotionMonth.MARTYRS, day.devotionMonth)
        assertEquals(LiturgicalColor.GREEN, day.color)
        assertEquals(LiturgicalColor.GREEN, day.seasonColor)
    }
}
