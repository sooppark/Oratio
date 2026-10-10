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
 * 제품 컴포넌트의 접근성(semantics)을 확인한다(docs/03 §6, design §6): 역할, 상태, 병합된 라벨,
 * 화면 낭독기에서 빠지는 장식 기호, 48dp 터치 영역.
 *
 * 일부러 OratioTheme 없이 실행한다. 컴포넌트는 기본 테마 값(시스템 글꼴)으로도 동작해야 한다.
 * 예시 문자열은 직접 쓴 것이고, 날짜 이름은 예시 데이터다.
 */
@OptIn(ExperimentalTestApi::class)
class ComponentSemanticsTest {

    // ---- TodayChecklistItem ----

    /** 체크리스트 항목은 상태를 소리로 알리는 체크박스 하나다. */
    @Test
    fun checklistItemIsOneCheckboxWithSpokenState() = runComposeUiTest {
        // given
        setContent {
            var checked by remember { mutableStateOf(false) }
            TodayChecklistItem("삼종기도", checked, { checked = it }, timeLabel = "정오")
        }
        val item = onNode(withRole(Role.Checkbox))

        // when & then
        item.assertIsOff()
            .assert(withState("완료 안 됨"))
            .assertTextEquals("삼종기도", "정오")
            .assertHeightIsAtLeast(48.dp)
        item.performClick()
        item.assertIsOn()
            .assert(withState("완료됨"))
            // 체크 표시와 화면에 보이는 완료됨 글자는 상태 위에 덧붙여 읽히지 않는다.
            .assertTextEquals("삼종기도", "정오")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
        onAllNodes(withRole(Role.Image), useUnmergedTree = true).assertCountEquals(0)
    }

    /** 체크리스트 항목은 상태 문구를 바꿔 쓸 수 있고 비활성화할 수 있다. */
    @Test
    fun checklistItemUsesCustomStateLabelsAndCanBeDisabled() = runComposeUiTest {
        // given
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

        // when & then
        onNode(withRole(Role.Checkbox))
            .assertIsOn()
            .assertIsNotEnabled()
            .assert(withState("바침"))
            .assertTextEquals("묵주기도", "오늘은 환희의 신비")
    }

    // ---- LiturgicalDayHeader ----

    /** 헤더는 한 문구로 읽히는 헤딩 하나다. */
    @Test
    fun headerIsOneHeadingReadAsOnePhrase() = runComposeUiTest {
        // given
        setContent {
            LiturgicalDayHeader(
                seasonLabel = "연중 시기",
                colorLabel = "녹색",
                colorAccent = OratioAccent.Green,
                dayLabel = "연중 제26주간 월요일",
                devotionNote = "10월은 묵주 기도 성월입니다.",
            )
        }

        // when & then
        onAllNodes(isHeading()).assertCountEquals(1)
        onNode(isHeading())
            .assertContentDescriptionEquals("연중 시기, 녹색, 연중 제26주간 월요일")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        // 화면에 보이는 부분(과 장식용 색 견본)은 따로 노출되지 않는다. 화면 낭독기는 병합된 트리를 받는다.
        // 병합하지 않은 테스트 트리에는 clearAndSetSemantics 노드의 자식이 여전히 나타난다.
        onAllNodesWithText("녹색", substring = true).assertCountEquals(0)
        onAllNodesWithText("연중 제26주간 월요일").assertCountEquals(0)
        // 신심 안내 문구는 별개의 일반 글자 노드로 남는다.
        onNodeWithText("10월은 묵주 기도 성월입니다.").assert(!isHeading())
    }

    /** 축일이 있는 헤더는 축일 이름과 등급을 함께 읽는다. */
    @Test
    fun headerWithCelebrationReadsCelebrationAndRank() = runComposeUiTest {
        // given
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

        // when & then
        onNode(isHeading()).assertContentDescriptionEquals("연중 시기, 홍색, 연중 제25주일, 한국 순교자들, 대축일")
        onAllNodesWithText("대축일", substring = true).assertCountEquals(0)
    }

    // ---- OratioBottomBar ----

    /** 하단 바의 탭은 탭 역할, 선택 상태, 위치 정보를 갖는다. */
    @Test
    fun bottomBarTabsHaveTabRoleSelectionAndPosition() = runComposeUiTest {
        // given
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

        // when & then
        tabs.assertCountEquals(4)
        Tabs.forEachIndexed { index, item ->
            tabs[index]
                .assertTextEquals(item.label) // 아이콘은 읽히지 않는다
                .assert(withColumnIndex(index))
                .assertHeightIsAtLeast(48.dp)
                .assertWidthIsAtLeast(48.dp)
        }
        tabs[0].assertIsSelected()
        tabs[1].assertIsNotSelected()

        tabs[2].performClick()
        tabs[2].assertIsSelected()
        tabs[0].assertIsNotSelected()
        // 현재 탭을 다시 선택해도 알려 준다(루트로 돌아갈지는 호스트가 정한다).
        tabs[2].performClick()
        assertEquals(2, selections)

        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
            .assert(withColumnCount(4))
        onAllNodes(withRole(Role.Image), useUnmergedTree = true).assertCountEquals(0)
    }

    // ---- OratioTopBar ----

