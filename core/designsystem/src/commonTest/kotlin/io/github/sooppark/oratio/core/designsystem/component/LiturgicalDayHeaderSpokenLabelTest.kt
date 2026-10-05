package io.github.sooppark.oratio.core.designsystem.component

import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** The screen-reader phrase of [LiturgicalDayHeader] (docs/03 §6-1). Day names are sample data. */
class LiturgicalDayHeaderSpokenLabelTest {

    @Test
    fun weekdayReadsSeasonColourAndDay() {
        assertEquals(
            "연중 시기, 녹색, 연중 제26주간 월요일",
            liturgicalDayHeaderSpokenLabel("연중 시기", "녹색", "연중 제26주간 월요일", celebration = null, rankLabel = null),
        )
    }

    @Test
    fun celebrationAndRankFollowTheDay() {
        assertEquals(
            "연중 시기, 백색, 연중 제27주간 수요일, 로사리오의 성모, 기념일",
            liturgicalDayHeaderSpokenLabel("연중 시기", "백색", "연중 제27주간 수요일", "로사리오의 성모", "기념일"),
        )
    }

    @Test
    fun missingPartsAreSkippedWithoutEmptyCommas() {
        assertEquals("성탄 시기, 백색", liturgicalDayHeaderSpokenLabel("성탄 시기", "백색", null, null, null))
        assertEquals(
            "부활 시기, 백색, 주님 승천 대축일, 대축일",
            liturgicalDayHeaderSpokenLabel("부활 시기", "백색", dayLabel = null, celebration = "주님 승천 대축일", rankLabel = "대축일"),
        )
        assertEquals("연중 시기, 녹색", liturgicalDayHeaderSpokenLabel("연중 시기", "녹색", "", "  ", "\n"))
    }

    @Test
    fun partsAreTrimmed() {
        assertEquals(
            "연중 시기, 녹색, 연중 제26주간 월요일",
            liturgicalDayHeaderSpokenLabel(" 연중 시기", "녹색 ", " 연중 제26주간 월요일\n", null, null),
        )
    }

    @Test
    fun wordJoinersNeverReachTheScreenReader() {
        val joined = KoreanLineBreak.insertWordJoiners("연중 제26주간 월요일")
        val label = liturgicalDayHeaderSpokenLabel(
            KoreanLineBreak.insertWordJoiners("연중 시기"),
            KoreanLineBreak.insertWordJoiners("녹색"),
            joined,
            null,
            null,
        )
        assertEquals("연중 시기, 녹색, 연중 제26주간 월요일", label)
        assertFalse(KoreanLineBreak.WORD_JOINER in label)
    }
}
