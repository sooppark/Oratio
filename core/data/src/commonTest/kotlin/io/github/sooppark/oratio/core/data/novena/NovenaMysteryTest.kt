package io.github.sooppark.oratio.core.data.novena

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery.GLORIOUS
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery.JOYFUL
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery.LUMINOUS
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery.SORROWFUL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** docs/02 §8-4 인수 조건 5를 검증한다. 4일 주기는 잠정이다(P1–P3). 아래 표는 규칙에서 옮겨 적은 것이다. */
class NovenaMysteryTest {
    private fun mysteries(kind: NovenaKind, cycle: MysteryCycle): List<RosaryMystery?> =
        (1..kind.length).map { NovenaSchedule.mysteryOf(kind, cycle, it) }

    /** 3일 주기는 환희, 고통, 영광 순이다. */
    @Test
    fun threeDayCycleIsJoyfulSorrowfulGlorious() {
        // when
        val days = mysteries(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY)

        // then
        assertEquals(listOf(JOYFUL, SORROWFUL, GLORIOUS, JOYFUL, SORROWFUL, GLORIOUS), days.take(6))
        assertEquals(GLORIOUS, days[26]) // 27일차는 영광으로 청원을 마친다
        assertEquals(JOYFUL, days[27]) // 28일차는 환희로 감사를 시작한다
        assertEquals(GLORIOUS, days[53])
    }

    /** 3일 주기에서는 각 신비가 단계마다 아홉 번씩 돌아온다. */
    @Test
    fun threeDayCycleGivesEachSetNineDaysPerPhase() {
        // given
        val days = mysteries(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY)

        // when & then
        listOf(days.subList(0, 27), days.subList(27, 54)).forEach { phase ->
            assertEquals(mapOf(JOYFUL to 9, SORROWFUL to 9, GLORIOUS to 9), phase.groupingBy { it!! }.eachCount())
        }
    }

    /** 4일 주기는 28일차를 넘어서도 이어진다. */
    @Test
    fun fourDayCycleRunsOnAcrossDay28() {
        // given: 잠정 P2로, 감사 단계에서 주기를 다시 시작하지 않는다.
        val days = mysteries(NovenaKind.FIFTY_FOUR, MysteryCycle.FOUR_DAY)

        // when & then
        assertEquals(listOf(JOYFUL, LUMINOUS, SORROWFUL, GLORIOUS), days.take(4))
        assertEquals(SORROWFUL, days[26])
        assertEquals(GLORIOUS, days[27])
        assertEquals(JOYFUL, days[28])
        assertEquals(LUMINOUS, days[53])
        assertEquals(JOYFUL, NovenaSchedule.mysteryOf(NovenaKind.NINE, MysteryCycle.FOUR_DAY, 9))
        assertEquals(GLORIOUS, NovenaSchedule.mysteryOf(NovenaKind.NINE, MysteryCycle.THREE_DAY, 9))
    }

    /** 주기가 없으면 신비도 없다. */
    @Test
    fun noCycleMeansNoMystery() {
        // when & then
        assertEquals(List(9) { null }, mysteries(NovenaKind.NINE, MysteryCycle.NONE))
    }

    /** 저장 ID는 바뀌지 않고, 알 수 없는 ID는 null이다. */
    @Test
    fun storageIdsAreStableAndUnknownIsNull() {
        // when & then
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

    /** 종류마다 허용하는 주기가 정해져 있다. */
    @Test
    fun cyclesAllowedPerKind() {
        // when & then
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
