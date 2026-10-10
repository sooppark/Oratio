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
 * Runs [onEffect] for every effect of a ViewModel, while the screen is at least STARTED: in the
 * background nothing is handled, and what was sent meanwhile is handled in order once the screen
 * is back (the buffer is in [MviViewModel]). Call it in the Route, next to `collectAsStateWithLifecycle`:
 *
 * ```
 * CollectEffects(viewModel.effects) { effect ->
 *     when (effect) { TodayEffect.OpenMe -> onOpenMe() }
 * }
 * ```
 *
 * [onEffect] may capture the latest lambdas and the navigator: the newest one is always called.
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
 * For a Route whose effects only make sense while the user stays: when the screen leaves the
 * composition (another tab is selected, a configuration change) the effects not yet handled are
 * dropped, so a late "open the praying screen" does not fire when the user comes back later.
 */
@Composable
internal fun DiscardPendingEffectsOnLeave(viewModel: MviViewModel<*, *, *>) {
    DisposableEffect(viewModel) { onDispose { viewModel.discardPendingEffects() } }
}
