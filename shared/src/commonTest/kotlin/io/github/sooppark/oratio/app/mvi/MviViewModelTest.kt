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

    /** 자신의 state를 가지며(리듀서), `Say`마다 effect를 보낸다. */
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

    /** [toState]로 flow에서 state를 만들며(리듀서 없음), effect가 없다. */
    private class DerivedViewModel(source: MutableStateFlow<String>, scope: CoroutineScope) : MviViewModel<String?, Unit, NoEffect>(scope) {
        override val state: StateFlow<String?> = source.toState(initialValue = null)

        override fun onIntent(intent: Unit) = Unit
    }

    private fun TestScope.counter() = CounterViewModel(backgroundScope)

    /** Route처럼 [MviViewModel.effects]를 모은다. 지금부터 테스트가 끝날 때까지 수집한다. */
    private fun TestScope.collect(viewModel: CounterViewModel): MutableList<Effect> {
        val received = mutableListOf<Effect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { received += it } }
        runCurrent()
        return received
    }

    @Test
    fun anEffectSentBeforeAnyoneCollectsIsDeliveredWhenTheCollectionStarts() = runTest {
        // given
        val viewModel = counter()
        viewModel.onIntent(Intent.Say("one"))
        viewModel.onIntent(Intent.Say("two"))

        // when
        val received = collect(viewModel)

        // then
        assertEquals(listOf<Effect>(Effect.Said("one"), Effect.Said("two")), received)
    }

    @Test
    fun anEffectIsDeliveredOnceEvenWhenTheCollectionIsRestarted() = runTest {
        // given
        val viewModel = counter()
        viewModel.onIntent(Intent.Say("once"))
        assertEquals(Effect.Said("once"), viewModel.effects.first()) // 화면이 보였다가 멈춘 상황이다

        // when
        val afterRestart = collect(viewModel)
        viewModel.onIntent(Intent.Say("next"))
        runCurrent()

        // then
        assertEquals(listOf<Effect>(Effect.Said("next")), afterRestart)
    }

    @Test
    fun twoCollectorsShareTheEffectsInsteadOfEachGettingAll() = runTest {
        // given
        val viewModel = counter()
        val first = collect(viewModel)
        val second = collect(viewModel)

        // when
        repeat(4) { viewModel.onIntent(Intent.Say("e$it")) }
        runCurrent()

        // then
        val all = first + second
        assertEquals(4, all.size)
        assertEquals(setOf("e0", "e1", "e2", "e3"), all.map { (it as Effect.Said).text }.toSet())
    }

    @Test
    fun effectsKeepTheirOrderBeyondTheBufferSize() = runTest {
        // given
        val viewModel = counter()
        repeat(200) { viewModel.onIntent(Intent.Say("e$it")) } // 버퍼가 담는 양보다 많아서, 나머지는 차례를 기다린다

        // when
        val received = collect(viewModel)
        runCurrent()

        // then
        assertEquals((0 until 200).map<Int, Effect> { Effect.Said("e$it") }, received)
    }

    @Test
    fun discardedEffectsAreNotDeliveredLater() = runTest {
        // given
        val viewModel = counter()
        viewModel.onIntent(Intent.Say("stale"))

        // when
        viewModel.discardPendingEffects()
        viewModel.onIntent(Intent.Say("fresh"))

        // then
        assertEquals(listOf<Effect>(Effect.Said("fresh")), collect(viewModel))
    }

    @Test
    fun discardingAlsoLetsInTheEffectsThatWereWaitingForRoom() = runTest {
        // given
        val viewModel = counter()
        repeat(100) { viewModel.onIntent(Intent.Say("e$it")) } // 버퍼는 64개다

        // when
        viewModel.discardPendingEffects()
        runCurrent()
        viewModel.discardPendingEffects()

        // then
        assertTrue(collect(viewModel).isEmpty())
    }

    @Test
    fun intentsReduceTheOwnedState() = runTest {
        // given
        val viewModel = counter()

        // when
        viewModel.onIntent(Intent.Increment)
        viewModel.onIntent(Intent.Increment)

        // then
        assertEquals(2, viewModel.state.value)
    }

    @Test
    fun aDerivedStateStartsEmptyThenFollowsItsSourceWhileCollected() = runTest {
        // given
        val source = MutableStateFlow("a")
        val viewModel = DerivedViewModel(source, backgroundScope)

        // then
        assertEquals(null, viewModel.state.value) // 아직 아무도 수집하지 않는다

        // when
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        runCurrent()

        // then
        assertEquals("a", viewModel.state.value)

        // when
        source.value = "b"
        runCurrent()

        // then
        assertEquals("b", viewModel.state.value)
    }
}
