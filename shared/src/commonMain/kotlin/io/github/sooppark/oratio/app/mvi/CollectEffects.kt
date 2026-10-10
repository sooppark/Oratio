package io.github.sooppark.oratio.app.mvi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.Flow

/**
 * 화면이 적어도 STARTED인 동안 ViewModel의 모든 효과에 [onEffect]를 실행한다. 백그라운드에서는
 * 아무것도 처리하지 않고, 그사이 보낸 것은 화면이 돌아오면 순서대로 처리한다(버퍼는 [MviViewModel]에 있다).
 * Route에서 `collectAsStateWithLifecycle` 옆에 호출한다:
 *
 * ```
 * CollectEffects(viewModel.effects) { effect ->
 *     when (effect) { TodayEffect.OpenMe -> onOpenMe() }
 * }
 * ```
 *
 * [onEffect]는 최신 람다와 내비게이터를 캡처해도 된다. 항상 가장 새 것이 호출된다.
 */
@Composable
internal fun <E> CollectEffects(effects: Flow<E>, onEffect: (E) -> Unit) {
    val handler by rememberUpdatedState(onEffect)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(effects, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            effects.collect { handler(it) }
        }
    }
}

/**
 * 사용자가 머무는 동안에만 의미 있는 효과를 가진 Route용이다. 화면이 컴포지션을 떠나면(다른 탭을 선택하거나
 * 구성이 바뀔 때) 아직 처리하지 않은 효과를 버린다. 그래서 늦게 온 "기도 화면 열기"가 사용자가 나중에
 * 돌아왔을 때 실행되지 않는다.
 */
@Composable
internal fun DiscardPendingEffectsOnLeave(viewModel: MviViewModel<*, *, *>) {
    DisposableEffect(viewModel) { onDispose { viewModel.discardPendingEffects() } }
}
