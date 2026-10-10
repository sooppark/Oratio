package io.github.sooppark.oratio.feature.pray

import io.github.sooppark.oratio.app.mvi.MviViewModel
import io.github.sooppark.oratio.feature.pray.content.PrayerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** 기도 [prayerId] 하나의 상세. 목록을 한 번 불러와 본문 또는 안내 상태를 만든다. */
internal class PrayerDetailViewModel(
    prayers: PrayerRepository,
    prayerId: String,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<PrayerDetailUiState, PrayerDetailIntent, PrayerDetailEffect>(scope) {

    override val state: StateFlow<PrayerDetailUiState> =
        flow { emit(prayers.load()) }.map { buildPrayerDetailUiState(it, prayerId) }.toState(PrayerDetailUiState.Loading)

    override fun onIntent(intent: PrayerDetailIntent) {
        when (intent) {
            PrayerDetailIntent.BackClicked -> sendEffect(PrayerDetailEffect.NavigateBack)
        }
    }
}
