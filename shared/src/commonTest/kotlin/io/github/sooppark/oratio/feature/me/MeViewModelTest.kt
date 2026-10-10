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
    /** In-memory settings that, like the real repository, store only normalized values. */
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
        // The screen's collectors: state is shared only while collected.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun showsTheStoredSettings() = runTest {
        val settings = FakeSettings(AppSettings(themeMode = ThemeMode.LIGHT, pinnedAccent = PinnedAccent.GOLD))
        val viewModel = viewModel(settings)
        assertEquals(meUiState(settings.stored.value), viewModel.state.value)
    }

    @Test
    fun checklistTogglesAreStoredAndShown() = runTest {
        val settings = FakeSettings()
        val viewModel = viewModel(settings)

        viewModel.onIntent(MeIntent.ChecklistItemChanged(ChecklistItem.EXAMEN, enabled = true))
        viewModel.onIntent(MeIntent.ChecklistItemChanged(ChecklistItem.ANGELUS, enabled = false))
        runCurrent()

        assertEquals(setOf(ChecklistItem.ROSARY, ChecklistItem.EXAMEN), settings.stored.value.enabledChecklist)
        val shown = assertNotNull(viewModel.state.value).checklist.filter { it.enabled }.map { it.item }
        assertEquals(listOf(ChecklistItem.ROSARY, ChecklistItem.EXAMEN), shown)
    }

    @Test
    fun themeModeAndAccentChangesKeepTheOtherSettings() = runTest {
        val settings = FakeSettings(AppSettings(prayerScalePercent = 150, enabledChecklist = setOf(ChecklistItem.MORNING)))
        val viewModel = viewModel(settings)

        viewModel.onIntent(MeIntent.ThemeModeSelected(ThemeMode.DARK))
        viewModel.onIntent(MeIntent.PinnedAccentSelected(PinnedAccent.VIOLET))
        runCurrent()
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

        viewModel.onIntent(MeIntent.PinnedAccentSelected(null)) // 자동
        runCurrent()
        assertNull(settings.stored.value.pinnedAccent)
        assertNull(assertNotNull(viewModel.state.value).pinnedAccent)
    }

    @Test
    fun releaseBuildsHaveNoDeveloperSection() = runTest {
        val viewModel = viewModel(FakeSettings(), debug = null)
        assertNull(assertNotNull(viewModel.state.value).developer)
    }

    @Test
    fun clockPresetsShiftTheAppClockUntilReset() = runTest {
        var timeChanges = 0
        val debug = DebugControls(OffsetClock(fixedClock), { seoul }) { timeChanges++ }
        val viewModel = viewModel(FakeSettings(), debug)
        val developer = { assertNotNull(assertNotNull(viewModel.state.value).developer) }
        assertEquals(ClockPreset.ALL, developer().clockPresets)
        assertEquals(DebugClockStatus("앱 시각 2026-10-03 14:20:00 · 기도일 2026-10-03", shifted = false), developer().clock)

        viewModel.onIntent(MeIntent.ClockPresetSelected(ClockPreset.EASTER_2026_BEFORE_BOUNDARY))
        runCurrent()
        assertEquals(DebugClockStatus("앱 시각 2026-04-05 02:59:30 · 기도일 2026-04-04", shifted = true), developer().clock)

        viewModel.onIntent(MeIntent.ClockReset)
        runCurrent()
        assertEquals(false, developer().clock.shifted)
        assertEquals(2, timeChanges)
    }

    @Test
    fun openingALinkedScreenIsAnEffectAndChangesNoSetting() = runTest {
        val settings = FakeSettings()
        val viewModel = viewModel(settings)
        val effects = mutableListOf<MeEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { effects += it } }

        viewModel.onIntent(MeIntent.OpenLicenses)
        viewModel.onIntent(MeIntent.OpenDesignCatalog)
        runCurrent()

        assertEquals(listOf(MeEffect.OpenLicenses, MeEffect.OpenDesignCatalog), effects)
        assertEquals(AppSettings(), settings.stored.value)
    }
}
