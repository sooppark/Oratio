package io.github.sooppark.oratio.feature.rosary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.rosary.RosaryRepository
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.time.TodayProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The 묵주기도 card on the 기도 home ([RosaryHomeUiState]); follows the clock and storage.
 *
 * @param scope becomes `viewModelScope`; tests pass their own.
 */
internal class RosaryHomeViewModel(
    today: TodayProvider,
    private val rosary: RosaryRepository,
    records: PrayerRecordRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : ViewModel(scope) {

    /** null until storage and the clock are read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<RosaryHomeUiState?> = today.today
        .flatMapLatest { snapshot ->
            combine(rosary.progress, records.completedOn(snapshot.prayerDay)) { progress, done ->
                rosaryHomeState(snapshot, progress, ChecklistItem.ROSARY in done)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)

    /** "이어서 바치기" on the card: like the start screen's, a rosary from another prayer day moves to this one ([redatedDay]). */
    fun resume(onReady: () -> Unit) {
        val current = state.value ?: return
        val progress = current.progress ?: return
        viewModelScope.launch {
            redatedDay(progress, current.snapshot)?.let { rosary.redate(it) }
            onReady()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
