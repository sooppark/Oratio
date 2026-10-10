package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.NovenaKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NovenaListUiStateTest {
    private val p = day("2026-07-14") // 07-03에 시작한 novena의 12일째

    @Test
    fun emptyStateOffersBothStarts() {
        // when
        val state = novenaListUiState(emptyList(), p)

        // then
        assertTrue(state.isEmpty)
        assertTrue(state.canStart)
    }

    @Test
    fun activeAndPastAreGrouped() {
        // given
        val ongoing = novena(id = 1, onDay = 1..11, intention = "어머니의 건강을 위하여")
        val second = novena(id = 2, start = "2026-07-10", onDay = 1..4)
        val nine = novena(id = 5, kind = NovenaKind.NINE, start = "2026-07-12", onDay = 1..2)
        val finished = novena(id = 3, start = "2026-05-01", onDay = 1..54)
        val archived = novena(id = 4, kind = NovenaKind.NINE, start = "2026-06-01", archived = true)

        // when
        val state = novenaListUiState(listOf(ongoing, second, nine, finished, archived), p)

        // then
        assertFalse(state.isEmpty)
        assertEquals(listOf(1L, 2L, 5L), state.active.map { it.id })
        val first = state.active[0]
        // 진행 중인 54일기도 둘은 시작일로 구분하고, 9일기도는 이름만 쓴다.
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
        // given
        val four = (1..4).map { novena(id = it.toLong(), start = "2026-07-0$it") }
        val threeAndArchived = four.take(3) + novena(id = 9, archived = true)
        val threeAndFinished = four.take(3) + novena(id = 9, start = "2026-05-01", onDay = 1..54)

        // when & then
        assertFalse(novenaListUiState(four, p).canStart)
        assertTrue(novenaListUiState(threeAndArchived, p).canStart)
        assertTrue(novenaListUiState(threeAndFinished, p).canStart)
    }

    @Test
    fun upcomingShowsItsStartDate() {
        // given
        val upcoming = novena(start = "2026-10-09")

        // when & then
        assertEquals("10월 9일 (금)에 시작해요", novenaListUiState(listOf(upcoming), day("2026-10-05")).active.single().todayLine)
    }

    @Test
    fun anUnansweredRunKeepsTheNovenaListedWithItsPrompt() {
        // given: 08-25에 끝났지만 51~54일째가 기록되지 않았다. 안내와 함께 여전히 진행 중이다.
        val ended = novena(onDay = 1..50)

        // when
        val item = novenaListUiState(listOf(ended), day("2026-09-01")).active.single()

        // then
        assertEquals("마치는 날(8월 25일 (화))이 지났어요", item.todayLine)
        val prompt = assertNotNull(item.prompt)
        assertEquals("51일째부터 54일째까지 4일은 아직 기록이 없어요", prompt.message)
        assertEquals("51일째를 오늘 바치고, 마치는 날이 8월 25일에서 9월 4일로 바뀌어요.", prompt.continueHint)
    }
}
