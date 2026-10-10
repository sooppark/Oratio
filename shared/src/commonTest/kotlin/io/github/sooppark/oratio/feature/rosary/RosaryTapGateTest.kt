package io.github.sooppark.oratio.feature.rosary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class RosaryTapGateTest {

    /** 첫 탭 이후 주어진 밀리초마다 탭하고, 각 탭의 수락 여부를 돌려준다. */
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
        // when & then
        assertEquals(listOf(true, false, false, false), tapsAt(0, 120, 250, 399))
    }

    @Test
    fun theFirstTapAndATapAfterTheGapAreAccepted() {
        // when & then
        // 무시한 탭이 아니라 마지막으로 수락한 탭부터 잰다.
        assertEquals(listOf(true, false, true, false, true), tapsAt(0, 300, 400, 790, 800))
    }

    @Test
    fun holdStartsTheGapWithoutATap() {
        // given
        val time = TestTimeSource()
        val gate = RosaryTapGate(time = time)

        // when
        gate.hold()
        time += 150.milliseconds
        val early = gate.accept()
        time += 250.milliseconds
        val later = gate.accept()

        // then
        assertEquals(false, early)
        assertEquals(true, later)
    }
}
