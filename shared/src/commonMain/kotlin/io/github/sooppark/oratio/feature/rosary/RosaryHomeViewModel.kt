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
 * 기도 홈의 묵주기도 카드([RosaryHomeUiState]). 시계와 저장소를 따른다.
 *
 * @param scope `viewModelScope`가 된다. 테스트는 자기 것을 넘긴다.
 */
internal class RosaryHomeViewModel(
    today: TodayProvider,
    private val rosary: RosaryRepository,
    records: PrayerRecordRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<RosaryHomeUiState?, RosaryHomeIntent, RosaryHomeEffect>(scope) {

    /** 저장소와 시계를 읽기 전에는 null. */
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
            // 마지막으로 보여 준 카드가 결정한다. 가려져 수집하지 않는 동안에도 그렇다.
            RosaryHomeIntent.ActionClicked -> if (state.value?.resumes == true) resume() else sendEffect(RosaryHomeEffect.OpenStart)
        }
    }

    /**
     * 카드의 "이어서 바치기". 시작 화면과 같이, 다른 기도일의 묵주기도는 이 기도일로 옮긴다([redatedDay]).
     * 기도 화면([RosaryHomeEffect.OpenPraying])은 쓰기가 끝난 뒤에 열리므로 방금 쓴 것을 읽는다.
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
