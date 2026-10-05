package io.github.sooppark.oratio.core.data.time

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus

/**
 * Prayer day rule (docs/04 §6-2): a prayer prayed before the boundary (default 03:00) belongs to
 * the previous day.
 */
object PrayerDay {
    /**
     * The prayer day of the local wall-clock [dateTime]. Compares local times — it does not
     * subtract hours from an instant — so DST shifts never move a prayer to the wrong day:
     * 02:59 → the day before, 03:00 → that day (boundary 03:00).
     */
    fun of(dateTime: LocalDateTime, boundary: LocalTime): LocalDate =
        if (dateTime.time < boundary) dateTime.date.minus(ONE_DAY) else dateTime.date

    private val ONE_DAY = DatePeriod(days = 1)
}
