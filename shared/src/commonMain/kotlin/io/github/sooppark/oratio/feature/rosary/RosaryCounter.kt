package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.platform.HapticPattern
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** What just happened on the praying screen; announcements are worded by it ([announcement]). */
internal enum class RosaryMove { OPENED, ADVANCED, DECADE_FINISHED, COMPLETED, UNDONE }

/**
 * The result of a tap: the step now current ([index]), whether the rosary is [completed], and the
 * [haptic] to play (the ViewModel drops it when the user turned vibration off).
 */
internal data class RosaryTransition(val index: Int, val completed: Boolean, val move: RosaryMove, val haptic: HapticPattern)

/**
 * One tap on the step at [index] (docs/02 §8-3: one tap = one bead):
 * - an ordinary bead → the next step, LIGHT;
 * - the last bead of a decade → the next step, MEDIUM (5 times in a rosary);
 * - the closing step → completed, SUCCESS. Completion is terminal: the caller stops tapping.
 */
internal fun RosaryOrder.advance(index: Int): RosaryTransition = when {
    index >= lastIndex -> RosaryTransition(lastIndex, completed = true, move = RosaryMove.COMPLETED, haptic = HapticPattern.SUCCESS)
    isDecadeEnd(index) -> RosaryTransition(index + 1, completed = false, move = RosaryMove.DECADE_FINISHED, haptic = HapticPattern.MEDIUM)
    else -> RosaryTransition(index + 1, completed = false, move = RosaryMove.ADVANCED, haptic = HapticPattern.LIGHT)
}

/** "한 알 되돌리기": back one step with the UNDO pattern; null on the cross, where there is nothing before. */
internal fun RosaryOrder.undo(index: Int): RosaryTransition? =
    if (index <= 0) null else RosaryTransition(index - 1, completed = false, move = RosaryMove.UNDONE, haptic = HapticPattern.UNDO)

/**
 * Ignores a tap within [minGap] of the last accepted one: a shaky double tap moves one bead, not
 * two (docs/02 §8-3 임시 규칙 P13). Not thread-safe; use from the main thread.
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
     * Starts the gap now, as if a tap had just been accepted. For a screen that has just come to
     * the front: the second tap of a double tap on the button that opened it lands there.
     */
    fun hold() {
        lastAccepted = time.markNow()
    }
}
