package io.github.sooppark.oratio.feature.me

import io.github.sooppark.oratio.app.ClockPreset
import io.github.sooppark.oratio.app.DebugControls
import io.github.sooppark.oratio.app.OffsetClock
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
import io.github.sooppark.oratio.core.data.settings.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MeViewModelTest {
    /** 실제 저장소처럼 정규화된 값만 저장하는 메모리 설정이다. */
    private class FakeSettings(initial: AppSettings = AppSettings()) : SettingsRepository {
        val stored = MutableStateFlow(initial)
        override val settings: Flow<AppSettings> = stored
        override suspend fun update(transform: (AppSettings) -> AppSettings) = stored.update { transform(it).normalized() }
    }

    private val seoul = TimeZone.of("Asia/Seoul")
    private val fixedClock = object : Clock {
        override fun now(): Instant = LocalDateTime.parse("2026-10-03T14:20:00").toInstant(seoul)
    }

    private fun TestScope.viewModel(settings: SettingsRepository, debug: DebugControls? = null): MeViewModel {
        val viewModel = MeViewModel(settings, debug, ticks = flowOf(Unit), scope = backgroundScope)
        // 화면의 수집자다. state는 수집되는 동안만 공유된다.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun showsTheStoredSettings() = runTest {
        // given
        val settings = FakeSettings(AppSettings(themeMode = ThemeMode.LIGHT, pinnedAccent = PinnedAccent.GOLD))

        // when
        val viewModel = viewModel(settings)

        // then
        assertEquals(meUiState(settings.stored.value), viewModel.state.value)
    }

    @Test
    fun checklistTogglesAreStoredAndShown() = runTest {
        // given
        val settings = FakeSettings()
        val viewModel = viewModel(settings)

        // when
        viewModel.onIntent(MeIntent.ChecklistItemChanged(ChecklistItem.EXAMEN, enabled = true))
        viewModel.onIntent(MeIntent.ChecklistItemChanged(ChecklistItem.ANGELUS, enabled = false))
        runCurrent()

        // then
        assertEquals(setOf(ChecklistItem.ROSARY, ChecklistItem.EXAMEN), settings.stored.value.enabledChecklist)
        val shown = assertNotNull(viewModel.state.value).checklist.filter { it.enabled }.map { it.item }
        assertEquals(listOf(ChecklistItem.ROSARY, ChecklistItem.EXAMEN), shown)
    }

    @Test
    fun themeModeAndAccentChangesKeepTheOtherSettings() = runTest {
        // given
        val settings = FakeSettings(AppSettings(prayerScalePercent = 150, enabledChecklist = setOf(ChecklistItem.MORNING)))
        val viewModel = viewModel(settings)

        // when
        viewModel.onIntent(MeIntent.ThemeModeSelected(ThemeMode.DARK))
        viewModel.onIntent(MeIntent.PinnedAccentSelected(PinnedAccent.VIOLET))
        runCurrent()

        // then
        assertEquals(
            AppSettings(
                themeMode = ThemeMode.DARK,
                pinnedAccent = PinnedAccent.VIOLET,
                prayerScalePercent = 150,
                enabledChecklist = setOf(ChecklistItem.MORNING),
            ),
            settings.stored.value,
        )
        assertEquals(PinnedAccent.VIOLET, viewModel.state.value?.pinnedAccent)

        // when
        viewModel.onIntent(MeIntent.PinnedAccentSelected(null)) // 자동
        runCurrent()

        // then
        assertNull(settings.stored.value.pinnedAccent)
        assertNull(assertNotNull(viewModel.state.value).pinnedAccent)
    }

    @Test
    fun releaseBuildsHaveNoDeveloperSection() = runTest {
        // when
        val viewModel = viewModel(FakeSettings(), debug = null)

        // then
        assertNull(assertNotNull(viewModel.state.value).developer)
    }

    @Test
    fun clockPresetsShiftTheAppClockUntilReset() = runTest {
        // given
        var timeChanges = 0
        val debug = DebugControls(OffsetClock(fixedClock), { seoul }) { timeChanges++ }
        val viewModel = viewModel(FakeSettings(), debug)
        val developer = { assertNotNull(assertNotNull(viewModel.state.value).developer) }
        assertEquals(ClockPreset.ALL, developer().clockPresets)
        assertEquals(DebugClockStatus("앱 시각 2026-10-03 14:20:00 · 기도일 2026-10-03", shifted = false), developer().clock)

        // when
        viewModel.onIntent(MeIntent.ClockPresetSelected(ClockPreset.EASTER_2026_BEFORE_BOUNDARY))
        runCurrent()

        // then
        assertEquals(DebugClockStatus("앱 시각 2026-04-05 02:59:30 · 기도일 2026-04-04", shifted = true), developer().clock)

        // when
        viewModel.onIntent(MeIntent.ClockReset)
        runCurrent()

        // then
        assertEquals(false, developer().clock.shifted)
        assertEquals(2, timeChanges)
    }

    @Test
    fun openingALinkedScreenIsAnEffectAndChangesNoSetting() = runTest {
        // given
        val settings = FakeSettings()
        val viewModel = viewModel(settings)
        val effects = mutableListOf<MeEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { effects += it } }

        // when
        viewModel.onIntent(MeIntent.OpenLicenses)
        viewModel.onIntent(MeIntent.OpenDesignCatalog)
        runCurrent()

        // then
        assertEquals(listOf(MeEffect.OpenLicenses, MeEffect.OpenDesignCatalog), effects)
        assertEquals(AppSettings(), settings.stored.value)
    }
}
