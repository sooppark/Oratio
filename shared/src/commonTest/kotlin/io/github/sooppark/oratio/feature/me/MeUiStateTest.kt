package io.github.sooppark.oratio.feature.me

import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.ThemeMode
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

class MeUiStateTest {
    @Test
    fun everyChecklistItemIsListedInOrderWithItsState() {
        val state = meUiState(AppSettings())
        assertEquals(listOf("삼종기도", "아침기도", "저녁기도", "묵주기도", "성찰"), state.checklist.map { it.label })
        assertEquals(ChecklistItem.entries, state.checklist.map { it.item })
        // Defaults: 삼종기도 and 묵주기도 on.
        assertEquals(listOf(true, false, false, true, false), state.checklist.map { it.enabled })
        assertEquals("부활 시기에는 부활 삼종기도로 바뀌어요", state.checklist.first().description)
        assertTrue(state.checklist.drop(1).all { it.description == null })
    }

    @Test
    fun themeModeAndPinnedAccentAreTakenAsStored() {
        val state = meUiState(AppSettings(themeMode = ThemeMode.DARK, pinnedAccent = PinnedAccent.ROSE, enabledChecklist = emptySet()))
        assertEquals(ThemeMode.DARK, state.themeMode)
        assertEquals(PinnedAccent.ROSE, state.pinnedAccent)
        assertTrue(state.checklist.none { it.enabled })
        assertNull(meUiState(AppSettings()).pinnedAccent)
    }

    @Test
    fun togglingAChecklistItemKeepsTheOthers() {
        val start = AppSettings(enabledChecklist = setOf(ChecklistItem.ANGELUS, ChecklistItem.ROSARY))
        assertEquals(
            setOf(ChecklistItem.ANGELUS, ChecklistItem.ROSARY, ChecklistItem.EXAMEN),
            start.withChecklistItem(ChecklistItem.EXAMEN, enabled = true).enabledChecklist,
        )
        assertEquals(setOf(ChecklistItem.ROSARY), start.withChecklistItem(ChecklistItem.ANGELUS, enabled = false).enabledChecklist)
        // Idempotent both ways.
        assertEquals(start, start.withChecklistItem(ChecklistItem.ROSARY, enabled = true))
        assertEquals(start, start.withChecklistItem(ChecklistItem.MORNING, enabled = false))
    }

    @Test
    fun chipLabelsNameEveryOptionInWords() {
        assertEquals(listOf("시스템 설정", "라이트", "다크"), ThemeMode.entries.map { it.label })
        assertEquals(listOf("녹색", "자색", "장미색", "금색", "홍색"), PinnedAccent.entries.map { it.label })
        assertEquals("자동", AUTO_ACCENT_LABEL)
    }

    @Test
    fun debugClockStatusShowsTheAppTimeAndPrayerDay() {
        val beforeBoundary = debugClockStatus(LocalDateTime.parse("2026-04-05T02:59:30"), LocalTime(3, 0), offset = (-181).days)
        assertEquals("앱 시각 2026-04-05 02:59:30 · 기도일 2026-04-04", beforeBoundary.summary)
        assertTrue(beforeBoundary.shifted)
        assertEquals("시계를 옮긴 상태예요. 앱을 다시 켜면 실제 시각으로 돌아가요.", beforeBoundary.note)

        val real = debugClockStatus(LocalDateTime.parse("2026-10-03T03:00:05"), LocalTime(3, 0), offset = Duration.ZERO)
        assertEquals("앱 시각 2026-10-03 03:00:05 · 기도일 2026-10-03", real.summary)
        assertFalse(real.shifted)
        assertEquals("실제 시각이에요.", real.note)
    }
}
