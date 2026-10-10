package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.NovenaDayRecord
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.novena.NovenaShift
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.designsystem.component.NovenaMark
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** novena의 모든 상황에 대한 상세 화면 내용(디자인 §5-5). */
class NovenaDetailUiStateTest {
    private val p = day("2026-07-14") // 07-03에 시작한 54일기도의 12일째(3일 주기: 영광)

    @Test
    fun todayCardStates() {
        // when
        val open = novenaDetailUiState(novena(onDay = 1..11), p).today

        // then
        assertEquals(
            TodayCard(
                heading = "오늘 · 7월 14일 (화)",
                spokenHeading = "오늘, 7월 14일 화요일",
                day = 12,
                title = "12일째 · 청원",
                mystery = "영광의 신비",
                guide = "영광의 신비로 묵주기도 5단을 바치며, 바라는 은총을 청해요.",
                checkLabel = "12일째 기도",
                done = false,
                message = null,
                rosary = RosaryMystery.GLORIOUS,
            ),
            open,
        )

        // when
        val ticked = novenaDetailUiState(novena(onDay = 1..12), p).today

        // then
        assertTrue(ticked.done)
        assertEquals("오늘 기도를 바쳤어요. 내일은 13일째예요.", ticked.message)

        // when & then
        assertEquals(
            "54일기도를 마쳤어요. 처음부터 마지막 날까지의 기록이 아래에 있어요.",
            novenaDetailUiState(novena(onDay = 1..54), day("2026-08-25")).today.message,
        )
        assertEquals(
            "환희의 신비로 묵주기도 5단을 바치며, 받은 은총에 감사드려요.",
            novenaDetailUiState(novena(), day("2026-07-30")).today.guide,
        )


        // given
        fun messageOn(novena: Novena, iso: String) = novenaDetailUiState(novena, day(iso)).today

        // when
        val upcoming = messageOn(novena(start = "2026-10-09"), "2026-10-05")

        // then
        assertNull(upcoming.day)
        assertEquals("10월 9일 (금)에 시작해요.", upcoming.message)
        assertEquals("8월 25일 (화)에 마친 기도예요.", messageOn(novena(onDay = 1..54), "2026-09-01").message)
        assertEquals("마치는 날(8월 25일 (화))이 지났어요.", messageOn(novena(onDay = 1..50), "2026-09-01").message)

        // when
        val archived = novenaDetailUiState(novena(onDay = 1..5, archived = true), p)

        // then
        assertEquals("보관한 기도예요. 기록은 그대로 남아 있어요.", archived.today.message)
        assertNull(archived.today.rosary)
        assertNull(archived.prompt)
        assertTrue(archived.sections.flatMap { it.cells }.all { it.actions.isEmpty() })
    }

    @Test
    fun gridSectionsFor54And9() {
        // when
        val fiftyFour = novenaDetailUiState(novena(onDay = 1..11), p)

        // then
        assertEquals("54칸 보기", fiftyFour.gridLabel)
        assertEquals(listOf("청원 · 1–27일째", "감사 · 28–54일째"), fiftyFour.sections.map { it.title })
        assertEquals(listOf("청원, 1일째부터 27일째까지", "감사, 28일째부터 54일째까지"), fiftyFour.sections.map { it.spokenTitle })
        assertEquals(
            listOf("바라는 은총을 청하는 27일이에요.", "청한 은총에 감사드리는 27일이에요. 응답을 기다리는 중이어도 감사로 바쳐요."),
            fiftyFour.sections.map { it.supporting },
        )
        assertEquals(listOf(27, 27), fiftyFour.sections.map { it.cells.size })
        val cell12 = fiftyFour.sections[0].cells[11]
        assertEquals(NovenaMark.Today, cell12.mark)
        assertEquals("12일째, 7월 14일 화요일, 청원, 영광의 신비, 오늘", cell12.spokenLabel)
        assertEquals(NovenaMark.Done, fiftyFour.sections[0].cells[0].mark)
        assertEquals("완료 11일 · 오늘 1일 · 예정 42일", fiftyFour.countsLine)


        // when
        val nine = novenaDetailUiState(novena(kind = NovenaKind.NINE, start = "2026-07-12"), p)

        // then
        assertEquals("9칸 보기", nine.gridLabel)
        assertEquals(listOf("1–9일째"), nine.sections.map { it.title })
        assertNull(nine.sections.single().supporting)
        assertEquals((1..9).toList(), nine.sections.single().cells.map { it.day })
    }

    @Test
    fun missedPromptWithAndWithoutContinue() {
        // given: 15일째이고 12~14일째는 기록이 없다.
        val q = day("2026-07-17") // 15일째, 12~14일째는 기록이 없다

        // when
        val prompt = assertNotNull(novenaDetailUiState(novena(onDay = 1..11), q).prompt)

        // then
        assertEquals("12일째부터 14일째까지 3일은 아직 기록이 없어요", prompt.message)
        assertNull(prompt.heading)
        assertEquals("12일째를 오늘 바치고, 마치는 날이 8월 25일에서 8월 28일로 바뀌어요.", prompt.continueHint)

        // given
        val blocked = novena(onDay = 1..11, extra = listOf(NovenaDayRecord(20, RecordKind.ON_DAY, day("2026-07-22"), TEST_INSTANT)))

        // when & then
        assertNull(assertNotNull(novenaDetailUiState(blocked, q).prompt).continueHint)
        assertNull(novenaDetailUiState(novena(onDay = 1..14), q).prompt)
    }