    /** 상단 바의 제목은 헤딩이고 뒤로 가기는 이름 있는 버튼이다. */
    @Test
    fun topBarTitleIsHeadingAndBackIsALabelledButton() = runComposeUiTest {
        // given
        var backs = 0
        setContent {
            OratioTopBar(title = "기도 기록", onBack = { backs++ }, windowInsets = WindowInsets(0.dp))
        }

        // when & then
        onNode(isHeading()).assertTextEquals("기도 기록")
        onNodeWithContentDescription("뒤로")
            .assert(withRole(Role.Button))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, backs)
    }

    /** 뒤로 가기가 없는 상단 바에는 버튼이 없다. */
    @Test
    fun topBarWithoutBackHasNoButton() = runComposeUiTest {
        // given
        setContent { OratioTopBar(title = "나", windowInsets = WindowInsets(0.dp)) }

        // when & then
        onAllNodes(withRole(Role.Button)).assertCountEquals(0)
        onNode(isHeading()).assertTextEquals("나")
    }

    // ---- OratioButton ----

    /** 버튼은 글자만 읽히는 버튼이고 48dp 이상이다. */
    @Test
    fun buttonsAreButtonsWithTextOnlyAndAtLeast48dp() = runComposeUiTest {
        // given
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

        // when & then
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

    /** 토글은 켜짐·꺼짐 상태를 분명히 밝히는 스위치다. */
    @Test
    fun toggleIsASwitchWithExplicitOnOffState() = runComposeUiTest {
        // given
        setContent {
            var checked by remember { mutableStateOf(false) }
            OratioToggle("기도 알림", checked, { checked = it }, description = "정한 시간에 알려 드립니다.")
        }
        val toggle = onNode(withRole(Role.Switch))

        // when & then
        toggle.assertIsOff()
            .assert(withState("꺼짐"))
            // 화면에 보이는 꺼짐 글자는 한 번 더 읽히지 않는다.
            .assertTextEquals("기도 알림", "정한 시간에 알려 드립니다.")
            .assertHeightIsAtLeast(48.dp)
        toggle.performClick()
        toggle.assertIsOn()
            .assert(withState("켜짐"))
            .assertTextEquals("기도 알림", "정한 시간에 알려 드립니다.")
        onAllNodesWithText("켜짐", useUnmergedTree = true).assertCountEquals(0)
    }

    // ---- OratioChip ----

    /** 라디오 칩은 체크 표시를 읽지 않고 선택 상태를 보여 준다. */
    @Test
    fun radioChipsShowSelectionWithoutReadingTheCheckMark() = runComposeUiTest {
        // given
        setContent {
            var mode by remember { mutableStateOf("라이트") }
            Column {
                listOf("시스템 설정", "라이트", "다크").forEach { option ->
                    OratioChip(option, selected = option == mode, onClick = { mode = option })
                }
            }
        }
        val chips = onAllNodes(withRole(Role.RadioButton))

        // when & then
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

    /** 체크박스 칩은 누를 때마다 켜지고 꺼진다. */
    @Test
    fun checkboxChipsToggle() = runComposeUiTest {
        // given
        setContent {
            var picked by remember { mutableStateOf(false) }
            OratioChip("묵주기도", selected = picked, onClick = { picked = !picked }, role = Role.Checkbox)
        }
        val chip = onNode(withRole(Role.Checkbox))

        // when & then
        chip.assertIsOff().assertTextEquals("묵주기도").assertHeightIsAtLeast(48.dp)
        chip.performClick()
        chip.assertIsOn().assertTextEquals("묵주기도")
    }

    // ---- OratioSectionHeader · EmptyState · OratioCard ----

    /** 구역 제목과 빈 상태의 제목은 헤딩이다. */
    @Test
    fun sectionHeaderAndEmptyStateTitlesAreHeadings() = runComposeUiTest {
        // given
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

        // when & then
        onAllNodes(isHeading()).assertCountEquals(2)
        onNodeWithText("오늘의 기도").assert(isHeading())
        onNodeWithText("새벽 3시까지는 어제 기도로 기록돼요").assert(!isHeading())
        onNodeWithText("아직 고른 기도가 없어요").assert(isHeading())
        onNodeWithText("매일 바칠 기도를 골라 볼까요?").assert(!isHeading())
        onAllNodes(withRole(Role.Button)).assertCountEquals(2)
    }

    // ---- OratioIconImage ----

    /** 아이콘은 설명이 있을 때만 이미지로 노출된다. */
    @Test
    fun iconsAreImagesOnlyWhenDescribed() = runComposeUiTest {
        // given
        setContent {
            Column {
                OratioIcon.entries.forEach { OratioIconImage(it, contentDescription = null) }
                OratioIconImage(OratioIcon.OpenExternal, contentDescription = "외부에서 열림")
            }
        }

        // when & then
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

/** 글자나 contentDescription에 [fragment]를 포함한 노드. */
internal fun announcing(fragment: String) = SemanticsMatcher("announces '$fragment'") { node ->
    val texts = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    val descriptions = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    (texts + descriptions).any { fragment in it }
}

/** 글자나 contentDescription 항목 중 정확히 [symbol]인 것이 있는 노드. */
internal fun announcingExactly(symbol: String) = SemanticsMatcher("announces '$symbol' as a word") { node ->
    val texts = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    val descriptions = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    (texts + descriptions).any { it.trim() == symbol }
}
