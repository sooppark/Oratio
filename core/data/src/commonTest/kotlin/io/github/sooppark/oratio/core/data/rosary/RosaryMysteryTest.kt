package io.github.sooppark.oratio.core.data.rosary

import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RosaryMysteryTest {
    @Test
    fun eachWeekdayHasItsSet() {
        val expected = mapOf(
            DayOfWeek.MONDAY to RosaryMystery.JOYFUL,
            DayOfWeek.TUESDAY to RosaryMystery.SORROWFUL,
            DayOfWeek.WEDNESDAY to RosaryMystery.GLORIOUS,
            DayOfWeek.THURSDAY to RosaryMystery.LUMINOUS,
            DayOfWeek.FRIDAY to RosaryMystery.SORROWFUL,
            DayOfWeek.SATURDAY to RosaryMystery.JOYFUL,
            DayOfWeek.SUNDAY to RosaryMystery.GLORIOUS,
        )
        assertEquals(DayOfWeek.entries.toSet(), expected.keys)
        expected.forEach { (day, set) -> assertEquals(set, RosaryMystery.forWeekday(day), "$day") }
    }

    @Test
    fun storageIdsRoundTripAndAreUnique() {
        RosaryMystery.entries.forEach { assertEquals(it, RosaryMystery.fromStorageId(it.storageId)) }
        assertEquals(RosaryMystery.entries.size, RosaryMystery.entries.map { it.storageId }.toSet().size)
    }

    @Test
    fun anUnknownIdIsNull() {
        assertNull(RosaryMystery.fromStorageId("sorrowful-v2"))
        assertNull(RosaryMystery.fromStorageId(""))
    }
}