    @Test
    fun dayPanelActionsPerStatus() {
        // given
        val n = novena(
            importedThrough = 2,
            onDay = 3..5,
            extra = listOf(NovenaDayRecord(7, RecordKind.MAKEUP, day("2026-07-13"), TEST_INSTANT)),
        )
        fun panel(d: Int) = dayPanel(n, d, p)

        // when & then
        assertEquals("다른 곳에서 바친 날로 가져왔어요.", panel(1).statusLine)
        assertTrue(panel(1).actions.isEmpty())
        assertEquals("7월 5일 (일)에 바쳤어요.", panel(3).statusLine)
        assertEquals(listOf("기록 지우기"), panel(3).actions.map { it.label })
        assertEquals("7월 13일 (월)에 보충했어요.", panel(7).statusLine)
        assertEquals(listOf(DayAction.Kind.CLEAR), panel(7).actions.map { it.kind })

        // when
        val missed = panel(6)

        // then
        assertEquals("6일째 · 7월 8일 (수)", missed.heading)
        assertEquals("6일째, 7월 8일 수요일", missed.spokenHeading)
        assertEquals("청원 · 영광의 신비", missed.detail)
        assertEquals(NovenaMark.Missed, missed.mark)
        assertNull(missed.statusLine)
        assertEquals(
            listOf(
                DayAction(DayAction.Kind.ON_DAY, "그날 바쳤어요", "그날 바친 기도를 이제 표시해요."),
                DayAction(DayAction.Kind.MAKEUP, "오늘 보충했어요", "오늘 따로 바쳤다면 '보충'으로 남겨요."),
            ),
            missed.actions,
        )
        assertEquals(RosaryMystery.GLORIOUS, missed.rosary)

        // when
        val today = panel(12)

        // then
        assertEquals("오늘 바칠 날이에요.", today.statusLine)
        assertEquals(listOf(DayAction(DayAction.Kind.ON_DAY, "오늘 바쳤어요", null)), today.actions)
        assertEquals("7월 15일 (수)에 바칠 날이에요.", panel(13).statusLine)
        assertTrue(panel(13).actions.isEmpty())
        assertNull(panel(13).rosary)
    }

    @Test
    fun historyLinesForContinuations() {
        // given
        val n = novena(
            onDay = 1..11,
            shifts = listOf(NovenaShift(1, 12, day("2026-07-17")), NovenaShift(2, 15, day("2026-07-25"))),
        )

        // when & then
        assertEquals(
            listOf(
                HistoryLine(
                    "7월 17일 (금)에 12일째부터 이어 갔어요. 마치는 날이 8월 25일에서 8월 28일로 바뀌었어요.",
                    "7월 17일 금요일에 12일째부터 이어 갔어요. 마치는 날이 8월 25일에서 8월 28일로 바뀌었어요.",
                ),
                HistoryLine(
                    "7월 25일 (토)에 15일째부터 이어 갔어요. 마치는 날이 8월 28일에서 9월 2일로 바뀌었어요.",
                    "7월 25일 토요일에 15일째부터 이어 갔어요. 마치는 날이 8월 28일에서 9월 2일로 바뀌었어요.",
                ),
            ),
            novenaDetailUiState(n, day("2026-07-26")).history,
        )
        assertEquals("7월 3일 (금) 시작 · 9월 2일 (수) 마침", novenaDetailUiState(n, day("2026-07-26")).datesLine)
        assertTrue(novenaDetailUiState(novena(), p).history.isEmpty())
    }

    @Test
    fun finishedSummary() {
        // when
        val state = novenaDetailUiState(novena(onDay = 1..54, intention = "감사의 기도"), day("2026-09-01"))

        // then
        assertEquals("54일기도", state.title)
        assertEquals("완료 54일", state.countsLine)
        assertEquals("7월 3일 금요일에 시작해서 8월 25일 화요일에 마쳐요", state.spokenDatesLine)
        assertEquals("감사의 기도", state.intention)
        assertNull(state.prompt)
        assertNull(state.today.day)
    }

    @Test
    fun rosaryLinkOnlyWithACycle() {
        // given
        val plain = novena(kind = NovenaKind.NINE, cycle = MysteryCycle.NONE, start = "2026-07-12")

        // when
        val state = novenaDetailUiState(plain, p)

        // then
        assertNull(state.today.rosary)
        assertNull(state.today.mystery)
        assertEquals("오늘도 같은 지향으로 기도를 이어 가요.", state.today.guide)
        assertNull(dayPanel(plain, 3, p).rosary)
        assertNull(dayPanel(plain, 3, p).detail)

        // given
        val rosary = novena(kind = NovenaKind.NINE, cycle = MysteryCycle.FOUR_DAY, start = "2026-07-12")

        // when & then
        assertEquals(RosaryMystery.SORROWFUL, novenaDetailUiState(rosary, p).today.rosary) // 환희·빛·고통·영광 중 3일째
    }
}
