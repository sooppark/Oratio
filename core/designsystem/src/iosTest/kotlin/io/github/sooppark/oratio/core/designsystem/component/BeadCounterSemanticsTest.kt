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
 * BeadCounter의 접근성을 확인한다(docs/02 §8-3: "스크린 리더에서 탭 영역이 '다음 알' 버튼으로 읽히고, 진행할 때마다
 * 위치가 안내된다"). 다른 컴포넌트 테스트처럼 OratioTheme 없이 실행한다. 기도 이름만 쓰고 기도문은 쓰지 않는다.
 */
@OptIn(ExperimentalTestApi::class)
class BeadCounterSemanticsTest {

    /** 한 단짜리 카운터를 띄운다. 넘길 때마다 알이 하나 움직이고 [onAdvanced]로 알려 준다. */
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
                // 내용이 들어갈 만큼 높게 잡아 스크롤이 꺼지게 한다.
                modifier = Modifier.fillMaxWidth().height(640.dp),
            )
        }
    }

    /** 탭 영역은 현재 위치를 담은 "다음 알" 버튼 하나다. */
    @Test
    fun tapAreaIsOneNextBeadButtonWithItsPosition() = runComposeUiTest {
        // given
        showCounter()

        // when & then
        onAllNodes(hasClickAction()).assertCountEquals(1)
        onNode(hasClickAction())
            .assert(withRole(Role.Button))
            .assertContentDescriptionEquals("다음 알")
            .assert(withState("2단 4번째 알, 성모송"))
            .assert(withClickLabel("다음 알로 넘기기"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .assertHeightIsAtLeast(48.dp)
    }

    /** 탭 영역은 polite 라이브 리전이다. */
    @Test
    fun tapAreaIsAPoliteLiveRegion() = runComposeUiTest {
        // given
        showCounter()

        // when & then
        onNode(hasClickAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    /** announcer가 있으면 라이브 리전 대신 새 상태를 한 번씩 소리 내어 알린다. */
    @Test
    fun withAnAnnouncerEachNewStateIsSpokenOnceInsteadOfALiveRegion() = runComposeUiTest {
        // given
        // Android: TalkBack은 한 노드의 라이브 리전 변경이 반복되면 건너뛰므로 화면이 직접 알린다.
        val spoken = mutableListOf<String>()
        showCounter(announce = { spoken += it })
        val counter = onNode(hasClickAction())
        counter.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
        // 첫 상태는 포커스를 받을 때 읽히므로 알리지 않는다.
        assertEquals(emptyList(), spoken)

        // when
        counter.performClick()
        counter.performClick()
        waitForIdle()

        // then
        assertEquals(listOf("2단 5번째 알, 성모송", "2단 6번째 알, 성모송"), spoken)
        counter.assert(withState("2단 6번째 알, 성모송"))
    }

    /** 누르면 앞으로 넘어가고 새 상태가 노출된다. */
    @Test
    fun clickingAdvancesAndTheNewStateIsExposed() = runComposeUiTest {
        // given
        var advanced = 0
        showCounter(onAdvanced = { advanced = it })

        // when
        onNode(hasClickAction()).performClick()

        // then
        assertEquals(5, advanced)
        onNode(hasClickAction()).assert(withState("2단 5번째 알, 성모송"))
    }

    /** 화면의 글자와 알 그림은 따로 읽히지 않는다. */
    @Test
    fun visibleTextAndBeadsAreNotReadSeparately() = runComposeUiTest {
        // given
        showCounter()

        // when & then
        // 화면 낭독기는 병합된 트리를 받는다.
        listOf("고통의 신비", "2단", "4번째 알", "지금 바칠 기도", "성모송", "다음 알로 넘어가요").forEach { text ->
            onAllNodesWithText(text, substring = true).assertCountEquals(0)
        }
        onAllNodes(withRole(Role.Image), useUnmergedTree = true).assertCountEquals(0)
    }

    /** 몇 dp 미끄러진 탭도 앞으로 넘어간다. */
    @Test
    fun aTapThatSlidesAFewDpStillAdvances() = runComposeUiTest {
        // given
        var advances = 0
        showCounter(onAdvanced = { advances++ })

        // when
        // 어르신은 살짝 미끄러지며 누르는 일이 잦다. 터치 슬롭(약 8dp)은 넘지만 여전히 탭이다.
        onNode(hasClickAction()).performTouchInput {
            down(center)
            moveBy(Offset(0f, 20.dp.toPx()))
            up()
        }

        // then
        assertEquals(1, advances)
    }
}
