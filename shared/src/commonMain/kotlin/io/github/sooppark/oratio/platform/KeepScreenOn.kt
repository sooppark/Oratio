package io.github.sooppark.oratio.platform

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * 이것이 컴포지션에 있고 앱이 resumed인 동안 화면을 켜 둔다(docs/02 §8-3: 기도 화면). 화면을 떠나거나
 * 앱이 백그라운드로 가거나 프로세스가 끝나면 해제하고, 앱이 돌아오면(예: 전화를 받은 뒤) 다시 잡는다.
 */
@Composable
internal fun KeepScreenOnEffect() {
    val apply = rememberKeepScreenOnFlag()
    LifecycleResumeEffect(apply) {
        val release = KeepAwake.hold(apply)
        onPauseOrDispose { release() }
    }
}

/**
 * 화면을 켜 두려는 화면의 수를 센다. 플랫폼 플래그는 전역 스위치 하나이므로, 빠르게 뒤로 갔다가 다시 들어가면
 * 새 화면이 잡은 뒤에 옛 화면의 해제가 실행될 수 있다. 세어 두면 마지막 보유자가 떠날 때까지 플래그가 켜져 있다
 * (디자인 리뷰 S7).
 */
internal class KeepAwakeHolders {
    private var holders = 0

    /** 보유자를 더하고 적용할 플래그(항상 켜짐)를 돌려준다. 메인 스레드 전용. */
    fun acquire(): Boolean {
        holders++
        return true
    }

    /** 보유자를 빼고 적용할 플래그(다른 보유자가 있으면 켜짐)를 돌려준다. 메인 스레드 전용. */
    fun release(): Boolean {
        holders = (holders - 1).coerceAtLeast(0)
        return holders > 0
    }

    /**
     * 보유자를 더하고 [apply]로 플래그를 플랫폼에 적용한다. 돌려주는 함수는 그 보유자를 빼고 센 플래그를
     * 다시 적용한다. 메인 스레드 전용.
     */
    fun hold(apply: (Boolean) -> Unit): () -> Unit {
        apply(acquire())
        return { apply(release()) }
    }
}

/** [KeepScreenOnEffect] 뒤에 있는 프로세스 전체의 카운트. */
internal val KeepAwake = KeepAwakeHolders()

/**
 * 플랫폼의 화면 켜 둠 플래그를 설정한다. Android에서는 Compose 뷰의 `keepScreenOn`(보이는 동안 창의
 * FLAG_KEEP_SCREEN_ON), iOS에서는 `UIApplication.idleTimerDisabled`이다.
 */
@Composable
internal expect fun rememberKeepScreenOnFlag(): (Boolean) -> Unit
