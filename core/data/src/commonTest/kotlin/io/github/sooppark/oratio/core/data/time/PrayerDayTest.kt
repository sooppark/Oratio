package io.github.sooppark.oratio.core.data.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** 기도일 경계(기본 03:00)가 날짜를 어떻게 정하는지 검증한다. */
class PrayerDayTest {
    private val three = LocalTime(3, 0)

    private fun at(iso: String, boundary: LocalTime = three): LocalDate = PrayerDay.of(LocalDateTime.parse(iso), boundary)

    /** 경계 전이면 전날이다. */
    @Test
    fun beforeTheBoundaryIsTheDayBefore() {
        // when & then
        assertEquals(LocalDate(2026, 10, 2), at("2026-10-03T02:59"))
        assertEquals(LocalDate(2026, 10, 2), at("2026-10-03T02:59:59.999"))
        assertEquals(LocalDate(2026, 10, 2), at("2026-10-03T00:00"))
    }

    /** 경계부터는 그날이다. */
    @Test
    fun fromTheBoundaryOnIsThatDay() {
        // when & then
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T03:00"))
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T12:00"))
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T23:59:59.999"))
    }

    /** 해가 바뀔 때도 맞는다. */
    @Test
    fun yearRollover() {
        // when & then
        assertEquals(LocalDate(2026, 12, 31), at("2027-01-01T02:00"))
        assertEquals(LocalDate(2027, 1, 1), at("2027-01-01T03:00"))
    }

    /** 윤일에도 맞는다. */
    @Test
    fun leapDay() {
        // when & then
        assertEquals(LocalDate(2028, 2, 29), at("2028-03-01T01:00"))
        assertEquals(LocalDate(2028, 2, 28), at("2028-02-29T02:59"))
        assertEquals(LocalDate(2028, 2, 29), at("2028-02-29T03:00"))
        assertEquals(LocalDate(2027, 2, 28), at("2027-03-01T01:00"))
    }

    /** 경계가 자정이면 달력 날짜와 같다. */
    @Test
    fun midnightBoundaryMeansTheCalendarDay() {
        // given
        val midnight = LocalTime(0, 0)

        // when & then
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T00:00", midnight))
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T23:59", midnight))
    }

    /** 경계가 05:00이어도 맞는다. */
    @Test
    fun fiveOClockBoundary() {
        // given
        val five = LocalTime(5, 0)

        // when & then
        assertEquals(LocalDate(2026, 10, 2), at("2026-10-03T04:59", five))
        assertEquals(LocalDate(2026, 10, 3), at("2026-10-03T05:00", five))
    }
}
