package io.github.sooppark.oratio.feature.me

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.app.ClockPreset
import io.github.sooppark.oratio.app.DebugControls
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
import io.github.sooppark.oratio.core.data.settings.ThemeMode
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * State and actions of the 나 screen (settings v0).
 *
 * Every change goes through [SettingsRepository.update] (atomic, values normalized there); the
 * screen shows what the repository emits, so a change appears once it is stored. The theme and
 * the 오늘 checklist follow the same flow, so they change without a restart.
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
) : ViewModel(scope) {

    /** null until the settings are read (immediately in practice: App() read them first). */
    val state: StateFlow<MeUiState?> = settings.settings
        .map(::meUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)

    val showsDeveloperSection: Boolean = debug != null

    val clockPresets: List<ClockPreset> = debug?.clockPresets.orEmpty()

    /** The app's clock and prayer day, every second; null in release builds. */
    val debugClock: StateFlow<DebugClockStatus?> = if (debug == null) {
        MutableStateFlow(null)
    } else {
        combine(ticks, debug.clockOffset, settings.settings.map { it.prayerDayBoundary }.distinctUntilChanged()) { _, offset, boundary ->
            debugClockStatus(debug.now(), boundary, offset)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)
    }

    fun setChecklistItem(item: ChecklistItem, enabled: Boolean) = update { it.withChecklistItem(item, enabled) }

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }

    /** Pins [accent]; null returns to 자동 (the day's liturgical colour). */
    fun setPinnedAccent(accent: PinnedAccent?) = update { it.copy(pinnedAccent = accent) }

    fun applyClockPreset(preset: ClockPreset) {
        debug?.apply(preset)
    }

    fun resetClock() {
        debug?.resetClock()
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
        // Survives a quick trip to another tab or a configuration change without restarting the flows.
        const val STOP_TIMEOUT_MILLIS = 5_000L

        fun everySecond(): Flow<Unit> = flow {
            while (true) {
                emit(Unit)
                delay(1.seconds)
            }
        }
    }
}
