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
 * NovenaProgress and MonthCalendar for screen readers and large fonts (docs/02 §8-1, docs/03 §6-6).
 * Sample strings only.
 */
@OptIn(ExperimentalTestApi::class)
class NovenaComponentsSemanticsTest {
    private fun cell(day: Int, mark: NovenaMark = NovenaMark.Upcoming, word: String = "예정", actions: List<NovenaCellAction> = emptyList()) =
        NovenaCell(day, "$day", word, "${day}일째, $word", mark, actions)

    private fun nineDays() = listOf(NovenaCellSection("1–9일째", (1..9).map { cell(it) }, spokenTitle = "1일째부터 9일째까지"))

    @Test
    fun cellIsOneButtonReadAsOnePhrase() = runComposeUiTest {
        setContent { NovenaProgress(nineDays(), selectedDay = null, onDayClick = {}) }
        onAllNodes(withRole(Role.Button)).assertCountEquals(9)
        onNode(hasContentDescription("3일째, 예정"))
            .assert(withRole(Role.Button))
            .assert(withClickLabel("자세히 보기"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
        // The visible number and word are not read on their own.
        onAllNodesWithText("예정").assertCountEquals(0)
        onAllNodesWithText("3").assertCountEquals(0)
    }

    @Test
    fun selectedCellIsSelectedAndOffersItsActions() = runComposeUiTest {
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
        val missed = onNode(hasContentDescription("4일째, 미완료"))
        missed.assertIsSelected()
        val custom = missed.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("그날 바쳤어요", "오늘 보충했어요"), custom.map { it.label })
        custom.last().action()
        assertEquals(listOf("오늘 보충했어요"), done)

        onNode(hasContentDescription("5일째, 예정")).assertIsNotSelected().performClick()
        assertEquals(5, clicked)
    }

    @Test
    fun sectionsAreHeadingsAndLegendIsText() = runComposeUiTest {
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
        val headings = onAllNodes(isHeading())
        headings.assertCountEquals(2)
        headings[0].assertContentDescriptionEquals("청원, 1일째부터 27일째까지")
        headings[1].assertContentDescriptionEquals("감사, 28일째부터 54일째까지")
        onNodeWithText("가져옴").assert(!isHeading()).assert(!hasClickAction())
        onNodeWithText("완료").assert(!hasClickAction())
    }

    @Test
    fun cellsStayAtLeast48dpAtLargeFont() = runComposeUiTest {
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                // Screens scroll (OratioScrollingScreen): the grid gets unbounded height, as it does in the app.
                Box(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                    NovenaProgress(
                        listOf(NovenaCellSection("1–54일째", (1..54).map { cell(it, NovenaMark.Missed, "미완료") })),
                        selectedDay = null,
                        onDayClick = {},
                    )
                }
            }
        }
        val cells = onAllNodes(withRole(Role.Button))
        cells.assertCountEquals(54)
        (0 until 54).forEach { cells[it].assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp) }
        // Three columns at 2.0×: days 1–3 share a row, day 4 starts the next one.
        val tops = (0 until 4).map { cells[it].fetchSemanticsNode().boundsInRoot.top }
        assertEquals(tops[0], tops[1])
        assertEquals(tops[0], tops[2])
        assertTrue(tops[3] > tops[0])
    }

    @Test
    fun monthCalendarReadsOnlyNovenaDays() = runComposeUiTest {
        // July 2026: starts on a Wednesday; the novena starts on the 3rd.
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
        // 29 novena days in the grid + 29 list rows; dates 1–2 and the weekday row are not exposed.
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

    @Test
    fun monthCalendarDaysOfferTheirActionsLikeTheGrid() = runComposeUiTest {
        // July 2026 from the 1st (a Wednesday): day 2 is 7월 2일 and has something to do; day 1 has nothing.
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
        val cell = onNode(hasContentDescription("7월 2일, 2일째, 미완료")).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        val row = onNode(hasContentDescription("7월 2일 · 2일째, 미완료")).fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("그날 바쳤어요", "오늘 보충했어요"), cell.map { it.label })
        assertEquals(listOf("그날 바쳤어요", "오늘 보충했어요"), row.map { it.label })
        cell.first().action()
        row.last().action()
        assertEquals(listOf(2 to "그날 바쳤어요", 2 to "오늘 보충했어요"), done)
        // A day with nothing to do offers no actions.
        onNode(hasContentDescription("7월 1일, 1일째, 미완료")).assert(SemanticsMatcher.keyNotDefined(SemanticsActions.CustomActions))
        onNode(hasContentDescription("7월 1일 · 1일째, 미완료")).assert(SemanticsMatcher.keyNotDefined(SemanticsActions.CustomActions))
    }
}
