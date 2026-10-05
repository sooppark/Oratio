package io.github.sooppark.oratio.feature.rosary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class RosaryTapGateTest {

    /** Taps at the given milliseconds after the first; whether each one was accepted. */
    private fun tapsAt(vararg millis: Int): List<Boolean> {
        val time = TestTimeSource()
        val gate = RosaryTapGate(time = time)
        var now = 0
        return millis.map { at ->
            time += (at - now).milliseconds
            now = at
            gate.accept()
        }
    }

    @Test
    fun tapsWithin400msOfTheLastAcceptedOneAreIgnored() {
        assertEquals(listOf(true, false, false, false), tapsAt(0, 120, 250, 399))
    }

    @Test
    fun theFirstTapAndATapAfterTheGapAreAccepted() {
        // Measured from the last accepted tap, not the last ignored one.
        assertEquals(listOf(true, false, true, false, true), tapsAt(0, 300, 400, 790, 800))
    }

    @Test
    fun holdStartsTheGapWithoutATap() {
        val time = TestTimeSource()
        val gate = RosaryTapGate(time = time)
        gate.hold()
        time += 150.milliseconds
        assertEquals(false, gate.accept())
        time += 250.milliseconds
        assertEquals(true, gate.accept())
    }
}
