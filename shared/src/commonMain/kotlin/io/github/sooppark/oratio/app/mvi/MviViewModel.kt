package io.github.sooppark.oratio.app.mvi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The one screen-state convention of the app (docs/04 §2-7), without a library: a screen has
 *
 * - [S] **state** — everything the screen draws, one immutable `XxxUiState`, read from [state];
 * - [I] **intents** — what the user did, a `sealed interface XxxIntent` named as user actions
 *   (`CheckChanged`, `OpenOfficial`), the only way in: [onIntent];
 * - [E] **effects** — one-off things the screen does once and forgets (navigate, say something):
 *   a `sealed interface XxxEffect` read from [effects]; [NoEffect] for a screen without any.
 *
 * Nothing forces how [state] is made. A screen that owns its state keeps a `MutableStateFlow` and
 * changes it with `update { }` in [onIntent]; a screen whose state follows storage and the clock
 * derives it with `combine(...)` and [toState] and reduces nothing. Either way the ViewModel exposes
 * only [state], [effects] and [onIntent]; every helper is private.
 *
 * Effects wait in a buffer until a collector (the Route, see [CollectEffects]) is there, so an
 * effect sent while the screen is stopped or being recreated is not lost, and each effect goes to
 * exactly one collection, once. State is for what stays true (a failed link, a loaded list);
 * an effect is for what happens (leave the screen once the write is stored).
 *
 * Create it through an explicit initializer (`viewModel { XxxViewModel(graph.…) }`): iOS has no
 * reflection-based default factory.
 *
 * @param scope becomes `viewModelScope` (cancelled when the ViewModel is cleared); tests pass their own.
 */
internal abstract class MviViewModel<S, in I, E>(scope: CoroutineScope) : ViewModel(scope) {

    /** What the screen shows now. */
    abstract val state: StateFlow<S>

    private val effectChannel = Channel<E>(Channel.BUFFERED)

    /** One-off events for the Route, in the order they were sent; collect with [CollectEffects]. */
    val effects: Flow<E> = effectChannel.receiveAsFlow()

    /** Handles what the user did. Called on the main thread; long work goes into `viewModelScope.launch`. */
    abstract fun onIntent(intent: I)

    /**
     * Queues [effect] for the Route. Never drops and never reorders: started undispatched, so it
     * is in the queue before this call returns, and when the buffer is full it waits its turn.
     */
    protected fun sendEffect(effect: E) {
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) { effectChannel.send(effect) }
    }

    /**
     * Drops the effects nobody has taken yet. A Route that must not act on an effect that arrives
     * after the user has moved on (a tab switch while a write was running) calls this when it
     * leaves the composition; see [DiscardPendingEffectsOnLeave].
     */
    fun discardPendingEffects() {
        while (effectChannel.tryReceive().isSuccess) {
            // Drained one by one: a sender waiting on a full buffer is let in by each receive.
        }
    }

    /**
     * [this] as a [StateFlow] that runs while the screen is shown and for [STOP_TIMEOUT_MILLIS]
     * after, so a quick trip to another tab or a configuration change does not restart the flows.
     */
    protected fun <T> Flow<T>.toState(initialValue: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/** The effect type of a screen that has none. An empty sealed type: no value of it can exist. */
internal sealed interface NoEffect
