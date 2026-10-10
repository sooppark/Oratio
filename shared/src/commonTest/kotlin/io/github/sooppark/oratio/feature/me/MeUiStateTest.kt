package io.github.sooppark.oratio.feature.me

import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MeUiStateTest {
    @Test
    fun everyChecklistItemIsListedInOrderWithItsState() {
        // when
        val state = meUiState(AppSettings())

        // then
        assertEquals(listOf("삼종기도", "아침기도", "저녁기도", "묵주기도", "성찰"), state.checklist.map { it.label })
        assertEquals(ChecklistItem.entries, state.checklist.map { it.item })
        // 기본값은 삼종기도와 묵주기도가 켜져 있다.
        assertEquals(listOf(true, false, false, true, false), state.checklist.map { it.enabled })
        assertEquals("부활 시기에는 부활 삼종기도로 바뀌어요", state.checklist.first().description)
        assertTrue(state.checklist.drop(1).all { it.description == null })
        assertTrue(meUiState(AppSettings(enabledChecklist = emptySet())).checklist.none { it.enabled })
    }

    @Test
    fun togglingAChecklistItemKeepsTheOthers() {
        // given
        val start = AppSettings(enabledChecklist = setOf(ChecklistItem.ANGELUS, ChecklistItem.ROSARY))

        // when & then
        assertEquals(
            setOf(ChecklistItem.ANGELUS, ChecklistItem.ROSARY, ChecklistItem.EXAMEN),
            start.withChecklistItem(ChecklistItem.EXAMEN, enabled = true).enabledChecklist,
        )
        assertEquals(setOf(ChecklistItem.ROSARY), start.withChecklistItem(ChecklistItem.ANGELUS, enabled = false).enabledChecklist)
        // 어느 방향이든 멱등이다.
        assertEquals(start, start.withChecklistItem(ChecklistItem.ROSARY, enabled = true))
        assertEquals(start, start.withChecklistItem(ChecklistItem.MORNING, enabled = false))
    }
}
