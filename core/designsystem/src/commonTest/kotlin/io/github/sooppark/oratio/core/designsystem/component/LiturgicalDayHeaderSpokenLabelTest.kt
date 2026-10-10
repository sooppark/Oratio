package io.github.sooppark.oratio.core.designsystem.component

import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** [LiturgicalDayHeader]가 화면 낭독기에 읽어 주는 문구를 확인한다(docs/03 §6-1). 날짜 이름은 예시 데이터다. */
class LiturgicalDayHeaderSpokenLabelTest {

    /** 평일은 시기, 색, 날짜 순서로 읽는다. */
    @Test
    fun weekdayReadsSeasonColourAndDay() {
        // when & then
        assertEquals(
            "연중 시기, 녹색, 연중 제26주간 월요일",
            liturgicalDayHeaderSpokenLabel("연중 시기", "녹색", "연중 제26주간 월요일", celebration = null, rankLabel = null),
        )
    }

    /** 축일 이름과 등급은 날짜 뒤에 읽는다. */
    @Test
    fun celebrationAndRankFollowTheDay() {
        // when & then
        assertEquals(
            "연중 시기, 백색, 연중 제27주간 수요일, 로사리오의 성모, 기념일",
            liturgicalDayHeaderSpokenLabel("연중 시기", "백색", "연중 제27주간 수요일", "로사리오의 성모", "기념일"),
        )
    }

    /** 없는 부분은 빈 쉼표 없이 건너뛴다. */
    @Test
    fun missingPartsAreSkippedWithoutEmptyCommas() {
        // when & then
        assertEquals("성탄 시기, 백색", liturgicalDayHeaderSpokenLabel("성탄 시기", "백색", null, null, null))
        assertEquals(
            "부활 시기, 백색, 주님 승천 대축일, 대축일",
            liturgicalDayHeaderSpokenLabel("부활 시기", "백색", dayLabel = null, celebration = "주님 승천 대축일", rankLabel = "대축일"),
        )
        assertEquals("연중 시기, 녹색", liturgicalDayHeaderSpokenLabel("연중 시기", "녹색", "", "  ", "\n"))
    }

    /** 각 부분의 앞뒤 공백을 다듬는다. */
    @Test
    fun partsAreTrimmed() {
        // when & then
        assertEquals(
            "연중 시기, 녹색, 연중 제26주간 월요일",
            liturgicalDayHeaderSpokenLabel(" 연중 시기", "녹색 ", " 연중 제26주간 월요일\n", null, null),
        )
    }

    /** WORD_JOINER가 화면 낭독기까지 전달되지 않는다. */
    @Test
    fun wordJoinersNeverReachTheScreenReader() {
        // given
        val joined = KoreanLineBreak.insertWordJoiners("연중 제26주간 월요일")

        // when
        val label = liturgicalDayHeaderSpokenLabel(
            KoreanLineBreak.insertWordJoiners("연중 시기"),
            KoreanLineBreak.insertWordJoiners("녹색"),
            joined,
            null,
            null,
        )

        // then
        assertEquals("연중 시기, 녹색, 연중 제26주간 월요일", label)
        assertFalse(KoreanLineBreak.WORD_JOINER in label)
    }
}
