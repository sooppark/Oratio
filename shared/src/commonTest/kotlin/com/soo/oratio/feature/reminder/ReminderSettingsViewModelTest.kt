package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.settings.AngelusSlot
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.feature.novena.FakeNovenaRepository
import com.soo.oratio.feature.novena.FakeNovenaRepository.Call
import com.soo.oratio.feature.novena.novena
import com.soo.oratio.feature.rosary.todayProviderAt
import com.soo.oratio.platform.NotificationSettingsTarget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private class Refreshes {
    var count = 0
}

private class ViewModelRig(
    val settings: InMemorySettings,
    val novenas: FakeNovenaRepository,
    val notifier: FakeReminderNotifier,
    val refreshes: Refreshes,
    val viewModel: ReminderSettingsViewModel,
    val effects: List<ReminderSettingsEffect>,
) {
    val state: ReminderSettingsUiState get() = assertNotNull(viewModel.state.value)
}

/** 화면의 수집자처럼 상태와 효과를 모으는 ViewModel. 기도일은 2026-11-22(03:00 경계)다. */
@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.rig(
    settings: AppSettings = AppSettings(),
    notifier: FakeReminderNotifier = FakeReminderNotifier(),
    novenas: FakeNovenaRepository = FakeNovenaRepository(),
): ViewModelRig {
    val store = InMemorySettings(settings)
    val refreshes = Refreshes()
    val viewModel = ReminderSettingsViewModel(
        settings = store,
        novenas = novenas,
        today = todayProviderAt("2026-11-22T10:00"),
        notifier = notifier,
        onScheduleChanged = { refreshes.count++ },
        scope = backgroundScope,
    )
    val effects = mutableListOf<ReminderSettingsEffect>()
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { effects += it } }
    runCurrent()
    return ViewModelRig(store, novenas, notifier, refreshes, viewModel, effects)
}

