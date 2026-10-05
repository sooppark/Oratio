package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * BeadCounter (docs/02 §8-3: "스크린 리더에서 탭 영역이 '다음 알' 버튼으로 읽히고, 진행할 때마다
 * 위치가 안내된다"). Runs without an OratioTheme, like the other component tests. Prayer names
 * only; no prayer text.
 */
@OptIn(ExperimentalTestApi::class)
class BeadCounterSemanticsTest {

    /** A counter in one decade; each advance moves one bead (and reports it through [onAdvanced]). */
    private fun androidx.compose.ui.test.ComposeUiTest.showCounter(
        startBead: Int = 4,
        announce: ((String) -> Unit)? = null,
        onAdvanced: (Int) -> Unit = {},
    ) {
        setContent {
            var bead by remember { mutableStateOf(startBead) }
            BeadCounter(
                eyebrow = "고통의 신비",
                title = "2단",
                position = "${bead}번째 알",
                prayersLabel = "지금 바칠 기도",
                prayers = listOf("성모송"),
                beads = List(11) { BeadStripItem(if (it == 0) BeadShape.Large else BeadShape.Small, if (it < bead) BeadMark.Done else if (it == bead) BeadMark.Current else BeadMark.Upcoming) },
                stateDescription = "2단 ${bead}번째 알, 성모송",
                onAdvance = {
                    bead++
                    onAdvanced(bead)
                },
                hint = "기도를 바친 뒤 화면 어디든 누르면 다음 알로 넘어가요",
                announce = announce,
                // Tall enough that the content fits: scrolling is then off.
                modifier = Modifier.fillMaxWidth().height(640.dp),
            )
        }
    }

    @Test
    fun tapAreaIsOneNextBeadButtonWithItsPosition() = runComposeUiTest {
        showCounter()
        onAllNodes(hasClickAction()).assertCountEquals(1)
        onNode(hasClickAction())
            .assert(withRole(Role.Button))
            .assertContentDescriptionEquals("다음 알")
            .assert(withState("2단 4번째 알, 성모송"))
            .assert(withClickLabel("다음 알로 넘기기"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun tapAreaIsAPoliteLiveRegion() = runComposeUiTest {
        showCounter()
        onNode(hasClickAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun withAnAnnouncerEachNewStateIsSpokenOnceInsteadOfALiveRegion() = runComposeUiTest {
        // Android: TalkBack skips repeated live-region changes of one node, so the screen announces itself.
        val spoken = mutableListOf<String>()
        showCounter(announce = { spoken += it })
        val counter = onNode(hasClickAction())
        counter.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
        // The first state is read on focus, not announced.
        assertEquals(emptyList(), spoken)

        counter.performClick()
        counter.performClick()
        waitForIdle()
        assertEquals(listOf("2단 5번째 알, 성모송", "2단 6번째 알, 성모송"), spoken)
        counter.assert(withState("2단 6번째 알, 성모송"))
    }

    @Test
    fun clickingAdvancesAndTheNewStateIsExposed() = runComposeUiTest {
        var advanced = 0
        showCounter(onAdvanced = { advanced = it })
        onNode(hasClickAction()).performClick()
        assertEquals(5, advanced)
        onNode(hasClickAction()).assert(withState("2단 5번째 알, 성모송"))
    }

    @Test
    fun visibleTextAndBeadsAreNotReadSeparately() = runComposeUiTest {
        showCounter()
        // The merged tree is what screen readers get.
        listOf("고통의 신비", "2단", "4번째 알", "지금 바칠 기도", "성모송", "다음 알로 넘어가요").forEach { text ->
            onAllNodesWithText(text, substring = true).assertCountEquals(0)
        }
        onAllNodes(withRole(Role.Image), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun aTapThatSlidesAFewDpStillAdvances() = runComposeUiTest {
        var advances = 0
        showCounter(onAdvanced = { advances++ })
        // Seniors often tap with a slight slide: past the touch slop (about 8dp), but still a tap.
        onNode(hasClickAction()).performTouchInput {
            down(center)
            moveBy(Offset(0f, 20.dp.toPx()))
            up()
        }
        assertEquals(1, advances)
    }
}
