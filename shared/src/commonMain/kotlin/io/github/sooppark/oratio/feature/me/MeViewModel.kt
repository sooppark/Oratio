package io.github.sooppark.oratio.feature.me

import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.app.mvi.MviViewModel
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

/**
 * 나 화면의 상태, 인텐트, 효과. 오늘 체크리스트를 고르고, 설정 화면([SettingsViewModel])으로 간다.
 *
 * 변경은 [SettingsRepository.update]를 거치고, 화면은 저장소가 내보내는 것을 보여 준다.
 * 명시적 initializer(`viewModel { MeViewModel(graph.settings) }`)로 만든다(iOS에는 리플렉션 팩토리가 없다).
 *
 * @param scope `viewModelScope`가 된다. 테스트는 자기 것을 넘긴다.
 */
internal class MeViewModel(
    private val settings: SettingsRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<MeUiState?, MeIntent, MeEffect>(scope) {

    /** 설정을 읽기 전에는 null(실제로는 곧바로 읽힌다. App()이 먼저 읽는다). */
    override val state: StateFlow<MeUiState?> = settings.settings.map { meUiState(it) }.toState(initialValue = null)

    override fun onIntent(intent: MeIntent) {
        when (intent) {
            is MeIntent.ChecklistItemChanged ->
                viewModelScope.updateSettings(settings) { it.withChecklistItem(intent.item, intent.enabled) }
            MeIntent.OpenSettings -> sendEffect(MeEffect.OpenSettings)
        }
    }
}
