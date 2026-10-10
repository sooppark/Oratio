package io.github.sooppark.oratio.feature.today

import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import io.github.sooppark.oratio.feature.pray.assertNoGuiltWords
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DailyWordsTest {
    /** 같은 날은 언제 열어도 같은 말씀이고, 다음 날은 다음 줄이며, 목록 길이만큼 지나면 처음으로 돌아온다. */
    @Test
    fun eachDayHasItsOwnWordAndTheListWrapsAround() {
        // given
        val day = LocalDate(2026, 10, 10)
        val index = DailyWords.indexOf(dailyWordFor(day))

        // when
        val nextDay = dailyWordFor(day.plus(DatePeriod(days = 1)))
        val afterAFullRound = dailyWordFor(day.plus(DatePeriod(days = DailyWords.size)))

        // then
        assertEquals(dailyWordFor(day), dailyWordFor(LocalDate(2026, 10, 10)))
        assertEquals(DailyWords[(index + 1) % DailyWords.size], nextDay)
        assertNotEquals(dailyWordFor(day), nextDay)
        assertEquals(dailyWordFor(day), afterAFullRound)
    }

    /** 1970년 이전 날짜(음수 epoch day)에서도 목록 안의 줄을 고른다. */
    @Test
    fun datesBeforeTheEpochStillPickAWord() {
        // when & then
        assertTrue(dailyWordFor(LocalDate(1900, 1, 1)) in DailyWords)
    }

    /** 모든 줄에 문장과 출처가 있고, 같은 문장이 두 번 나오지 않으며, 탓하는 말이 없다. */
    @Test
    fun everyWordHasTextAndSourceWithoutDuplicates() {
        // when & then
        assertTrue(DailyWords.size >= 30)
        assertTrue(DailyWords.all { it.text.isNotBlank() && it.source.isNotBlank() })
        assertEquals(DailyWords.size, DailyWords.map { it.text }.toSet().size)
        assertNoGuiltWords(DailyWords.map { it.text })
    }

    /** 오늘 화면 상태는 달력 날짜의 말씀을 담는다(기도일이 아니라 머리말과 같은 날짜). */
    @Test
    fun todayStateCarriesTheCalendarDatesWord() {
        // given
        val calendarDate = LocalDate(2026, 10, 10)

        // when
        val state = buildTodayUiState(
            TodaySnapshot(calendarDate, prayerDay = LocalDate(2026, 10, 9), TimeZone.UTC, AppSettings.DEFAULT_PRAYER_DAY_BOUNDARY),
            AppSettings(),
            done = emptySet(),
        )

        // then
        assertEquals(dailyWordFor(calendarDate), state.dailyWord)
    }
}
