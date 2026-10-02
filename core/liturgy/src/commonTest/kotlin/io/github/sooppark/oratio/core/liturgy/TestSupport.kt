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

internal fun assertDay(date: LocalDate, season: LiturgicalSeason, color: LiturgicalColor) {
    assertEquals(LiturgicalDay(date, season, color), LiturgicalCalendar.dayOf(date), "dayOf($date)")
}

internal fun assertDay(iso: String, season: LiturgicalSeason, color: LiturgicalColor) {
    assertDay(date(iso), season, color)
}
