package io.github.sooppark.oratio.core.data.novena

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery.GLORIOUS
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery.JOYFUL
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery.LUMINOUS
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery.SORROWFUL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** docs/02 §8-4 acceptance 5. The 4-day cycle is provisional (P1–P3); the tables below are typed from the rule. */
class NovenaMysteryTest {
    private fun mysteries(kind: NovenaKind, cycle: MysteryCycle): List<RosaryMystery?> =
        (1..kind.length).map { NovenaSchedule.mysteryOf(kind, cycle, it) }

    @Test
    fun threeDayCycleIsJoyfulSorrowfulGlorious() {
        val days = mysteries(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY)
        assertEquals(listOf(JOYFUL, SORROWFUL, GLORIOUS, JOYFUL, SORROWFUL, GLORIOUS), days.take(6))
        assertEquals(GLORIOUS, days[26]) // day 27 ends 청원 on 영광
        assertEquals(JOYFUL, days[27]) // day 28 starts 감사 on 환희
        assertEquals(GLORIOUS, days[53])
    }

    @Test
    fun threeDayCycleGivesEachSetNineDaysPerPhase() {
        val days = mysteries(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY)
        listOf(days.subList(0, 27), days.subList(27, 54)).forEach { phase ->
            assertEquals(mapOf(JOYFUL to 9, SORROWFUL to 9, GLORIOUS to 9), phase.groupingBy { it!! }.eachCount())
        }
    }

    @Test
    fun fourDayCycleRunsOnAcrossDay28() {
        // Provisional P2: the cycle is not restarted at 감사.
        val days = mysteries(NovenaKind.FIFTY_FOUR, MysteryCycle.FOUR_DAY)
        assertEquals(listOf(JOYFUL, LUMINOUS, SORROWFUL, GLORIOUS), days.take(4))
        assertEquals(SORROWFUL, days[26])
        assertEquals(GLORIOUS, days[27])
        assertEquals(JOYFUL, days[28])
        assertEquals(LUMINOUS, days[53])
        assertEquals(JOYFUL, NovenaSchedule.mysteryOf(NovenaKind.NINE, MysteryCycle.FOUR_DAY, 9))
        assertEquals(GLORIOUS, NovenaSchedule.mysteryOf(NovenaKind.NINE, MysteryCycle.THREE_DAY, 9))
    }

    @Test
    fun noCycleMeansNoMystery() {
        assertEquals(List(9) { null }, mysteries(NovenaKind.NINE, MysteryCycle.NONE))
    }

    @Test
    fun storageIdsAreStableAndUnknownIsNull() {
        assertEquals(listOf("rosary54", "novena9"), NovenaKind.entries.map { it.storageId })
        assertEquals(listOf("three", "four", "none"), MysteryCycle.entries.map { it.storageId })
        assertEquals(listOf("on_day", "makeup"), RecordKind.entries.map { it.storageId })
        NovenaKind.entries.forEach { assertEquals(it, NovenaKind.fromStorageId(it.storageId)) }
        MysteryCycle.entries.forEach { assertEquals(it, MysteryCycle.fromStorageId(it.storageId)) }
        RecordKind.entries.forEach { assertEquals(it, RecordKind.fromStorageId(it.storageId)) }
        assertNull(NovenaKind.fromStorageId("rosary72"))
        assertNull(MysteryCycle.fromStorageId("five"))
        assertNull(RecordKind.fromStorageId("ON_DAY"))
    }

    @Test
    fun cyclesAllowedPerKind() {
        assertEquals(listOf(MysteryCycle.THREE_DAY, MysteryCycle.FOUR_DAY), NovenaKind.FIFTY_FOUR.allowedCycles)
        assertEquals(MysteryCycle.THREE_DAY, NovenaKind.FIFTY_FOUR.defaultCycle)
        assertEquals(listOf(MysteryCycle.NONE, MysteryCycle.THREE_DAY, MysteryCycle.FOUR_DAY), NovenaKind.NINE.allowedCycles)
        assertEquals(MysteryCycle.NONE, NovenaKind.NINE.defaultCycle)
        assertEquals(54, NovenaKind.FIFTY_FOUR.length)
        assertEquals(27, NovenaKind.FIFTY_FOUR.phaseLength)
        assertEquals(9, NovenaKind.NINE.length)
        assertNull(NovenaKind.NINE.phaseLength)
    }
}
