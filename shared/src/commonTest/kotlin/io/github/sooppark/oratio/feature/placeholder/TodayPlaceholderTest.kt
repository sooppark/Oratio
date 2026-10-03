package io.github.sooppark.oratio.feature.placeholder

import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class TodayPlaceholderTest {
    @Test
    fun headerNamesTheSeasonColourAndDateInKorean() {
        assertEquals(
            TodayPlaceholderModel("연중 시기", "녹색", OratioAccent.Green, "10월 3일 토요일"),
            todayPlaceholderModel(LiturgicalCalendar.dayOf(LocalDate(2026, 10, 3))),
        )
        assertEquals(
            TodayPlaceholderModel("부활 시기", "백색", OratioAccent.Gold, "4월 5일 일요일"),
            todayPlaceholderModel(LiturgicalCalendar.dayOf(LocalDate(2026, 4, 5))),
        )
    }

    @Test
    fun everySeasonAndColourHasADistinctLabel() {
        val date = LocalDate(2026, 10, 3)
        val seasons = LiturgicalSeason.entries.map { todayPlaceholderModel(LiturgicalDay(date, it, LiturgicalColor.GREEN)).seasonLabel }
        assertEquals(listOf("대림 시기", "성탄 시기", "연중 시기", "사순 시기", "파스카 성삼일", "부활 시기"), seasons)
        val colours = LiturgicalColor.entries.map { todayPlaceholderModel(LiturgicalDay(date, LiturgicalSeason.ORDINARY, it)).colorLabel }
        assertEquals(listOf("녹색", "자색", "장미색", "백색", "홍색"), colours)
    }

    @Test
    fun dateLabelHasMonthDayAndWeekday() {
        assertEquals("1월 1일 금요일", koreanDateLabel(LocalDate(2027, 1, 1)))
        assertEquals("12월 25일 금요일", koreanDateLabel(LocalDate(2026, 12, 25)))
        assertEquals("2월 29일 화요일", koreanDateLabel(LocalDate(2028, 2, 29)))
    }
}
