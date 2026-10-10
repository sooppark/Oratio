package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.platform.HapticPattern
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** 기도 화면에서 방금 일어난 일. 안내 문구는 이것으로 만든다([announcement]). */
internal enum class RosaryMove { OPENED, ADVANCED, DECADE_FINISHED, COMPLETED, UNDONE }

/**
 * 누름의 결과. 지금 현재인 단계([index]), 묵주기도가 [completed]인지, 재생할 [haptic]이다
 * (사용자가 진동을 껐으면 ViewModel이 버린다).
 */
internal data class RosaryTransition(val index: Int, val completed: Boolean, val move: RosaryMove, val haptic: HapticPattern)

/**
 * [index] 단계에서의 한 번 누름(docs/02 §8-3: 한 번 누르면 한 알):
 * - 일반 알 → 다음 단계, LIGHT;
 * - 단의 마지막 알 → 다음 단계, MEDIUM(묵주기도 한 번에 5번);
 * - 마침 단계 → 완료, SUCCESS. 완료는 끝이다. 호출자는 더 누르지 않는다.
 */
internal fun RosaryOrder.advance(index: Int): RosaryTransition = when {
    index >= lastIndex -> RosaryTransition(lastIndex, completed = true, move = RosaryMove.COMPLETED, haptic = HapticPattern.SUCCESS)
    isDecadeEnd(index) -> RosaryTransition(index + 1, completed = false, move = RosaryMove.DECADE_FINISHED, haptic = HapticPattern.MEDIUM)
    else -> RosaryTransition(index + 1, completed = false, move = RosaryMove.ADVANCED, haptic = HapticPattern.LIGHT)
}

/** "한 알 되돌리기": UNDO 패턴으로 한 단계 뒤로 간다. 앞에 아무것도 없는 십자가에서는 null이다. */
internal fun RosaryOrder.undo(index: Int): RosaryTransition? =
    if (index <= 0) null else RosaryTransition(index - 1, completed = false, move = RosaryMove.UNDONE, haptic = HapticPattern.UNDO)

/**
 * 마지막으로 받아들인 누름 뒤 [minGap] 안의 누름을 무시한다. 떨리는 손의 두 번 누름은 두 알이 아니라
 * 한 알을 움직인다(docs/02 §8-3 임시 규칙 P13). 스레드 안전하지 않으므로 메인 스레드에서 쓴다.
 */
internal class RosaryTapGate(
    private val minGap: Duration = 400.milliseconds,
    private val time: TimeSource = TimeSource.Monotonic,
) {
    private var lastAccepted: TimeMark? = null

    fun accept(): Boolean {
        val last = lastAccepted
        if (last != null && last.elapsedNow() < minGap) return false
        lastAccepted = time.markNow()
        return true
    }

    /**
     * 방금 누름을 받아들인 것처럼 지금부터 간격을 시작한다. 막 앞으로 나온 화면용이다.
     * 그 화면을 연 버튼을 두 번 누를 때의 두 번째 누름이 여기에 떨어진다.
     */
    fun hold() {
        lastAccepted = time.markNow()
    }
}
