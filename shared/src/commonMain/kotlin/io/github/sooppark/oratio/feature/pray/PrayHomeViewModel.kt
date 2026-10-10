package io.github.sooppark.oratio.feature.pray

import io.github.sooppark.oratio.app.mvi.MviViewModel
import io.github.sooppark.oratio.feature.pray.content.PrayerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** 기도 탭 홈의 기도 목록. 번들 목록과 로컬 본문 파일을 한 번 불러와 분류별로 보여 준다. */
internal class PrayHomeViewModel(
    prayers: PrayerRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<PrayHomeUiState, PrayHomeIntent, PrayHomeEffect>(scope) {

    override val state: StateFlow<PrayHomeUiState> =
        flow { emit(prayers.load()) }.map(::buildPrayHomeUiState).toState(PrayHomeUiState())

    override fun onIntent(intent: PrayHomeIntent) {
        when (intent) {
            is PrayHomeIntent.PrayerClicked -> sendEffect(PrayHomeEffect.OpenPrayer(intent.id))
        }
    }
}
