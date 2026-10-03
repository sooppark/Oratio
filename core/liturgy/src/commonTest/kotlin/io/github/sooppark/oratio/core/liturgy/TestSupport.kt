package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.assertEquals

/** ISO-8601 date literal, e.g. `date("2026-04-05")`. */
internal fun date(iso: String): LocalDate = LocalDate.parse(iso)

internal fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)

internal fun LocalDate.minusDays(days: Int): LocalDate = minus(days, DateTimeUnit.DAY)

/** Every date of [year], January 1 to December 31. */
internal fun daysOf(year: Int): Iterable<LocalDate> = LocalDate(year, 1, 1)..LocalDate(year, 12, 31)

/**
 * Checks the season and the day's colour (header colour) of [date]. Only these two properties: the day carries
 * more (rank, celebration, cycles, …), which the dedicated tests check.
 */
internal fun assertDay(date: LocalDate, season: LiturgicalSeason, color: LiturgicalColor) {
    val day = LiturgicalCalendar.dayOf(date)
    assertEquals(date, day.date, "dayOf($date).date")
    assertEquals(season to color, day.season to day.color, "dayOf($date): (season, color)")
}

internal fun assertDay(iso: String, season: LiturgicalSeason, color: LiturgicalColor) {
    assertDay(date(iso), season, color)
}
