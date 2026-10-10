package io.github.sooppark.oratio.feature.me

import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.app.DebugControls
import io.github.sooppark.oratio.app.mvi.MviViewModel
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

/**
 * 나 화면(설정 v0)의 상태, 인텐트, 효과.
 *
 * 모든 변경은 [SettingsRepository.update]를 거친다(원자적이며 값은 거기서 정규화된다). 화면은 저장소가 내보내는
 * 것을 보여 주므로 변경은 저장된 뒤에 나타난다. 테마와 오늘 체크리스트도 같은 플로우를 따르므로 재시작 없이 바뀐다.
 *
 * [state]는 리듀스하지 않고 파생한다. 디버그 빌드에서는 개발자 섹션([MeUiState.developer])도 담는다.
 * 시계 프리셋과 매초 흐르는 앱의 시계이다.
 *
 * 명시적 initializer(`viewModel { MeViewModel(graph.settings, graph.debug) }`)로 만든다.
 * iOS에는 리플렉션 기반 기본 팩토리가 없다.
 *
 * @param debug 개발자 컨트롤(디버그 빌드 전용). null이면 개발자 섹션을 숨긴다.
 * @param ticks 개발자 시계 줄을 움직인다(기본은 매초).
 * @param scope `viewModelScope`가 된다(ViewModel이 정리될 때 취소된다). 테스트는 자기 것을 넘긴다.
 */
internal class MeViewModel(
    private val settings: SettingsRepository,
    private val debug: DebugControls?,
    ticks: Flow<Unit> = everySecond(),
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<MeUiState?, MeIntent, MeEffect>(scope) {

    /** 설정을 읽기 전에는 null(실제로는 곧바로 읽힌다. App()이 먼저 읽는다). */
    override val state: StateFlow<MeUiState?> = if (debug == null) {
        settings.settings.map { meUiState(it) }
    } else {
        // 앱의 시계와 기도일: 틱, 시계 오프셋, 기도일 경계.
        combine(settings.settings, ticks, debug.clockOffset) { current, _, offset ->
            meUiState(current, DeveloperUiState(debug.clockPresets, debugClockStatus(debug.now(), current.prayerDayBoundary, offset)))
        }
    }.toState(initialValue = null)

    override fun onIntent(intent: MeIntent) {
        when (intent) {
            is MeIntent.ChecklistItemChanged -> update { it.withChecklistItem(intent.item, intent.enabled) }
            is MeIntent.ThemeModeSelected -> update { it.copy(themeMode = intent.mode) }
            is MeIntent.PinnedAccentSelected -> update { it.copy(pinnedAccent = intent.accent) }
            MeIntent.OpenLicenses -> sendEffect(MeEffect.OpenLicenses)
            MeIntent.OpenDesignCatalog -> sendEffect(MeEffect.OpenDesignCatalog)
            is MeIntent.ClockPresetSelected -> debug?.apply(intent.preset)
            MeIntent.ClockReset -> debug?.resetClock()
        }
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            // 쓰기 실패(예: 디스크 가득)가 앱을 죽이면 안 된다. 화면은 저장된 설정을 관찰하므로
            // 실제로 저장된 값을 계속 보여 줄 뿐이다.
            try {
                settings.update(transform)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 되돌릴 것이 없다. 저장된 값은 그대로이고 이미 화면에 있다.
            }
        }
    }

    private companion object {
        fun everySecond(): Flow<Unit> = flow {
            while (true) {
                emit(Unit)
                delay(1.seconds)
            }
        }
    }
}
