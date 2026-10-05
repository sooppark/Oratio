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

/** The design catalog's screen-reader text (docs/06 §6-7: −/+ and ✓ used to be read aloud). */
@OptIn(ExperimentalTestApi::class)
class CatalogSemanticsTest {

    @Test
    fun stepperButtonsAreReadByTheirDescriptionOnly() = runComposeUiTest {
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

    @Test
    fun catalogReadsNoSymbolsAndShowsTheComponentSection() = runComposeUiTest {
        setContent { DesignCatalog(initialAccent = OratioAccent.Green) }
        waitForIdle()
        onNode(isHeading() and hasText("컴포넌트")).assertExists()
        // Accent chips: the selected one is a selected radio button read as its label only.
        onNode(withRole(Role.RadioButton) and hasText("Green · 녹색")).assertIsSelected()
        onNode(withRole(Role.RadioButton) and hasText("Violet · 자색")).assertIsNotSelected()
        listOf(false, true).forEach { merged ->
            onAllNodes(announcing("✓"), useUnmergedTree = !merged).assertCountEquals(0)
            onAllNodes(announcingExactly("−"), useUnmergedTree = !merged).assertCountEquals(0)
            onAllNodes(announcingExactly("+"), useUnmergedTree = !merged).assertCountEquals(0)
        }
        // The catalog switches are OratioToggles and still work (the dark switch starts in the system setting).
        val highContrast = onNode(withRole(Role.Switch) and hasText("고대비 모드"))
        highContrast.assertIsOff().assert(withState("꺼짐"))
        highContrast.performScrollTo().performClick()
        highContrast.assertIsOn().assert(withState("켜짐"))
    }
}
