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
 * 앱의 단일 화면 상태 규약(docs/04 §2-7)이며 라이브러리 없이 쓴다. 화면은 다음 세 가지를 가진다.
 *
 * - [S] **state** — 화면이 그리는 모든 것. 불변 `XxxUiState` 하나이며 [state]로 읽는다.
 * - [I] **intents** — 사용자가 한 일. 사용자 행동으로 이름 붙인 `sealed interface XxxIntent`
 *   (`CheckChanged`, `OpenOfficial`)이며 들어가는 유일한 길인 [onIntent]로 보낸다.
 * - [E] **effects** — 화면이 한 번 하고 잊는 일(이동, 안내 말하기). `sealed interface XxxEffect`이며
 *   [effects]로 읽는다. 효과가 없는 화면은 [NoEffect]를 쓴다.
 *
 * [state]를 만드는 방식은 강제하지 않는다. 상태를 직접 가진 화면은 `MutableStateFlow`를 두고 [onIntent]에서
 * `update { }`로 바꾼다. 상태가 저장소와 시계를 따르는 화면은 `combine(...)`과 [toState]로 만들며 리듀스하지 않는다.
 * 어느 쪽이든 ViewModel은 [state], [effects], [onIntent]만 드러내고 나머지 도우미는 모두 private이다.
 *
 * 효과는 수집자(Route, [CollectEffects] 참고)가 나타날 때까지 버퍼에서 기다린다. 그래서 화면이 멈췄거나 다시
 * 만들어지는 동안 보낸 효과도 사라지지 않고, 각 효과는 정확히 한 번의 수집에만 한 번 전달된다. 상태는 계속 참인
 * 것(실패한 링크, 불러온 목록)을 담고, 효과는 일어나는 일(쓰기가 저장되면 화면을 떠난다)을 담는다.
 *
 * 명시적 initializer(`viewModel { XxxViewModel(graph.…) }`)로 만든다. iOS에는 리플렉션 기반 기본 팩토리가 없다.
 *
 * @param scope `viewModelScope`가 된다(ViewModel이 정리될 때 취소된다). 테스트는 자기 것을 넘긴다.
 */
internal abstract class MviViewModel<S, in I, E>(scope: CoroutineScope) : ViewModel(scope) {

    /** 지금 화면이 보여 주는 것. */
    abstract val state: StateFlow<S>

    private val effectChannel = Channel<E>(Channel.BUFFERED)

    /** Route를 위한 일회성 이벤트이며 보낸 순서대로 나온다. [CollectEffects]로 수집한다. */
    val effects: Flow<E> = effectChannel.receiveAsFlow()

    /** 사용자가 한 일을 처리한다. 메인 스레드에서 호출되며 오래 걸리는 일은 `viewModelScope.launch`에 넣는다. */
    abstract fun onIntent(intent: I)

    /**
     * [effect]를 Route를 위해 큐에 넣는다. 버리거나 순서를 바꾸지 않는다. undispatched로 시작하므로 이 호출이
     * 돌아오기 전에 이미 큐에 들어가 있고, 버퍼가 차면 차례를 기다린다.
     */
    protected fun sendEffect(effect: E) {
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) { effectChannel.send(effect) }
    }

    /**
     * 아직 아무도 받지 않은 효과를 버린다. 사용자가 떠난 뒤(쓰기가 진행되는 동안 탭 전환 등) 도착한 효과에 따라
     * 행동하면 안 되는 Route가 컴포지션을 떠날 때 이를 호출한다. [DiscardPendingEffectsOnLeave]를 참고한다.
     */
    fun discardPendingEffects() {
        while (effectChannel.tryReceive().isSuccess) {
            // 하나씩 비운다. 가득 찬 버퍼에서 기다리던 송신자는 receive 한 번마다 하나씩 들어온다.
        }
    }

    /**
     * [this]를 [StateFlow]로 만든다. 화면이 보이는 동안과 그 뒤 [STOP_TIMEOUT_MILLIS] 동안 실행되므로, 다른 탭으로
     * 잠깐 다녀오거나 구성이 바뀌어도 플로우가 다시 시작되지 않는다.
     */
    protected fun <T> Flow<T>.toState(initialValue: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

/** 효과가 없는 화면의 효과 타입. 빈 sealed 타입이라 이 타입의 값은 존재할 수 없다. */
internal sealed interface NoEffect
