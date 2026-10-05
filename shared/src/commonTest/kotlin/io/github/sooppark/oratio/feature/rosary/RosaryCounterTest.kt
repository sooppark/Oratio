package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.platform.HapticPattern
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The tap model on the bundled order: 61 taps, MEDIUM after each decade, SUCCESS at the end (docs/02 §8-3). */
class RosaryCounterTest {
    private val order = RosaryContent.order

    /** Taps from the cross to completion; the haptic of each tap, in order. */
    private fun fullRun(): List<RosaryTransition> {
        val taps = mutableListOf<RosaryTransition>()
        var index = 0
        while (true) {
            val transition = order.advance(index)
            taps += transition
            if (transition.completed) return taps
            index = transition.index
        }
    }

    @Test
    fun aFullRosaryIs61TapsWith55Light5MediumAnd1Success() {
        val taps = fullRun()
        assertEquals(61, taps.size)
        assertEquals(55, taps.count { it.haptic == HapticPattern.LIGHT })
        assertEquals(5, taps.count { it.haptic == HapticPattern.MEDIUM })
        assertEquals(listOf(HapticPattern.SUCCESS), taps.filter { it.completed }.map { it.haptic })
        assertTrue(taps.last().completed)
        assertEquals(RosaryMove.COMPLETED, taps.last().move)
    }

    @Test
    fun mediumComesOnlyAfterTheLastBeadOfEachDecade() {
        val taps = fullRun()
        // Tap numbers (1-based) of the decade ends: 5 opening taps + 11 per decade.
        assertEquals(listOf(16, 27, 38, 49, 60), taps.withIndex().filter { it.value.haptic == HapticPattern.MEDIUM }.map { it.index + 1 })
        assertEquals(listOf(15, 26, 37, 48, 59), order.steps.indices.filter { order.isDecadeEnd(it) })
        taps.filter { it.haptic == HapticPattern.MEDIUM }.forEach { assertEquals(RosaryMove.DECADE_FINISHED, it.move) }
        // The end of the opening is an ordinary bead (P6).
        assertEquals(HapticPattern.LIGHT, order.advance(4).haptic)
        // Ten Hail Marys between consecutive decade ends.
        val ends = listOf(15, 26, 37, 48, 59)
        ends.zipWithNext().forEach { (from, to) ->
            assertEquals(10, order.steps.subList(from + 1, to + 1).count { "hail-mary" in it.prayerIds })
        }
    }

    @Test
    fun undoStepsBackOneBeadWithItsOwnPatternAndStopsAtTheCross() {
        val back = assertNotNull(order.undo(7))
        assertEquals(6, back.index)
        assertEquals(RosaryMove.UNDONE, back.move)
        assertEquals(HapticPattern.UNDO, back.haptic)
        assertFalse(back.completed)
        assertEquals(0, assertNotNull(order.undo(1)).index)
        assertNull(order.undo(0))
    }

    @Test
    fun undoFromADecadesLargeBeadReturnsToThePreviousTenthBead() {
        val secondDecade = order.sectionStart(2)
        val back = order.steps[assertNotNull(order.undo(secondDecade)).index]
        assertEquals(1, back.section)
        assertEquals(10, back.smallNumber)
        // Tapping it again finishes the first decade once more.
        assertEquals(HapticPattern.MEDIUM, order.advance(back.index).haptic)
    }

    @Test
    fun theClosingTapCompletesAndStaysOnTheClosingStep() {
        val done = order.advance(order.lastIndex)
        assertTrue(done.completed)
        assertEquals(order.lastIndex, done.index)
        assertEquals(BeadKind.END, order.steps[done.index].kind)
        assertFalse(order.advance(order.lastIndex - 1).completed)
    }

    @Test
    fun everyStepRoundTripsThroughSectionAndBead() {
        order.steps.forEach { step -> assertEquals(step.index, order.indexOf(step.section, step.bead)) }
    }

    @Test
    fun storedPositionsOutsideTheOrderAreClamped() {
        assertEquals(order.lastIndex, order.indexOf(section = 9, bead = 0))
        assertEquals(3, order.indexOf(section = -1, bead = 3))
        // An older order with more beads: the user stays in the same decade, on its last bead.
        assertEquals(26, order.indexOf(section = 2, bead = 99))
        assertEquals(5, order.indexOf(section = 1, bead = -5))
    }
}
