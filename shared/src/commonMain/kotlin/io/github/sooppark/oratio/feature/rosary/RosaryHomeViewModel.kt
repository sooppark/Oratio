package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.app.mvi.MviViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.rosary.RosaryRepository
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.time.TodayProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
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
) : MviViewModel<RosaryHomeUiState?, RosaryHomeIntent, RosaryHomeEffect>(scope) {

    /** null until storage and the clock are read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    override val state: StateFlow<RosaryHomeUiState?> = today.today
        .flatMapLatest { snapshot ->
            combine(rosary.progress, records.completedOn(snapshot.prayerDay)) { progress, done ->
                rosaryHomeState(snapshot, progress, ChecklistItem.ROSARY in done)
            }
        }
        .toState(initialValue = null)

    override fun onIntent(intent: RosaryHomeIntent) {
        when (intent) {
            // The card as last shown decides, also while it is covered and not collecting.
            RosaryHomeIntent.ActionClicked -> if (state.value?.resumes == true) resume() else sendEffect(RosaryHomeEffect.OpenStart)
        }
    }

    /**
     * "이어서 바치기" on the card: like the start screen's, a rosary from another prayer day moves to
     * this one ([redatedDay]). The praying screen opens ([RosaryHomeEffect.OpenPraying]) only after
     * the write, so it reads what was just written.
     */
    private fun resume() {
        val current = state.value ?: return
        val progress = current.progress ?: return
        viewModelScope.launch {
            redatedDay(progress, current.snapshot)?.let { rosary.redate(it) }
            sendEffect(RosaryHomeEffect.OpenPraying)
        }
    }
}
