package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * NovenaProgress와 MonthCalendar를 화면 낭독기와 큰 글자에서 확인한다(docs/02 §8-1, docs/03 §6-6).
 * 예시 문자열만 쓴다.
 */
@OptIn(ExperimentalTestApi::class)
class NovenaComponentsSemanticsTest {
    private fun cell(day: Int, mark: NovenaMark = NovenaMark.Upcoming, word: String = "예정", actions: List<NovenaCellAction> = emptyList()) =
        NovenaCell(day, "$day", word, "${day}일째, $word", mark, actions)

    private fun nineDays() = listOf(NovenaCellSection("1–9일째", (1..9).map { cell(it) }, spokenTitle = "1일째부터 9일째까지"))

    /** 칸은 한 문구로 읽히는 버튼 하나다. */
    @Test
    fun cellIsOneButtonReadAsOnePhrase() = runComposeUiTest {
        // given
        setContent { NovenaProgress(nineDays(), selectedDay = null, onDayClick = {}) }

        // when & then
        onAllNodes(withRole(Role.Button)).assertCountEquals(9)
        onNode(hasContentDescription("3일째, 예정"))
            .assert(withRole(Role.Button))
            .assert(withClickLabel("자세히 보기"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        // 화면에 보이는 숫자와 단어는 따로 읽히지 않는다.
        onAllNodesWithText("예정").assertCountEquals(0)
        onAllNodesWithText("3").assertCountEquals(0)
    }

    /** 선택한 칸은 선택 상태이고 자기 동작을 제공한다. */
    @Test
    fun selectedCellIsSelectedAndOffersItsActions() = runComposeUiTest {
        // given
        var clicked: Int? = null
        val done = mutableListOf<String>()
        val actions = listOf("그날 바쳤어요", "오늘 보충했어요").map { label -> NovenaCellAction(label) { done += label } }
        setContent {
            NovenaProgress(
                listOf(NovenaCellSection("1–9일째", (1..9).map { if (it == 4) cell(4, NovenaMark.Missed, "미완료", actions) else cell(it) })),
                selectedDay = 4,
                onDayClick = { clicked = it },
            )
        }

        // when
        val missed = onNode(hasContentDescription("4일째, 미완료"))
        val custom = missed.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        custom.last().action()
        onNode(hasContentDescription("5일째, 예정")).assertIsNotSelected().performClick()

        // then
        missed.assertIsSelected()
        assertEquals(listOf("그날 바쳤어요", "오늘 보충했어요"), custom.map { it.label })
        assertEquals(listOf("오늘 보충했어요"), done)
        assertEquals(5, clicked)
    }

    /** 구역 제목은 헤딩이고 범례는 글자일 뿐이다. */
    @Test
    fun sectionsAreHeadingsAndLegendIsText() = runComposeUiTest {
        // given
        setContent {
            Column {
                NovenaProgress(
                    listOf(
                        NovenaCellSection("청원 · 1–27일째", (1..27).map { cell(it) }, spokenTitle = "청원, 1일째부터 27일째까지"),
                        NovenaCellSection("감사 · 28–54일째", (28..54).map { cell(it) }, spokenTitle = "감사, 28일째부터 54일째까지"),
                    ),
                    selectedDay = null,
                    onDayClick = {},
                )
                NovenaLegend(mapOf(NovenaMark.Done to "완료", NovenaMark.Imported to "가져옴"))
            }
        }

        // when & then
        val headings = onAllNodes(isHeading())
        headings.assertCountEquals(2)
        headings[0].assertContentDescriptionEquals("청원, 1일째부터 27일째까지")
        headings[1].assertContentDescriptionEquals("감사, 28일째부터 54일째까지")
        onNodeWithText("가져옴").assert(!isHeading()).assert(!hasClickAction())
        onNodeWithText("완료").assert(!hasClickAction())
    }

    /** 큰 글자에서도 칸이 48dp 이상이다. */
    @Test
    fun cellsStayAtLeast48dpAtLargeFont() = runComposeUiTest {
        // given
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                // 화면은 스크롤된다(OratioScrollingScreen). 앱에서처럼 격자의 높이는 제한이 없다.
                Box(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                    NovenaProgress(
                        listOf(NovenaCellSection("1–54일째", (1..54).map { cell(it, NovenaMark.Missed, "미완료") })),
                        selectedDay = null,
                        onDayClick = {},
                    )
                }
            }
        }

        // when
        val cells = onAllNodes(withRole(Role.Button))
        val tops = (0 until 4).map { cells[it].fetchSemanticsNode().boundsInRoot.top }

        // then
        cells.assertCountEquals(54)
        (0 until 54).forEach { cells[it].assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp) }
        // 2.0배에서는 3열이다. 1~3일째는 같은 줄이고 4일째부터 다음 줄이다.
        assertEquals(tops[0], tops[1])
        assertEquals(tops[0], tops[2])
        assertTrue(tops[3] > tops[0])
    }

    /** 월 달력은 노벤나 날짜만 읽는다. */
    @Test
    fun monthCalendarReadsOnlyNovenaDays() = runComposeUiTest {
        // given
        // 2026년 7월은 수요일에 시작하고, 노벤나는 3일에 시작한다.
        val dates: List<CalendarDay?> = List(3) { null } + (1..31).map { date ->
            if (date >= 3) {
                CalendarDay("$date", key = date - 2, mark = NovenaMark.Done, markLabel = "완료", spokenLabel = "7월 ${date}일, ${date - 2}일째, 완료")
            } else {
                CalendarDay("$date")
            }
        }
        val month = CalendarMonthModel(
            title = "2026년 7월",
            weekdayLabels = listOf("일", "월", "화", "수", "목", "금", "토"),
            weeks = (dates + List(1) { null }).chunked(7),
            agenda = (3..31).map { CalendarAgendaRow(it - 2, "7월 ${it}일 · ${it - 2}일째", NovenaMark.Done, "완료") },
        )
        var selected: Int? = null
        setContent {
            Box(Modifier.width(360.dp).verticalScroll(rememberScrollState())) {
                Column {
                    MonthCalendar(month, selectedKey = 3, onSelect = { selected = it })
                    MonthCalendar(month, selectedKey = null, onSelect = {}, forceAgenda = true)
                }
            }
        }

        // when & then
        // 격자의 노벤나 날 29개 + 목록 행 29개이고, 1~2일과 요일 줄은 노출하지 않는다.
        onAllNodes(withRole(Role.Button)).assertCountEquals(58)
        onAllNodes(isHeading()).assertCountEquals(2)
        onAllNodes(isHeading())[0].assertTextEquals("2026년 7월")
        onAllNodesWithText("수").assertCountEquals(0)
        onAllNodesWithText("1").assertCountEquals(0)
        onNode(hasContentDescription("7월 5일, 3일째, 완료")).assertIsSelected()
        onNode(hasContentDescription("7월 6일, 4일째, 완료")).performClick()
        assertEquals(4, selected)
        onNode(hasContentDescription("7월 3일 · 1일째, 완료")).assert(withRole(Role.Button)).assertHeightIsAtLeast(48.dp)
    }

    /** 월 달력의 날짜도 격자처럼 자기 동작을 제공한다. */
    @Test
    fun monthCalendarDaysOfferTheirActionsLikeTheGrid() = runComposeUiTest {
        // given
        // 2026년 7월은 1일(수요일)부터 시작한다. 2일(7월 2일)에는 할 일이 있고 1일에는 없다.
        val dates: List<CalendarDay?> = List(3) { null } + (1..31).map { date ->
            CalendarDay("$date", key = date, mark = NovenaMark.Missed, markLabel = "미완료", spokenLabel = "7월 ${date}일, ${date}일째, 미완료")
        }
        val month = CalendarMonthModel(
            title = "2026년 7월",
            weekdayLabels = listOf("일", "월", "화", "수", "목", "금", "토"),
            weeks = (dates + List(1) { null }).chunked(7),
            agenda = (1..31).map { CalendarAgendaRow(it, "7월 ${it}일 · ${it}일째", NovenaMark.Missed, "미완료") },
        )
        val done = mutableListOf<Pair<Int, String>>()
        val actions: (Int) -> List<NovenaCellAction> = { key ->
            if (key == 2) listOf("그날 바쳤어요", "오늘 보충했어요").map { label -> NovenaCellAction(label) { done += key to label } } else emptyList()
        }
        setContent {
            Box(Modifier.width(360.dp).verticalScroll(rememberScrollState())) {
                Column {
                    MonthCalendar(month, selectedKey = null, onSelect = {}, actions = actions)
                    MonthCalendar(month, selectedKey = null, onSelect = {}, forceAgenda = true, actions = actions)
                }
            }
        }

        // when
        val cell = onNode(hasContentDescription("7월 2일, 2일째, 미완료")).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        val row = onNode(hasContentDescription("7월 2일 · 2일째, 미완료")).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        cell.first().action()
        row.last().action()

        // then
        assertEquals(listOf("그날 바쳤어요", "오늘 보충했어요"), cell.map { it.label })
        assertEquals(listOf("그날 바쳤어요", "오늘 보충했어요"), row.map { it.label })
        assertEquals(listOf(2 to "그날 바쳤어요", 2 to "오늘 보충했어요"), done)
        // 할 일이 없는 날은 동작을 제공하지 않는다.
        onNode(hasContentDescription("7월 1일, 1일째, 미완료")).assert(SemanticsMatcher.keyNotDefined(SemanticsActions.CustomActions))
        onNode(hasContentDescription("7월 1일 · 1일째, 미완료")).assert(SemanticsMatcher.keyNotDefined(SemanticsActions.CustomActions))
    }
}
