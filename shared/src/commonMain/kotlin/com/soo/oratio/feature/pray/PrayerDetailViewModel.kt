package com.soo.oratio.feature.pray

import androidx.lifecycle.viewModelScope
import com.soo.oratio.app.mvi.MviViewModel
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.data.settings.SettingsRepository
import com.soo.oratio.feature.me.updateSettings
import com.soo.oratio.feature.pray.content.PrayerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * 기도 [prayerId] 하나의 상세. 목록을 한 번 불러와 본문 또는 안내 상태를 만든다.
 * 글자 작게·크게는 앱 전체의 기도문 배율(`prayerScalePercent`)을 바꾸므로 다른 기도문 화면에도 그대로 남는다.
 */
internal class PrayerDetailViewModel(
    prayers: PrayerRepository,
    private val settings: SettingsRepository,
    prayerId: String,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<PrayerDetailUiState, PrayerDetailIntent, PrayerDetailEffect>(scope) {

    override val state: StateFlow<PrayerDetailUiState> =
        combine(flow { emit(prayers.load()) }, settings.settings.map { it.prayerScalePercent }) { catalog, percent ->
            buildPrayerDetailUiState(catalog, prayerId, percent)
        }.toState(PrayerDetailUiState.Loading)

    override fun onIntent(intent: PrayerDetailIntent) {
        when (intent) {
            PrayerDetailIntent.BackClicked -> sendEffect(PrayerDetailEffect.NavigateBack)
            PrayerDetailIntent.TextSmallerClicked -> changeScale(-AppSettings.PRAYER_SCALE_STEP)
            PrayerDetailIntent.TextLargerClicked -> changeScale(AppSettings.PRAYER_SCALE_STEP)
        }
    }

    // 범위 밖 값은 저장소가 정규화한다.
    private fun changeScale(delta: Int) =
        viewModelScope.updateSettings(settings) { it.copy(prayerScalePercent = it.prayerScalePercent + delta) }
}
