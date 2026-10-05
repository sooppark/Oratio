package io.github.sooppark.oratio.feature.rosary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryRepository
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.time.TodayProvider
import io.github.sooppark.oratio.platform.Haptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The rosary start screen ([RosaryStartUiState]). Follows the clock without a restart: the
 * prayer day's set and the "어제의 신비" wording turn at 03:00.
 *
 * Start and resume write first and then call `onReady`, so the praying screen opened there reads
 * what was just written.
 *
 * @param requested the set asked for by `RosaryKey(mystery)` (F3), or null for the prayer day's set.
 * @param scope becomes `viewModelScope`; tests pass their own.
 */
internal class RosaryStartViewModel(
    today: TodayProvider,
    private val rosary: RosaryRepository,
    records: PrayerRecordRepository,
    private val haptics: Haptics,
    private val requested: RosaryMystery?,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : ViewModel(scope) {

    private val choices = MutableStateFlow(RosaryStartChoices(availability = haptics.availability()))

    /** null until storage and the clock are read (a few milliseconds). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<RosaryStartUiState?> = today.today
        .flatMapLatest { snapshot ->
            combine(rosary.progress, rosary.preferences, records.completedOn(snapshot.prayerDay), choices) { progress, preferences, done, local ->
                buildRosaryStartUiState(snapshot, progress, preferences, ChecklistItem.ROSARY in done, local, requested)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)

    fun choose(mystery: RosaryMystery) {
        choices.update { it.copy(userChoice = mystery, confirming = false) }
    }

    /**
     * Starts the chosen set at the cross on the prayer day on screen. While another rosary is in
     * progress the first call only asks for confirmation; the second (네, 새로 시작해요) replaces it.
     */
    fun start(onReady: () -> Unit) {
        val current = state.value ?: return
        if (current.progress != null && !choices.value.confirming) {
            choices.update { it.copy(confirming = true) }
            return
        }
        viewModelScope.launch {
            rosary.save(newProgress(current.chosen, current.snapshot))
            choices.update { it.copy(confirming = false) }
            onReady()
        }
    }

    fun cancelNewStart() {
        choices.update { it.copy(confirming = false) }
    }

    /** Continues the rosary in progress; one from another prayer day now counts for the day on screen ([redatedDay]). */
    fun resume(onReady: () -> Unit) {
        val current = state.value ?: return
        val progress = current.progress ?: return
        viewModelScope.launch {
            redatedDay(progress, current.snapshot)?.let { rosary.redate(it) }
            onReady()
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { rosary.setHapticsEnabled(enabled) }
    }

    /** Battery saver may have changed while the app was away. */
    fun onResume() {
        choices.update { it.copy(availability = haptics.availability()) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
