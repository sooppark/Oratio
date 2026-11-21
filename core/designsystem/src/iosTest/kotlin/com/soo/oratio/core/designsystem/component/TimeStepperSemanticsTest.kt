package com.soo.oratio.core.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 시각 입력과 단계 버튼의 접근성(docs/03 §6-21): 값은 라벨과 함께 읽히고 바뀔 때마다 갱신되며, 버튼은 라벨을 붙인
 * 설명만 읽히고 48dp이며, 시는 한 시간씩, 분은 5분씩 움직인다.
 *
 * 일부러 OratioTheme 없이 실행한다. 컴포넌트는 기본 테마 값으로도 동작해야 한다.
 */
@OptIn(ExperimentalTestApi::class)
class TimeStepperSemanticsTest {

    private fun hasRole(role: Role) = SemanticsMatcher("역할 $role") { it.config.getOrNull(SemanticsProperties.Role) == role }

    /** 값 노드가 "라벨 시각"으로 읽히고, 시 버튼과 분 버튼이 한 단계씩 값을 바꾸며 바뀐 값이 다시 읽힌다. */
    @Test
    fun valueReadsWithItsLabelAndButtonsStepHoursAndMinutes() = runComposeUiTest {
        // given
        setContent {
            var minutes by remember { mutableIntStateOf(20 * 60 + 30) }
            OratioTimeStepper("묵주기도 알림 시각", minutes, { minutes = it })
        }
        onNodeWithContentDescription("묵주기도 알림 시각 오후 8시 30분").assertExists()

        // when
        onNodeWithContentDescription("묵주기도 알림 시각 시 늘리기").performClick()

        // then
        onNodeWithContentDescription("묵주기도 알림 시각 오후 9시 30분").assertExists()

        // when
        onNodeWithContentDescription("묵주기도 알림 시각 분 줄이기").performClick()

        // then
        onNodeWithContentDescription("묵주기도 알림 시각 오후 9시 25분").assertExists()
    }

    /** 시는 23시에서 0시로 돈다(오후 11시 + 한 시간 = 오전 12시). */
    @Test
    fun hourWrapsFromElevenPmToMidnight() = runComposeUiTest {
        // given
        setContent {
            var minutes by remember { mutableIntStateOf(23 * 60) }
            OratioTimeStepper("알림 시각", minutes, { minutes = it })
        }

        // when
        onNodeWithContentDescription("알림 시각 시 늘리기").performClick()

        // then
        onNodeWithContentDescription("알림 시각 오전 12시").assertExists()
    }

    /** 단계 버튼 넷은 역할이 버튼이고 48dp 이상이다. */
    @Test
    fun stepButtonsAreButtonsOfAtLeast48dp() = runComposeUiTest {
        // given
        setContent { OratioTimeStepper("알림 시각", 6 * 60, {}) }

        // when & then
        listOf("시 줄이기", "시 늘리기", "분 줄이기", "분 늘리기").forEach { name ->
            onNodeWithContentDescription("알림 시각 $name")
                .assert(hasRole(Role.Button))
                .assertHeightIsAtLeast(48.dp)
                .assertWidthIsAtLeast(48.dp)
        }
    }

    /** 비활성이면 버튼이 비활성으로 읽히고 눌러도 값이 바뀌지 않는다. */
    @Test
    fun disabledStepperDoesNotChange() = runComposeUiTest {
        // given
        var changes = 0
        setContent { OratioTimeStepper("알림 시각", 6 * 60, { changes++ }, enabled = false) }

        // when
        onNodeWithContentDescription("알림 시각 시 늘리기").assertIsNotEnabled().performClick()
        onNodeWithContentDescription("알림 시각 분 줄이기").assertIsNotEnabled().performClick()

        // then
        assertEquals(0, changes)
    }

    /** 공용 단계 버튼은 기호 대신 설명만 읽히고, 눌리면 콜백을 한 번 부른다. */
    @Test
    fun stepButtonReadsItsDescriptionAndClicksOnce() = runComposeUiTest {
        // given
        var clicks = 0
        setContent { OratioStepButton("+", "하루 늘리기", onClick = { clicks++ }) }

        // when
        onNodeWithContentDescription("하루 늘리기").assert(hasRole(Role.Button)).performClick()

        // then
        assertEquals(1, clicks)
    }
}
