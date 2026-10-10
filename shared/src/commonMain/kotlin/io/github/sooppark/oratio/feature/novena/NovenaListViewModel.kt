package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.app.mvi.MviViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.novena.NovenaRepository
import io.github.sooppark.oratio.core.data.time.TodayProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * The 54일·9일기도 list: every novena on the current prayer day (it turns at the boundary without
 * a restart, like 오늘), and the 기록이 없는 날 prompt of each active one.
 *
 * @param scope becomes `viewModelScope`; tests pass their own.
 */
internal class NovenaListViewModel(
    today: TodayProvider,
    private val novenas: NovenaRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<NovenaListUiState?, NovenaListIntent, NovenaListEffect>(scope) {

    /** null until the prayer day and the novenas are read. */
    override val state: StateFlow<NovenaListUiState?> = combine(today.today, novenas.novenas) { snapshot, all ->
        novenaListUiState(all, snapshot.prayerDay)
    }.toState(initialValue = null)

    override fun onIntent(intent: NovenaListIntent) {
        when (intent) {
            is NovenaListIntent.KeepMissedClicked -> keepMissed(intent.novenaId, intent.prayerDay)
            is NovenaListIntent.ContinueMissedClicked -> continueMissed(intent.novenaId, intent.prayerDay)
            is NovenaListIntent.NovenaClicked -> sendEffect(NovenaListEffect.OpenDetail(intent.novenaId))
            is NovenaListIntent.StartClicked -> sendEffect(NovenaListEffect.OpenForm(intent.mode))
            NovenaListIntent.BackClicked -> sendEffect(NovenaListEffect.NavigateBack)
        }
    }

    /** 보충하기 for the prompt shown for [prayerDay]. */
    private fun keepMissed(id: Long, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.keepMissed(id, prayerDay) }
    }

    /** 이어 가기 for the prompt shown for [prayerDay]. */
    private fun continueMissed(id: Long, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.continueMissed(id, prayerDay) }
    }
}
