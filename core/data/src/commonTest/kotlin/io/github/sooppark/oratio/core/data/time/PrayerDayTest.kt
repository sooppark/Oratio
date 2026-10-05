package io.github.sooppark.oratio.core.data.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class PrayerDayTest {
    private val three = LocalTime(3, 0)

    private fun at(iso: String, boundary: LocalTime = three): LocalDate = PrayerDay.of(LocalDateTime.parse(iso), boundary)

    @Test
    fun beforeTheBoundaryIsTheDayBefore() {
        assertEquals(LocalDate(2026, 10, 2), at("2026-10-03T02:59"))
        assertEquals(LocalDate(2026, 10, 2), at("2026-10-03T02:59:59.999"))
        assertEquals(LocalDate(2026, 10, 2), at("2026-10-03T00:00"))
    }

    @Test
    fun fromTheBoundaryOnIsThatDay() {
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T03:00"))
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T12:00"))
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T23:59:59.999"))
    }

    @Test
    fun yearRollover() {
        assertEquals(LocalDate(2026, 12, 31), at("2027-01-01T02:00"))
        assertEquals(LocalDate(2027, 1, 1), at("2027-01-01T03:00"))
    }

    @Test
    fun leapDay() {
        assertEquals(LocalDate(2028, 2, 29), at("2028-03-01T01:00"))
        assertEquals(LocalDate(2028, 2, 28), at("2028-02-29T02:59"))
        assertEquals(LocalDate(2028, 2, 29), at("2028-02-29T03:00"))
        assertEquals(LocalDate(2027, 2, 28), at("2027-03-01T01:00"))
    }

    @Test
    fun midnightBoundaryMeansTheCalendarDay() {
        val midnight = LocalTime(0, 0)
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T00:00", midnight))
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T23:59", midnight))
    }

    @Test
    fun fiveOClockBoundary() {
        val five = LocalTime(5, 0)
        assertEquals(LocalDate(2026, 10, 2), at("2026-10-03T04:59", five))
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T05:00", five))
    }
}
