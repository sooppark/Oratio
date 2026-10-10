package io.github.sooppark.oratio.core.designsystem

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.component.announcing
import io.github.sooppark.oratio.core.designsystem.component.announcingExactly
import io.github.sooppark.oratio.core.designsystem.component.withRole
import io.github.sooppark.oratio.core.designsystem.component.withState
import kotlin.test.Test

/** 디자인 카탈로그가 화면 낭독기에 읽어 주는 문구를 확인한다(docs/06 §6-7: 예전에는 −/+와 ✓를 소리 내어 읽었다). */
@OptIn(ExperimentalTestApi::class)
class CatalogSemanticsTest {

    /** 스테퍼 버튼은 설명(contentDescription)으로만 읽히고, 기호는 읽히지 않는다. */
    @Test
    fun stepperButtonsAreReadByTheirDescriptionOnly() = runComposeUiTest {
        // given
        setContent {
            Stepper(
                label = "기도문 배율",
                valueText = "100%",
                canDecrease = true,
                canIncrease = true,
                onDecrease = {},
                onIncrease = {},
            )
        }

        // when & then
        listOf("기도문 배율 줄이기", "기도문 배율 키우기").forEach { description ->
            onNodeWithContentDescription(description)
                .assert(withRole(Role.Button))
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
                .assertHeightIsAtLeast(48.dp)
        }
        listOf("−", "+").forEach { symbol ->
            onAllNodes(announcingExactly(symbol)).assertCountEquals(0)
            onAllNodes(announcingExactly(symbol), useUnmergedTree = true).assertCountEquals(0)
        }
    }

    /** 카탈로그는 기호를 읽지 않고, 컴포넌트 구역을 보여 주며, 스위치가 동작한다. */
    @Test
    fun catalogReadsNoSymbolsAndShowsTheComponentSection() = runComposeUiTest {
        // given
        setContent { DesignCatalog(initialAccent = OratioAccent.Green) }
        waitForIdle()

        // when & then
        onNode(isHeading() and hasText("컴포넌트")).assertExists()
        // 강조색 칩: 선택된 것은 선택 상태의 라디오 버튼이며 이름만 읽힌다.
        onNode(withRole(Role.RadioButton) and hasText("Green · 녹색")).assertIsSelected()
        onNode(withRole(Role.RadioButton) and hasText("Violet · 자색")).assertIsNotSelected()
        listOf(false, true).forEach { merged ->
            onAllNodes(announcing("✓"), useUnmergedTree = !merged).assertCountEquals(0)
            onAllNodes(announcingExactly("−"), useUnmergedTree = !merged).assertCountEquals(0)
            onAllNodes(announcingExactly("+"), useUnmergedTree = !merged).assertCountEquals(0)
        }
        // 카탈로그의 스위치는 OratioToggle이며 여전히 동작한다(다크 스위치는 시스템 설정에서 시작한다).
        val highContrast = onNode(withRole(Role.Switch) and hasText("고대비 모드"))
        highContrast.assertIsOff().assert(withState("꺼짐"))
        highContrast.performScrollTo().performClick()
        highContrast.assertIsOn().assert(withState("켜짐"))
    }
}