/** 알림 설정 화면의 ViewModel(docs/02 §8-6): 켜는 순서, 권한 흐름, 시각 저장, 설정 열기. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReminderSettingsViewModelTest {

    /** 시작할 때 모두 꺼져 있고 안내 카드가 없다. 기기의 알림 상태를 한 번 읽는다. */
    @Test
    fun startsWithEverythingOffAndNoCards() = runTest {
        // when
        val rig = rig()

        // then
        assertTrue(rig.state.angelus.none { it.on })
        assertFalse(rig.state.rosary.on)
        assertFalse(rig.state.showBlockedCard)
        assertEquals(emptyList(), rig.effects)
    }

    /** 삼종기도 슬롯을 켜면 저장하고, 기기에서 허용돼 있으면 권한을 묻지 않는다. 끄면 지운다. */
    @Test
    fun togglingAnAngelusSlotSavesItAndAsksNothingWhenAllowed() = runTest {
        // given
        val rig = rig()

        // when
        rig.viewModel.onIntent(ReminderSettingsIntent.AngelusToggled(AngelusSlot.MORNING, on = true))
        runCurrent()

        // then
        assertEquals(setOf(AngelusSlot.MORNING), rig.settings.stored.value.angelusReminders)
        assertEquals(emptyList(), rig.effects)

        // when
        rig.viewModel.onIntent(ReminderSettingsIntent.AngelusToggled(AngelusSlot.MORNING, on = false))
        runCurrent()

        // then
        assertEquals(emptySet(), rig.settings.stored.value.angelusReminders)
    }

    /**
     * 기기에서 막혀 있을 때 켜면 설정을 먼저 저장하고 그다음 권한 창을 요청한다. 창이 떠 있는 동안에는 막힘 안내
     * 카드를 보이지 않는다(아직 묻는 중이라 "꺼져 있어요"라고 알리면 안 된다).
     */
    @Test
    fun turningOnWhileBlockedSavesFirstThenAsksForPermission() = runTest {
        // given
        val rig = rig(notifier = FakeReminderNotifier(allowed = false))

        // when
        rig.viewModel.onIntent(ReminderSettingsIntent.RosaryToggled(on = true))
        runCurrent()

        // then
        assertEquals(LocalTime(20, 0), rig.settings.stored.value.rosaryReminder)
        assertEquals(listOf(ReminderSettingsEffect.RequestPermission), rig.effects)
        assertFalse(rig.state.showBlockedCard)
    }

    /** 거부해도 스위치는 켜진 채이고 안내 카드가 남는다. 알림 계획을 다시 만들게 하지 않는다. */
    @Test
    fun deniedAnswerKeepsTheSwitchOnAndShowsTheCard() = runTest {
        // given
        val rig = rig(notifier = FakeReminderNotifier(allowed = false))
        rig.viewModel.onIntent(ReminderSettingsIntent.RosaryToggled(on = true))
        runCurrent()

        // when
        rig.viewModel.onIntent(ReminderSettingsIntent.PermissionAnswered(allowed = false))
        runCurrent()

        // then
        assertTrue(rig.state.rosary.on)
        assertTrue(rig.state.showBlockedCard)
        assertEquals(0, rig.refreshes.count)
    }

    /** 허용하면 카드가 사라지고 알림 계획을 다시 만들게 한다(설정은 바뀌지 않았으므로 직접 부른다). */
    @Test
    fun grantedAnswerHidesTheCardAndAsksTheScheduleToRefresh() = runTest {
        // given: 알림을 켜 두었는데 기기에서 막혀 있어 카드가 보인다.
        val notifier = FakeReminderNotifier(allowed = false)
        val rig = rig(settings = AppSettings(rosaryReminder = LocalTime(20, 0)), notifier = notifier)
        assertTrue(rig.state.showBlockedCard)

        // when
        notifier.allowed = true
        rig.viewModel.onIntent(ReminderSettingsIntent.PermissionAnswered(allowed = true))
        runCurrent()

        // then
        assertFalse(rig.state.showBlockedCard)
        assertEquals(1, rig.refreshes.count)
    }

    /** 기기 설정에서 돌아오면 알림 허용 상태를 다시 읽어 카드가 사라진다. */
    @Test
    fun resumingRereadsTheDeviceState() = runTest {
        // given
        val notifier = FakeReminderNotifier(allowed = false)
        val rig = rig(settings = AppSettings(rosaryReminder = LocalTime(20, 0)), notifier = notifier)
        assertTrue(rig.state.showBlockedCard)

        // when
        notifier.allowed = true
        rig.viewModel.onIntent(ReminderSettingsIntent.ScreenResumed)
        runCurrent()

        // then
        assertFalse(rig.state.showBlockedCard)
    }

    /** 정확한 알람이 꺼져 있고 알림을 켰다면 안내 카드가 나오고, 허용하고 돌아오면 사라진다. */
    @Test
    fun exactAlarmCardFollowsTheDeviceState() = runTest {
        // given
        val notifier = FakeReminderNotifier(canRingOnTime = false)
        val rig = rig(settings = AppSettings(angelusReminders = setOf(AngelusSlot.NOON)), notifier = notifier)
        assertTrue(rig.state.showExactAlarmCard)

        // when
        notifier.canRingOnTime = true
        rig.viewModel.onIntent(ReminderSettingsIntent.ScreenResumed)
        runCurrent()

        // then
        assertFalse(rig.state.showExactAlarmCard)
    }

    /** 묵주기도 시각은 켜져 있을 때만 바뀐다. 끄면 저장된 시각을 지우고 다시 켜면 기본 시각으로 시작한다. */
    @Test
    fun rosaryTimeChangesOnlyWhileOn() = runTest {
        // given
        val rig = rig()

        // when: 꺼진 채로 시각을 바꾸려 해도
        rig.viewModel.onIntent(ReminderSettingsIntent.RosaryTimeChanged(21 * 60 + 15))
        runCurrent()

        // then
        assertEquals(null, rig.settings.stored.value.rosaryReminder)

        // when
        rig.viewModel.onIntent(ReminderSettingsIntent.RosaryToggled(on = true))
        rig.viewModel.onIntent(ReminderSettingsIntent.RosaryTimeChanged(21 * 60 + 15))
        runCurrent()

        // then
        assertEquals(LocalTime(21, 15), rig.settings.stored.value.rosaryReminder)

        // when
        rig.viewModel.onIntent(ReminderSettingsIntent.RosaryToggled(on = false))
        rig.viewModel.onIntent(ReminderSettingsIntent.RosaryToggled(on = true))
        runCurrent()

        // then
        assertEquals(LocalTime(20, 0), rig.settings.stored.value.rosaryReminder)
    }

    /** 기도의 스위치와 시각은 기도에 저장하고, 그 기도의 줄만 바뀐다. */
    @Test
    fun novenaSwitchAndTimeAreWrittenToThatNovena() = runTest {
        // given
        val novenas = FakeNovenaRepository()
        val prayer = novenas.add(novena(start = "2026-11-18"))
        val rig = rig(novenas = novenas)

        // when
        rig.viewModel.onIntent(ReminderSettingsIntent.NovenaToggled(prayer.id, on = true))
        runCurrent()
        rig.viewModel.onIntent(ReminderSettingsIntent.NovenaTimeChanged(prayer.id, 21 * 60 + 30))
        runCurrent()

        // then
        assertEquals(NovenaRowUi(prayer.id, "54일기도", on = true, minutesOfDay = 21 * 60 + 30), rig.state.novenas.single())

        // when
        rig.viewModel.onIntent(ReminderSettingsIntent.NovenaToggled(prayer.id, on = false))
        runCurrent()

        // then
        assertEquals<List<Call>>(
            listOf(
                Call.SetReminder(prayer.id, LocalTime(20, 0)),
                Call.SetReminder(prayer.id, LocalTime(21, 30)),
                Call.SetReminder(prayer.id, null),
            ),
            novenas.calls,
        )
        assertFalse(rig.state.novenas.single().on)
    }

    /** 진행 중인 기도만 줄로 나온다. 보관한 기도는 나오지 않는다. */
    @Test
    fun onlyActiveNovenasAreListed() = runTest {
        // given
        val novenas = FakeNovenaRepository()
        val active = novenas.add(novena(start = "2026-11-18"))
        novenas.add(novena(start = "2026-11-10", archived = true))

        // when
        val rig = rig(novenas = novenas)

        // then
        assertEquals(listOf(active.id), rig.state.novenas.map { it.id })
    }

    /** 시스템 설정 열기는 실행기를 거치고 저장된 설정을 바꾸지 않는다. */
    @Test
    fun openingSystemSettingsGoesThroughTheNotifier() = runTest {
        // given
        val rig = rig()

        // when
        rig.viewModel.onIntent(ReminderSettingsIntent.OpenNotificationSettings)
        rig.viewModel.onIntent(ReminderSettingsIntent.OpenExactAlarmSettings)
        runCurrent()

        // then
        assertEquals(listOf(NotificationSettingsTarget.NOTIFICATIONS, NotificationSettingsTarget.EXACT_ALARM), rig.notifier.opened)
        assertEquals(AppSettings(), rig.settings.stored.value)
    }
}
