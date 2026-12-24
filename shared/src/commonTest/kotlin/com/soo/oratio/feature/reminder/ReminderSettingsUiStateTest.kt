package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.novena.NovenaKind
import com.soo.oratio.core.data.settings.AngelusSlot
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.feature.novena.novena
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val TODAY = LocalDate(2026, 11, 22)

/** 알림 설정 화면의 상태 파생(docs/02 §8-6): 줄, 시각, 안내 카드가 설정·기도·기기 상태를 따른다. */
class ReminderSettingsUiStateTest {

    /** 모두 꺼진 채 시작한다: 삼종기도 세 줄이 꺼져 있고, 묵주기도는 꺼진 채 기본 시각 20:00을 담으며, 안내 카드가 없다. */
    @Test
    fun everythingIsOffByDefaultWithoutCards() {
        // when
        val state = reminderSettingsUiState(AppSettings(), emptyList(), TODAY, DeviceAccess())

        // then
        assertEquals(listOf("아침 6시", "낮 12시", "저녁 6시"), state.angelus.map { it.label })
        assertTrue(state.angelus.none { it.on })
        assertEquals(TimedRowUi(on = false, minutesOfDay = 20 * 60), state.rosary)
        assertEquals(emptyList(), state.novenas)
        assertFalse(state.showBlockedCard)
        assertFalse(state.showExactAlarmCard)
    }

    /** 켠 슬롯과 정한 시각이 그대로 보인다. */
    @Test
    fun showsTheSavedSlotsAndRosaryTime() {
        // given
        val settings = AppSettings(angelusReminders = setOf(AngelusSlot.MORNING, AngelusSlot.EVENING), rosaryReminder = LocalTime(6, 45))

        // when
        val state = reminderSettingsUiState(settings, emptyList(), TODAY, DeviceAccess(allowed = true))

        // then
        assertEquals(listOf(true, false, true), state.angelus.map { it.on })
        assertEquals(TimedRowUi(on = true, minutesOfDay = 6 * 60 + 45), state.rosary)
    }

    /** 진행 중인 기도만 줄로 나오고, 보관한 기도는 빠지며, 켠 기도는 자기 시각을 보인다. */
    @Test
    fun listsOnlyTheActiveNovenasWithTheirTimes() {
        // given
        val withTime = novena(start = "2026-11-18", id = 1).copy(reminderTime = LocalTime(21, 30))
        val withoutTime = novena(start = "2026-11-19", kind = NovenaKind.NINE, id = 2)
        val archived = novena(start = "2026-11-17", id = 3, archived = true).copy(reminderTime = LocalTime(7, 0))

        // when
        val state = reminderSettingsUiState(AppSettings(), listOf(withTime, withoutTime, archived), TODAY, DeviceAccess())

        // then
        assertEquals(listOf(1L, 2L), state.novenas.map { it.id })
        assertEquals(NovenaRowUi(1, "54일기도", on = true, minutesOfDay = 21 * 60 + 30), state.novenas[0])
        assertEquals(NovenaRowUi(2, "9일기도", on = false, minutesOfDay = 20 * 60), state.novenas[1])
    }

    /** 같은 종류의 기도가 둘 이상이면 시작일을 붙여 구별한다. */
    @Test
    fun sameKindNovenasAreToldApartByTheirStartDate() {
        // given
        val first = novena(start = "2026-11-10", id = 1)
        val second = novena(start = "2026-11-18", id = 2)

        // when
        val state = reminderSettingsUiState(AppSettings(), listOf(first, second), TODAY, DeviceAccess())

        // then
        assertEquals(listOf("54일기도 · 11월 10일 시작", "54일기도 · 11월 18일 시작"), state.novenas.map { it.title })
    }

    /** 막힘 안내는 알림을 하나라도 켰고 기기에서 막혀 있을 때만 나온다. 아직 읽지 못했거나 허용이면 없다. */
    @Test
    fun blockedCardAppearsOnlyWhenSomethingIsOnAndTheDeviceBlocksIt() {
        // given
        val on = AppSettings(rosaryReminder = LocalTime(20, 0))

        // when & then
        assertTrue(reminderSettingsUiState(on, emptyList(), TODAY, DeviceAccess(allowed = false)).showBlockedCard)
        assertFalse(reminderSettingsUiState(on, emptyList(), TODAY, DeviceAccess(allowed = true)).showBlockedCard)
        assertFalse(reminderSettingsUiState(on, emptyList(), TODAY, DeviceAccess(allowed = null)).showBlockedCard)
        assertFalse(reminderSettingsUiState(AppSettings(), emptyList(), TODAY, DeviceAccess(allowed = false)).showBlockedCard)
    }

    /** 기도의 알림만 켜도 알림을 켠 것으로 친다. */
    @Test
    fun aNovenaReminderAloneCountsAsSomethingOn() {
        // given
        val prayer = novena(start = "2026-11-18", id = 1).copy(reminderTime = LocalTime(20, 0))

        // when
        val state = reminderSettingsUiState(AppSettings(), listOf(prayer), TODAY, DeviceAccess(allowed = false))

        // then
        assertTrue(state.showBlockedCard)
    }

    /** 정확한 알람 안내는 알림이 허용돼 있고 정확한 알람이 꺼져 있고 알림을 켰을 때만 나온다. */
    @Test
    fun exactAlarmCardAppearsOnlyWhenAllowedButNotOnTime() {
        // given
        val on = AppSettings(angelusReminders = setOf(AngelusSlot.NOON))

        // when & then
        assertTrue(reminderSettingsUiState(on, emptyList(), TODAY, DeviceAccess(allowed = true, canRingOnTime = false)).showExactAlarmCard)
        assertFalse(reminderSettingsUiState(on, emptyList(), TODAY, DeviceAccess(allowed = true, canRingOnTime = true)).showExactAlarmCard)
        assertFalse(reminderSettingsUiState(on, emptyList(), TODAY, DeviceAccess(allowed = false, canRingOnTime = false)).showExactAlarmCard)
        assertFalse(reminderSettingsUiState(AppSettings(), emptyList(), TODAY, DeviceAccess(allowed = true, canRingOnTime = false)).showExactAlarmCard)
    }
}
