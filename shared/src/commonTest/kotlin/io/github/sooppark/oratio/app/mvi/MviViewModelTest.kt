package io.github.sooppark.oratio.app.mvi

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class) // UnconfinedTestDispatcher, runCurrent
class MviViewModelTest {
    private sealed interface Intent {
        data object Increment : Intent
        data class Say(val text: String) : Intent
    }

    private sealed interface Effect {
        data class Said(val text: String) : Effect
    }

    /** Owns its state (a reducer) and sends an effect per `Say`. */
    private class CounterViewModel(scope: CoroutineScope) : MviViewModel<Int, Intent, Effect>(scope) {
        private val count = MutableStateFlow(0)
        override val state: StateFlow<Int> = count

        override fun onIntent(intent: Intent) {
            when (intent) {
                Intent.Increment -> count.update { it + 1 }
                is Intent.Say -> sendEffect(Effect.Said(intent.text))
            }
        }
    }

    /** Derives its state from a flow (no reducer) with [toState]; has no effects. */
    private class DerivedViewModel(source: MutableStateFlow<String>, scope: CoroutineScope) : MviViewModel<String?, Unit, NoEffect>(scope) {
        override val state: StateFlow<String?> = source.toState(initialValue = null)

        override fun onIntent(intent: Unit) = Unit
    }

    private fun TestScope.counter() = CounterViewModel(backgroundScope)

    /** Collects [MviViewModel.effects] like a Route does: from now on, until the test ends. */
    private fun TestScope.collect(viewModel: CounterViewModel): MutableList<Effect> {
        val received = mutableListOf<Effect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { received += it } }
        runCurrent()
        return received
    }

    @Test
    fun anEffectSentBeforeAnyoneCollectsIsDeliveredWhenTheCollectionStarts() = runTest {
        val viewModel = counter()
        viewModel.onIntent(Intent.Say("one"))
        viewModel.onIntent(Intent.Say("two"))

        val received = collect(viewModel)

        assertEquals(listOf<Effect>(Effect.Said("one"), Effect.Said("two")), received)
    }

    @Test
    fun anEffectIsDeliveredOnceEvenWhenTheCollectionIsRestarted() = runTest {
        val viewModel = counter()
        viewModel.onIntent(Intent.Say("once"))
        assertEquals(Effect.Said("once"), viewModel.effects.first()) // the screen was shown, then stopped

        val afterRestart = collect(viewModel)
        viewModel.onIntent(Intent.Say("next"))
        runCurrent()

        assertEquals(listOf<Effect>(Effect.Said("next")), afterRestart)
    }

    @Test
    fun twoCollectorsShareTheEffectsInsteadOfEachGettingAll() = runTest {
        val viewModel = counter()
        val first = collect(viewModel)
        val second = collect(viewModel)

        repeat(4) { viewModel.onIntent(Intent.Say("e$it")) }
        runCurrent()

        val all = first + second
        assertEquals(4, all.size)
        assertEquals(setOf("e0", "e1", "e2", "e3"), all.map { (it as Effect.Said).text }.toSet())
    }

    @Test
    fun effectsKeepTheirOrderBeyondTheBufferSize() = runTest {
        val viewModel = counter()
        repeat(200) { viewModel.onIntent(Intent.Say("e$it")) } // more than the buffer holds: the rest wait their turn

        val received = collect(viewModel)
        runCurrent()

        assertEquals((0 until 200).map<Int, Effect> { Effect.Said("e$it") }, received)
    }

    @Test
    fun discardedEffectsAreNotDeliveredLater() = runTest {
        val viewModel = counter()
        viewModel.onIntent(Intent.Say("stale"))
        viewModel.discardPendingEffects()
        viewModel.onIntent(Intent.Say("fresh"))

        assertEquals(listOf<Effect>(Effect.Said("fresh")), collect(viewModel))
    }

    @Test
    fun discardingAlsoLetsInTheEffectsThatWereWaitingForRoom() = runTest {
        val viewModel = counter()
        repeat(100) { viewModel.onIntent(Intent.Say("e$it")) } // buffer is 64
        viewModel.discardPendingEffects()
        runCurrent()
        viewModel.discardPendingEffects()

        assertTrue(collect(viewModel).isEmpty())
    }

    @Test
    fun intentsReduceTheOwnedState() = runTest {
        val viewModel = counter()
        viewModel.onIntent(Intent.Increment)
        viewModel.onIntent(Intent.Increment)

        assertEquals(2, viewModel.state.value)
    }

    @Test
    fun aDerivedStateStartsEmptyThenFollowsItsSourceWhileCollected() = runTest {
        val source = MutableStateFlow("a")
        val viewModel = DerivedViewModel(source, backgroundScope)
        assertEquals(null, viewModel.state.value) // nobody collects yet

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        runCurrent()
        assertEquals("a", viewModel.state.value)

        source.value = "b"
        runCurrent()
        assertEquals("b", viewModel.state.value)
    }
}
