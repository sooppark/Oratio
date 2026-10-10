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
  * 54일·9일기도 목록: 현재 기도일의 모든 9일기도(오늘처럼 재시작 없이 경계에서 바뀐다)와
  * 진행 중인 각 기도의 기록이 없는 날 안내.
 *
  * @param scope `viewModelScope`가 된다. 테스트는 자기 것을 넘긴다.
 */
internal class NovenaListViewModel(
    today: TodayProvider,
    private val novenas: NovenaRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<NovenaListUiState?, NovenaListIntent, NovenaListEffect>(scope) {

    /** 기도일과 9일기도를 읽기 전에는 null이다. */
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

    /** [prayerDay]에 표시된 안내의 보충하기. */
    private fun keepMissed(id: Long, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.keepMissed(id, prayerDay) }
    }

    /** [prayerDay]에 표시된 안내의 이어 가기. */
    private fun continueMissed(id: Long, prayerDay: LocalDate) {
        viewModelScope.launch { novenas.continueMissed(id, prayerDay) }
    }
}
