package io.github.sooppark.oratio.core.data.rosary

import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 요일별 묵주기도 신비와 저장 ID를 검증한다. */
class RosaryMysteryTest {
    /** 요일마다 정해진 신비가 있다. */
    @Test
    fun eachWeekdayHasItsSet() {
        // given
        val expected = mapOf(
            DayOfWeek.MONDAY to RosaryMystery.JOYFUL,
            DayOfWeek.TUESDAY to RosaryMystery.SORROWFUL,
            DayOfWeek.WEDNESDAY to RosaryMystery.GLORIOUS,
            DayOfWeek.THURSDAY to RosaryMystery.LUMINOUS,
            DayOfWeek.FRIDAY to RosaryMystery.SORROWFUL,
            DayOfWeek.SATURDAY to RosaryMystery.JOYFUL,
            DayOfWeek.SUNDAY to RosaryMystery.GLORIOUS,
        )

        // when & then
        assertEquals(DayOfWeek.entries.toSet(), expected.keys)
        expected.forEach { (day, set) -> assertEquals(set, RosaryMystery.forWeekday(day), "$day") }
    }

    /** 저장 ID는 왕복하고 서로 겹치지 않는다. */
    @Test
    fun storageIdsRoundTripAndAreUnique() {
        // when & then
        RosaryMystery.entries.forEach { assertEquals(it, RosaryMystery.fromStorageId(it.storageId)) }
        assertEquals(RosaryMystery.entries.size, RosaryMystery.entries.map { it.storageId }.toSet().size)
    }

    /** 알 수 없는 ID는 null이다. */
    @Test
    fun anUnknownIdIsNull() {
        // when & then
        assertNull(RosaryMystery.fromStorageId("sorrowful-v2"))
        assertNull(RosaryMystery.fromStorageId(""))
    }
}
