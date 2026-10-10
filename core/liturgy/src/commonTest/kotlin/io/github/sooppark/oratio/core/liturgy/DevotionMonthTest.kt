package io.github.sooppark.oratio.core.liturgy

import kotlin.test.Test
import kotlin.test.assertEquals

/** docs/04 §7-10: 성월은 글로만 나타내고 색을 바꾸지 않는다. */
class DevotionMonthTest {

    /** 한국 교회의 성월이 달마다 맞게 붙는다. */
    @Test
    fun monthsOfTheKoreanChurch() {
        // given
        val expected = mapOf(
            3 to DevotionMonth.ST_JOSEPH, 5 to DevotionMonth.MARY, 6 to DevotionMonth.SACRED_HEART,
            9 to DevotionMonth.MARTYRS, 10 to DevotionMonth.ROSARY, 11 to DevotionMonth.HOLY_SOULS,
        )
        for (month in 1..12) {
            // when
            val day = LiturgicalCalendar.dayOf(kotlinx.datetime.LocalDate(2026, month, 15))

            // then
            assertEquals(expected[month], day.devotionMonth, "month $month")
        }
    }

    /** 성월은 색을 바꾸지 않는다. */
    @Test
    fun devotionMonthDoesNotChangeTheColor() {
        // given: 2026-09-28은 순교자 성월이지만 연중 평일이라 녹색이다.
        val iso = "2026-09-28"

        // when
        val day = LiturgicalCalendar.dayOf(date(iso))

        // then
        assertEquals(DevotionMonth.MARTYRS, day.devotionMonth)
        assertEquals(LiturgicalColor.GREEN, day.color)
        assertEquals(LiturgicalColor.GREEN, day.seasonColor)
    }
}
