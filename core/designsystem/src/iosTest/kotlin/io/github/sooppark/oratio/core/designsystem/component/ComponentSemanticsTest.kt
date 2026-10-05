package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Semantics of the product components (docs/03 §6, design §6): roles, states, merged labels,
 * decorative symbols kept out of screen-reader text and 48dp touch targets.
 *
 * Runs without an OratioTheme on purpose: components must work with the default theme values
 * (system fonts). Sample strings are self-written; day names are sample data.
 */
@OptIn(ExperimentalTestApi::class)
class ComponentSemanticsTest {

    // ---- TodayChecklistItem ----

    @Test
    fun checklistItemIsOneCheckboxWithSpokenState() = runComposeUiTest {
        setContent {
            var checked by remember { mutableStateOf(false) }
            TodayChecklistItem("삼종기도", checked, { checked = it }, timeLabel = "정오")
        }
        val item = onNode(withRole(Role.Checkbox))
        item.assertIsOff()
            .assert(withState("완료 안 됨"))
            .assertTextEquals("삼종기도", "정오")
            .assertHeightIsAtLeast(48.dp)
        item.performClick()
        item.assertIsOn()
            .assert(withState("완료됨"))
            // The check mark and the visible 완료됨 text are not read on top of the state.
            .assertTextEquals("삼종기도", "정오")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
        onAllNodes(withRole(Role.Image), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun checklistItemUsesCustomStateLabelsAndCanBeDisabled() = runComposeUiTest {
        setContent {
            TodayChecklistItem(
                label = "묵주기도",
                checked = true,
                onCheckedChange = {},
                detail = "오늘은 환희의 신비",
                enabled = false,
                checkedLabel = "바침",
                uncheckedLabel = "아직",
            )
        }
        onNode(withRole(Role.Checkbox))
            .assertIsOn()
            .assertIsNotEnabled()
            .assert(withState("바침"))
            .assertTextEquals("묵주기도", "오늘은 환희의 신비")
    }

    // ---- LiturgicalDayHeader ----

    @Test
    fun headerIsOneHeadingReadAsOnePhrase() = runComposeUiTest {
        setContent {
            LiturgicalDayHeader(
                seasonLabel = "연중 시기",
                colorLabel = "녹색",
                colorAccent = OratioAccent.Green,
                dayLabel = "연중 제26주간 월요일",
                devotionNote = "10월은 묵주 기도 성월입니다.",
            )
        }
        onAllNodes(isHeading()).assertCountEquals(1)
        onNode(isHeading())
            .assertContentDescriptionEquals("연중 시기, 녹색, 연중 제26주간 월요일")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        // The visible parts (and the decorative swatch) are not exposed on their own. The merged tree is what
        // screen readers get; the unmerged test tree still lists the children of a clearAndSetSemantics node.
        onAllNodesWithText("녹색", substring = true).assertCountEquals(0)
        onAllNodesWithText("연중 제26주간 월요일").assertCountEquals(0)
        // The devotional note stays a separate, ordinary text node.
        onNodeWithText("10월은 묵주 기도 성월입니다.").assert(!isHeading())
    }

    @Test
    fun headerWithCelebrationReadsCelebrationAndRank() = runComposeUiTest {
        setContent {
            LiturgicalDayHeader(
                seasonLabel = "연중 시기",
                colorLabel = "홍색",
                colorAccent = OratioAccent.Red,
                dayLabel = "연중 제25주일",
                celebration = "한국 순교자들",
                rankLabel = "대축일",
                emphasis = LiturgicalDayEmphasis.Solemnity,
            )
        }
        onNode(isHeading()).assertContentDescriptionEquals("연중 시기, 홍색, 연중 제25주일, 한국 순교자들, 대축일")
        onAllNodesWithText("대축일", substring = true).assertCountEquals(0)
    }

    // ---- OratioBottomBar ----

    @Test
    fun bottomBarTabsHaveTabRoleSelectionAndPosition() = runComposeUiTest {
        var selections = 0
        setContent {
            var selected by remember { mutableStateOf(0) }
            OratioBottomBar(
                items = Tabs,
                selectedIndex = selected,
                onSelect = {
                    selections++
                    selected = it
                },
                windowInsets = WindowInsets(0.dp),
            )
        }
        val tabs = onAllNodes(withRole(Role.Tab))
        tabs.assertCountEquals(4)
        Tabs.forEachIndexed { index, item ->
            tabs[index]
                .assertTextEquals(item.label) // the icon is not read
                .assert(withColumnIndex(index))
                .assertHeightIsAtLeast(48.dp)
                .assertWidthIsAtLeast(48.dp)
        }
        tabs[0].assertIsSelected()
        tabs[1].assertIsNotSelected()

        tabs[2].performClick()
        tabs[2].assertIsSelected()
        tabs[0].assertIsNotSelected()
        // Re-selecting the current tab still reports it (pop to root is the host's call).
        tabs[2].performClick()
        assertEquals(2, selections)

        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
            .assert(withColumnCount(4))
        onAllNodes(withRole(Role.Image), useUnmergedTree = true).assertCountEquals(0)
    }

    // ---- OratioTopBar ----

    @Test
    fun topBarTitleIsHeadingAndBackIsALabelledButton() = runComposeUiTest {
        var backs = 0
        setContent {
            OratioTopBar(title = "기도 기록", onBack = { backs++ }, windowInsets = WindowInsets(0.dp))
        }
        onNode(isHeading()).assertTextEquals("기도 기록")
        onNodeWithContentDescription("뒤로")
            .assert(withRole(Role.Button))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, backs)
    }

    @Test
    fun topBarWithoutBackHasNoButton() = runComposeUiTest {
        setContent { OratioTopBar(title = "나", windowInsets = WindowInsets(0.dp)) }
        onAllNodes(withRole(Role.Button)).assertCountEquals(0)
        onNode(isHeading()).assertTextEquals("나")
    }

    // ---- OratioButton ----

    @Test
    fun buttonsAreButtonsWithTextOnlyAndAtLeast48dp() = runComposeUiTest {
        var clicks = 0
        setContent {
            Column {
                OratioButton("기도 시작하기", { clicks++ }, leadingIcon = OratioIcon.Pray)
                OratioButton(
                    text = "매일미사",
                    onClick = { clicks++ },
                    variant = OratioButtonVariant.Secondary,
                    trailingIcon = OratioIcon.OpenExternal,
                    onClickLabel = "공식 앱이나 웹에서 열기",
                )
                OratioButton("나중에", { clicks++ }, variant = OratioButtonVariant.Text)
                OratioButton("비활성", { clicks++ }, enabled = false)
            }
        }
        val buttons = onAllNodes(withRole(Role.Button))
        buttons.assertCountEquals(4)
        listOf("기도 시작하기", "매일미사", "나중에", "비활성").forEachIndexed { index, text ->
            buttons[index]
                .assertTextEquals(text)
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
                .assertHeightIsAtLeast(48.dp)
        }
        buttons[1].assert(withClickLabel("공식 앱이나 웹에서 열기"))
        buttons[0].assertIsEnabled().performClick()
        buttons[3].assertIsNotEnabled().performClick()
        assertEquals(1, clicks)
        onAllNodes(withRole(Role.Image), useUnmergedTree = true).assertCountEquals(0)
    }

    // ---- OratioToggle ----

    @Test
    fun toggleIsASwitchWithExplicitOnOffState() = runComposeUiTest {
        setContent {
            var checked by remember { mutableStateOf(false) }
            OratioToggle("기도 알림", checked, { checked = it }, description = "정한 시간에 알려 드립니다.")
        }
        val toggle = onNode(withRole(Role.Switch))
        toggle.assertIsOff()
            .assert(withState("꺼짐"))
            // The visible 꺼짐 text is not read a second time.
            .assertTextEquals("기도 알림", "정한 시간에 알려 드립니다.")
            .assertHeightIsAtLeast(48.dp)
        toggle.performClick()
        toggle.assertIsOn()
            .assert(withState("켜짐"))
            .assertTextEquals("기도 알림", "정한 시간에 알려 드립니다.")
        onAllNodesWithText("켜짐", useUnmergedTree = true).assertCountEquals(0)
    }

    // ---- OratioChip ----

    @Test
    fun radioChipsShowSelectionWithoutReadingTheCheckMark() = runComposeUiTest {
        setContent {
            var mode by remember { mutableStateOf("라이트") }
            Column {
                listOf("시스템 설정", "라이트", "다크").forEach { option ->
                    OratioChip(option, selected = option == mode, onClick = { mode = option })
                }
            }
        }
        val chips = onAllNodes(withRole(Role.RadioButton))
        chips.assertCountEquals(3)
        chips[1].assertIsSelected()
            .assertTextEquals("라이트")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            .assertHeightIsAtLeast(48.dp)
        chips[0].assertIsNotSelected().assertTextEquals("시스템 설정").assertHeightIsAtLeast(48.dp)
        chips[2].performClick()
        chips[2].assertIsSelected().assertTextEquals("다크")
        chips[1].assertIsNotSelected()
        onAllNodes(withRole(Role.Image), useUnmergedTree = true).assertCountEquals(0)
        onAllNodes(announcing("✓"), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun checkboxChipsToggle() = runComposeUiTest {
        setContent {
            var picked by remember { mutableStateOf(false) }
            OratioChip("묵주기도", selected = picked, onClick = { picked = !picked }, role = Role.Checkbox)
        }
        val chip = onNode(withRole(Role.Checkbox))
        chip.assertIsOff().assertTextEquals("묵주기도").assertHeightIsAtLeast(48.dp)
        chip.performClick()
        chip.assertIsOn().assertTextEquals("묵주기도")
    }

    // ---- OratioSectionHeader · EmptyState · OratioCard ----

    @Test
    fun sectionHeaderAndEmptyStateTitlesAreHeadings() = runComposeUiTest {
        setContent {
            Column {
                OratioSectionHeader("오늘의 기도", supporting = "새벽 3시까지는 어제 기도로 기록돼요")
                OratioCard { OratioButton("카드 안 버튼", {}) }
                EmptyState(
                    title = "아직 고른 기도가 없어요",
                    message = "매일 바칠 기도를 골라 볼까요?",
                    action = { OratioButton("기도 고르기", {}) },
                )
            }
        }
        onAllNodes(isHeading()).assertCountEquals(2)
        onNodeWithText("오늘의 기도").assert(isHeading())
        onNodeWithText("새벽 3시까지는 어제 기도로 기록돼요").assert(!isHeading())
        onNodeWithText("아직 고른 기도가 없어요").assert(isHeading())
        onNodeWithText("매일 바칠 기도를 골라 볼까요?").assert(!isHeading())
        onAllNodes(withRole(Role.Button)).assertCountEquals(2)
    }

    // ---- OratioIconImage ----

    @Test
    fun iconsAreImagesOnlyWhenDescribed() = runComposeUiTest {
        setContent {
            Column {
                OratioIcon.entries.forEach { OratioIconImage(it, contentDescription = null) }
                OratioIconImage(OratioIcon.OpenExternal, contentDescription = "외부에서 열림")
            }
        }
        onAllNodes(withRole(Role.Image), useUnmergedTree = true).assertCountEquals(1)
        onNodeWithContentDescription("외부에서 열림").assert(withRole(Role.Image))
    }

    private companion object {
        val Tabs = listOf(
            OratioBottomBarItem("오늘", OratioIcon.Today),
            OratioBottomBarItem("기도", OratioIcon.Pray),
            OratioBottomBarItem("함께", OratioIcon.Together),
            OratioBottomBarItem("나", OratioIcon.Me),
        )
    }
}

internal fun withRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

internal fun withState(description: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, description)

internal fun withClickLabel(label: String) = SemanticsMatcher("onClick label = $label") {
    it.config.getOrNull(SemanticsActions.OnClick)?.label == label
}

internal fun withColumnCount(count: Int) = SemanticsMatcher("collection of 1 × $count") {
    val info = it.config.getOrNull(SemanticsProperties.CollectionInfo)
    info != null && info.rowCount == 1 && info.columnCount == count
}

internal fun withColumnIndex(index: Int) = SemanticsMatcher("collection item at column $index") {
    val info = it.config.getOrNull(SemanticsProperties.CollectionItemInfo)
    info != null && info.rowIndex == 0 && info.columnIndex == index
}

/** A node whose text or content description contains [fragment]. */
internal fun announcing(fragment: String) = SemanticsMatcher("announces '$fragment'") { node ->
    val texts = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    val descriptions = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    (texts + descriptions).any { fragment in it }
}

/** A node whose text or content description has an entry that is exactly [symbol]. */
internal fun announcingExactly(symbol: String) = SemanticsMatcher("announces '$symbol' as a word") { node ->
    val texts = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    val descriptions = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    (texts + descriptions).any { it.trim() == symbol }
}
