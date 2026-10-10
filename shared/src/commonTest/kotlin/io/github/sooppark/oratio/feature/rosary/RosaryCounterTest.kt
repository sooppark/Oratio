package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.platform.HapticPattern
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 내장된 순서의 탭 모델. 61번 탭하고, 매 단 뒤에 MEDIUM, 끝에 SUCCESS를 낸다(docs/02 §8-3). */
class RosaryCounterTest {
    private val order = RosaryContent.order

    /** 십자가에서 완료까지 탭하며, 탭마다의 전환(진동 포함)을 순서대로 돌려준다. */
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
        // when
        val taps = fullRun()

        // then
        assertEquals(61, taps.size)
        assertEquals(55, taps.count { it.haptic == HapticPattern.LIGHT })
        assertEquals(5, taps.count { it.haptic == HapticPattern.MEDIUM })
        assertEquals(listOf(HapticPattern.SUCCESS), taps.filter { it.completed }.map { it.haptic })
        assertTrue(taps.last().completed)
        assertEquals(RosaryMove.COMPLETED, taps.last().move)
    }

    @Test
    fun mediumComesOnlyAfterTheLastBeadOfEachDecade() {
        // when
        val taps = fullRun()

        // then
        // 단 끝의 탭 번호(1부터): 도입 5번 + 단마다 11번.
        assertEquals(listOf(16, 27, 38, 49, 60), taps.withIndex().filter { it.value.haptic == HapticPattern.MEDIUM }.map { it.index + 1 })
        assertEquals(listOf(15, 26, 37, 48, 59), order.steps.indices.filter { order.isDecadeEnd(it) })
        taps.filter { it.haptic == HapticPattern.MEDIUM }.forEach { assertEquals(RosaryMove.DECADE_FINISHED, it.move) }
        // 도입의 끝은 평범한 알이다(P6).
        assertEquals(HapticPattern.LIGHT, order.advance(4).haptic)
        // 이웃한 단 끝 사이에는 성모송이 열 번 있다.
        val ends = listOf(15, 26, 37, 48, 59)
        ends.zipWithNext().forEach { (from, to) ->
            assertEquals(10, order.steps.subList(from + 1, to + 1).count { "hail-mary" in it.prayerIds })
        }
    }

    @Test
    fun undoStepsBackOneBeadWithItsOwnPatternAndStopsAtTheCross() {
        // when
        val back = assertNotNull(order.undo(7))

        // then
        assertEquals(6, back.index)
        assertEquals(RosaryMove.UNDONE, back.move)
        assertEquals(HapticPattern.UNDO, back.haptic)
        assertFalse(back.completed)
        assertEquals(0, assertNotNull(order.undo(1)).index)
        assertNull(order.undo(0))
    }

    @Test
    fun undoFromADecadesLargeBeadReturnsToThePreviousTenthBead() {
        // given
        val secondDecade = order.sectionStart(2)

        // when
        val back = order.steps[assertNotNull(order.undo(secondDecade)).index]

        // then
        assertEquals(1, back.section)
        assertEquals(10, back.smallNumber)
        // 다시 탭하면 첫째 단을 한 번 더 마친다.
        assertEquals(HapticPattern.MEDIUM, order.advance(back.index).haptic)
    }

    @Test
    fun theClosingTapCompletesAndStaysOnTheClosingStep() {
        // when
        val done = order.advance(order.lastIndex)

        // then
        assertTrue(done.completed)
        assertEquals(order.lastIndex, done.index)
        assertEquals(BeadKind.END, order.steps[done.index].kind)
        assertFalse(order.advance(order.lastIndex - 1).completed)
    }

    @Test
    fun everyStepRoundTripsThroughSectionAndBead() {
        // when & then
        order.steps.forEach { step -> assertEquals(step.index, order.indexOf(step.section, step.bead)) }
    }

    @Test
    fun storedPositionsOutsideTheOrderAreClamped() {
        // when & then
        assertEquals(order.lastIndex, order.indexOf(section = 9, bead = 0))
        assertEquals(3, order.indexOf(section = -1, bead = 3))
        // 알이 더 많았던 옛 순서: 같은 단의 마지막 알에 머문다.
        assertEquals(26, order.indexOf(section = 2, bead = 99))
        assertEquals(5, order.indexOf(section = 1, bead = -5))
    }
}
