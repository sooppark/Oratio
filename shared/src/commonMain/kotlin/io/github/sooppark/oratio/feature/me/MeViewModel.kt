package io.github.sooppark.oratio.feature.me

import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.app.DebugControls
import io.github.sooppark.oratio.app.mvi.MviViewModel
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

/**
 * State, intents and effects of the 나 screen (settings v0).
 *
 * Every change goes through [SettingsRepository.update] (atomic, values normalized there); the
 * screen shows what the repository emits, so a change appears once it is stored. The theme and
 * the 오늘 checklist follow the same flow, so they change without a restart.
 *
 * [state] is derived, not reduced. In a debug build it also carries the 개발자 section
 * ([MeUiState.developer]): the clock presets and the app's clock, which ticks every second.
 *
 * Create it through an explicit initializer (`viewModel { MeViewModel(graph.settings, graph.debug) }`):
 * iOS has no reflection-based default factory.
 *
 * @param debug developer controls (debug builds only); null hides the 개발자 section.
 * @param ticks drives the developer clock line (every second by default).
 * @param scope becomes `viewModelScope` (cancelled when the ViewModel is cleared); tests pass their own.
 */
internal class MeViewModel(
    private val settings: SettingsRepository,
    private val debug: DebugControls?,
    ticks: Flow<Unit> = everySecond(),
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<MeUiState?, MeIntent, MeEffect>(scope) {

    /** null until the settings are read (immediately in practice: App() read them first). */
    override val state: StateFlow<MeUiState?> = if (debug == null) {
        settings.settings.map { meUiState(it) }
    } else {
        // The app's clock and prayer day: the ticks, the clock offset and the prayer-day boundary.
        combine(settings.settings, ticks, debug.clockOffset) { current, _, offset ->
            meUiState(current, DeveloperUiState(debug.clockPresets, debugClockStatus(debug.now(), current.prayerDayBoundary, offset)))
        }
    }.toState(initialValue = null)

    override fun onIntent(intent: MeIntent) {
        when (intent) {
            is MeIntent.ChecklistItemChanged -> update { it.withChecklistItem(intent.item, intent.enabled) }
            is MeIntent.ThemeModeSelected -> update { it.copy(themeMode = intent.mode) }
            is MeIntent.PinnedAccentSelected -> update { it.copy(pinnedAccent = intent.accent) }
            MeIntent.OpenLicenses -> sendEffect(MeEffect.OpenLicenses)
            MeIntent.OpenDesignCatalog -> sendEffect(MeEffect.OpenDesignCatalog)
            is MeIntent.ClockPresetSelected -> debug?.apply(intent.preset)
            MeIntent.ClockReset -> debug?.resetClock()
        }
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            // A failed write (e.g. disk full) must not crash the app. The screen observes the stored
            // settings, so it simply keeps showing the value that is actually saved.
            try {
                settings.update(transform)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Nothing to roll back: the stored value is unchanged and already on screen.
            }
        }
    }

    private companion object {
        fun everySecond(): Flow<Unit> = flow {
            while (true) {
                emit(Unit)
                delay(1.seconds)
            }
        }
    }
}
