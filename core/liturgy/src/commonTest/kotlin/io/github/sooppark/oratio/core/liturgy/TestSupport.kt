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

/** Checks the season and the season colour of [date], whatever celebration the day carries. */
internal fun assertSeason(date: LocalDate, season: LiturgicalSeason, seasonColor: LiturgicalColor) {
    val day = LiturgicalCalendar.dayOf(date)
    assertEquals(season to seasonColor, day.season to day.seasonColor, "dayOf($date): (season, seasonColor)")
}

internal fun day(iso: String): LiturgicalDay = LiturgicalCalendar.dayOf(date(iso))

/** Checks the celebration kept on [iso] (null: none, the temporal day is kept) and, when moved, where it came from. */
internal fun assertCelebration(iso: String, expected: CelebrationId?, transferredFrom: String? = null) {
    val celebration = day(iso).celebration
    assertEquals(expected, celebration?.id, "celebration on $iso")
    assertEquals(transferredFrom?.let(::date), celebration?.transferredFrom, "transferredFrom of $expected on $iso")
}

/** The theme rule shared uses (design §0, docs/03 §3-3): feasts and above own the theme, others keep the season colour. */
internal fun LiturgicalDay.themeColor(): LiturgicalColor = if (rank.isFeastOrHigher) color else seasonColor

/** Assertion for hot sweep loops: the message is only built on failure (eager messages dominate native test time). */
internal inline fun check(condition: Boolean, message: () -> String) {
    if (!condition) kotlin.test.fail(message())
}

internal inline fun <T> checkEquals(expected: T, actual: T, message: () -> String) {
    if (expected != actual) kotlin.test.fail("${message()} — expected <$expected>, actual <$actual>")
}
