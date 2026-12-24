package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.OratioAccent
import com.soo.oratio.core.designsystem.OratioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 기도문 컴포넌트의 접근성(docs/03 §6-2, §6-3): 목록 줄은 버튼 하나이고 제목+부제를 읽으며,
 * 기도문은 응답 블록을 "응답"으로 알리고 기도문 배율을 따른다. 예시 문장은 모두 직접 쓴 자리표시다.
 */
@OptIn(ExperimentalTestApi::class)
class PrayerComponentsSemanticsTest {

    private val blocks = listOf(
        PrayerTextBlock(PrayerTextBlockType.Rubric, "자리표시 지시문"),
        PrayerTextBlock(PrayerTextBlockType.Versicle, "자리표시 선창"),
        PrayerTextBlock(PrayerTextBlockType.Response, "자리표시 응답"),
        PrayerTextBlock(PrayerTextBlockType.Body, "자리표시 본문"),
    )

    /** 목록 줄은 제목과 부제를 읽는 버튼 하나이고, 높이는 48dp 이상이며, 누르면 반응한다. */
    @Test
    fun listItemIsOneButtonReadingTitleThenSubtitle() = runComposeUiTest {
        // given
        var clicks = 0
        setContent { PrayerListItem("자리표시 기도", onClick = { clicks++ }, subtitle = "본문은 준비 중이에요") }
        val item = onAllNodes(withRole(Role.Button))

        // when
        item[0].performClick()

        // then
        item.assertCountEquals(1)
        item[0].assertTextEquals("자리표시 기도", "본문은 준비 중이에요").assertHeightIsAtLeast(48.dp)
        assertEquals(1, clicks)
    }

    /** 끝의 `›`는 장식이라 어느 노드도 읽지 않는다. */
    @Test
    fun listItemChevronIsNotAnnounced() = runComposeUiTest {
        // given
        setContent { PrayerListItem("자리표시 기도", onClick = {}) }

        // when & then
        onAllNodes(announcing("›"), useUnmergedTree = true).assertCountEquals(0)
        onAllNodes(withRole(Role.Button)).assertCountEquals(1)
    }

    /** 비활성 줄은 눌러도 반응하지 않는다. */
    @Test
    fun disabledListItemDoesNotReact() = runComposeUiTest {
        // given
        var clicks = 0
        setContent { PrayerListItem("비활성 기도", onClick = { clicks++ }, enabled = false) }

        // when
        onAllNodes(withRole(Role.Button))[0].performClick()

        // then
        onAllNodes(withRole(Role.Button))[0].assertIsNotEnabled()
        assertEquals(0, clicks)
    }

    /** 응답 블록만 "응답"을 상태로 알리고, 제목은 헤딩이다. */
    @Test
    fun responseBlockAnnouncesResponseAndTitleIsAHeading() = runComposeUiTest {
        // given
        setContent { PrayerText(listOf(PrayerTextBlock(PrayerTextBlockType.Title, "자리표시 기도")) + blocks) }

        // when & then
        onAllNodes(withState("응답")).assertCountEquals(1)
        onAllNodes(withState("응답"))[0].assertTextEquals("자리표시 응답")
        onAllNodes(isHeading()).assertCountEquals(1)
        onNodeWithText("자리표시 본문").assertTextEquals("자리표시 본문")
    }

    /** 선창·함께·주송도 라벨을 상태로 한 번씩 알리고, 보이는 기호·라벨 글자는 따로 읽히지 않는다. 큰 배율(라벨이 글 위로 올라감)에서도 같다. */
    @Test
    fun roleLabelsAreAnnouncedOnceAtEveryScale() = runComposeUiTest {
        // given
        var scale by mutableStateOf(1.0f)
        setContent {
            OratioTheme(accent = OratioAccent.Green, darkTheme = false, prayerScale = scale) {
                PrayerText(
                    blocks + listOf(
                        PrayerTextBlock(PrayerTextBlockType.Together, "아멘."),
                        PrayerTextBlock(PrayerTextBlockType.Leader, "자리표시 주송"),
                    ),
                )
            }
        }

        for (value in listOf(1.0f, 2.0f)) {
            // when
            scale = value
            waitForIdle()

            // then
            listOf("선창", "응답", "함께", "주송").forEach { label ->
                onAllNodes(withState(label)).assertCountEquals(1)
                onAllNodes(announcingExactly(label)).assertCountEquals(0)
            }
            onAllNodes(withState("주송"))[0].assertTextEquals("자리표시 주송")
        }
    }

    /** 여러 줄 기도문에 행간(prayerBody 34sp)이 첫 줄과 마지막 줄까지 그대로 적용된다. */
    @Test
    fun prayerTextKeepsItsLineHeight() = runComposeUiTest {
        // given
        setContent {
            OratioTheme(darkTheme = false) {
                Column(Modifier.width(320.dp)) {
                    PrayerText(listOf(PrayerTextBlock(PrayerTextBlockType.Body, "자리표시 한 줄\n자리표시 둘째 줄")))
                }
            }
        }

        // when
        val height = onNodeWithText("자리표시 한 줄\n자리표시 둘째 줄").getUnclippedBoundsInRoot().let { it.bottom - it.top }

        // then
        assertTrue(height >= (34 * 2 - 1).dp, "두 줄 높이는 34sp × 2에 가까워야 한다: $height")
    }

    /** 응답 낭독 글은 바꿀 수 있다. */
    @Test
    fun responseLabelCanBeChanged() = runComposeUiTest {
        // given
        setContent { PrayerText(blocks, responseLabel = "Response") }

        // when & then
        onAllNodes(withState("Response")).assertCountEquals(1)
        onAllNodes(withState("응답")).assertCountEquals(0)
    }

    /** 기도문은 복사·선택을 위한 동작이나 버튼을 갖지 않는다. */
    @Test
    fun prayerTextHasNoCopyOrButtons() = runComposeUiTest {
        // given
        setContent { PrayerText(blocks) }

        // when & then
        onAllNodes(withRole(Role.Button)).assertCountEquals(0)
    }

    /** 기도문 배율을 키우면 같은 본문이 더 높아진다(고정 높이가 없다). */
    @Test
    fun prayerTextGrowsWithThePrayerScale() = runComposeUiTest {
        // given
        var scale by mutableStateOf(1.0f)
        setContent {
            OratioTheme(accent = OratioAccent.Green, darkTheme = false, prayerScale = scale) {
                Column { PrayerText(blocks) }
            }
        }
        val normal = onNodeWithText("자리표시 본문").getUnclippedBoundsInRoot().let { it.bottom - it.top }

        // when
        scale = 2.0f
        waitForIdle()
        val large = onNodeWithText("자리표시 본문").getUnclippedBoundsInRoot().let { it.bottom - it.top }

        // then
        assertTrue(large > normal, "배율 2.0에서 본문이 더 높아야 한다: $normal -> $large")
    }
}
