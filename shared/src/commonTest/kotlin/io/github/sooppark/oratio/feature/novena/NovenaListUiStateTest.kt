package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.NovenaKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NovenaListUiStateTest {
    private val p = day("2026-07-14") // day 12 of a novena that started 07-03

    @Test
    fun emptyStateOffersBothStarts() {
        val state = novenaListUiState(emptyList(), p)
        assertTrue(state.isEmpty)
        assertTrue(state.canStart)
    }

    @Test
    fun activeAndPastAreGrouped() {
        val ongoing = novena(id = 1, onDay = 1..11, intention = "어머니의 건강을 위하여")
        val second = novena(id = 2, start = "2026-07-10", onDay = 1..4)
        val nine = novena(id = 5, kind = NovenaKind.NINE, start = "2026-07-12", onDay = 1..2)
        val finished = novena(id = 3, start = "2026-05-01", onDay = 1..54)
        val archived = novena(id = 4, kind = NovenaKind.NINE, start = "2026-06-01", archived = true)
        val state = novenaListUiState(listOf(ongoing, second, nine, finished, archived), p)

        assertFalse(state.isEmpty)
        assertEquals(listOf(1L, 2L, 5L), state.active.map { it.id })
        val first = state.active[0]
        // Two active 54-day novenas are told apart by their start; the 9-day one keeps its plain name.
        assertEquals("54일기도 · 7월 3일 시작", first.title)
        assertEquals("54일기도 · 7월 10일 시작", state.active[1].title)
        assertEquals("9일기도", state.active[2].title)
        assertEquals("12일째 · 청원 · 영광의 신비", first.todayLine)
        assertEquals("7월 3일 (금) 시작 · 8월 25일 (화) 마침", first.datesLine)
        assertEquals("7월 3일 금요일에 시작해서 8월 25일 화요일에 마쳐요", first.spokenDatesLine)
        assertEquals("54일 중 11일 바쳤어요", first.progressLine)
        assertEquals("지향: 어머니의 건강을 위하여", first.intentionPreview)
        assertNull(first.prompt)
        assertEquals("3일째", state.active[2].todayLine)

        assertEquals(
            listOf("54일기도 · 2026년 5월 1일 – 6월 23일 · 마침", "9일기도 · 2026년 6월 1일 – 6월 9일 · 보관함"),
            state.past.map { it.text },
        )
        assertEquals("9일기도, 2026년 6월 1일부터 6월 9일까지, 보관함", state.past[1].spokenText)
    }

    @Test
    fun capDisablesStarting() {
        val four = (1..4).map { novena(id = it.toLong(), start = "2026-07-0$it") }
        assertFalse(novenaListUiState(four, p).canStart)
        val threeAndArchived = four.take(3) + novena(id = 9, archived = true)
        assertTrue(novenaListUiState(threeAndArchived, p).canStart)
        val threeAndFinished = four.take(3) + novena(id = 9, start = "2026-05-01", onDay = 1..54)
        assertTrue(novenaListUiState(threeAndFinished, p).canStart)
    }

    @Test
    fun upcomingShowsItsStartDate() {
        val upcoming = novena(start = "2026-10-09")
        assertEquals("10월 9일 (금)에 시작해요", novenaListUiState(listOf(upcoming), day("2026-10-05")).active.single().todayLine)
    }

    @Test
    fun anUnansweredRunKeepsTheNovenaListedWithItsPrompt() {
        // Ended 08-25 with days 51–54 unrecorded: still active, with the prompt.
        val ended = novena(onDay = 1..50)
        val item = novenaListUiState(listOf(ended), day("2026-09-01")).active.single()
        assertEquals("마치는 날(8월 25일 (화))이 지났어요", item.todayLine)
        val prompt = assertNotNull(item.prompt)
        assertEquals("51일째부터 54일째까지 4일은 아직 기록이 없어요", prompt.message)
        assertEquals("51일째를 오늘 바치고, 마치는 날이 8월 25일에서 9월 4일로 바뀌어요.", prompt.continueHint)
    }
}
