package com.soo.oratio.core.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals

/** 시각 입력의 순수 부분(docs/03 §6-21): 한국어 시각 표기와 시·분을 한 단계씩 옮기는 규칙. */
class OratioTimeStepperTest {

    /** 0분이면 분을 빼고, 0시는 오전 12시, 12시는 오후 12시로 쓴다. */
    @Test
    fun formatsKoreanTimeOfDay() {
        // given
        val cases = listOf(
            0 to "오전 12시",
            6 * 60 + 30 to "오전 6시 30분",
            11 * 60 + 59 to "오전 11시 59분",
            12 * 60 to "오후 12시",
            12 * 60 + 5 to "오후 12시 5분",
            20 * 60 + 30 to "오후 8시 30분",
            23 * 60 + 59 to "오후 11시 59분",
        )

        cases.forEach { (minutes, expected) ->
            // when & then
            assertEquals(expected, formatKoreanTime(minutes), "minutes=$minutes")
        }
    }

    /** 하루를 벗어난 값은 하루 안으로 맞춰 쓴다. */
    @Test
    fun formattingClampsOutOfRangeMinutes() {
        // when & then
        assertEquals("오전 12시", formatKoreanTime(-30))
        assertEquals("오후 11시 59분", formatKoreanTime(5_000))
    }

    /** 시는 한 시간씩 움직이고 분은 그대로이며, 23시 다음은 0시, 0시 이전은 23시다. */
    @Test
    fun hoursStepByOneAndWrapAroundMidnight() {
        // when & then
        assertEquals(21 * 60 + 30, stepHour(20 * 60 + 30, +1))
        assertEquals(19 * 60 + 30, stepHour(20 * 60 + 30, -1))
        assertEquals(0 * 60 + 15, stepHour(23 * 60 + 15, +1))
        assertEquals(23 * 60 + 15, stepHour(0 * 60 + 15, -1))
    }

    /** 분은 5분씩 움직이고 시는 그대로이며, 55분 다음은 같은 시의 0분, 0분 이전은 같은 시의 55분이다. */
    @Test
    fun minutesStepByFiveAndWrapWithinTheHour() {
        // when & then
        assertEquals(20 * 60 + 35, stepMinute(20 * 60 + 30, +1))
        assertEquals(20 * 60 + 25, stepMinute(20 * 60 + 30, -1))
        assertEquals(20 * 60 + 0, stepMinute(20 * 60 + 55, +1))
        assertEquals(20 * 60 + 55, stepMinute(20 * 60 + 0, -1))
        assertEquals(0 * 60 + 55, stepMinute(0, -1))
    }

    /** 위로 열두 번, 아래로 열두 번이면 분이 제자리로 돌아온다. */
    @Test
    fun twelveMinuteStepsMakeAFullHour() {
        // given
        val start = 7 * 60 + 20

        // when
        val up = (1..12).fold(start) { minutes, _ -> stepMinute(minutes, +1) }
        val down = (1..12).fold(start) { minutes, _ -> stepMinute(minutes, -1) }

        // then
        assertEquals(start, up)
        assertEquals(start, down)
    }
}
