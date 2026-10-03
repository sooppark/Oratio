package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.GREEN
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.RED
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.VIOLET
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.WHITE
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.ADVENT
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.CHRISTMAS
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.EASTER
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.LENT
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.ORDINARY
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.TRIDUUM
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.next
import kotlinx.datetime.nextOrSame
import kotlinx.datetime.plus

/**
 * Liturgical calendar of the Catholic Church in Korea — skeleton scope (docs/04 §7).
 *
 * Pure and deterministic: no clock, time zone or platform access. Callers pass the civil date.
 * Current Korean rules (Epiphany, Ascension and Corpus Christi on Sundays) are applied to every year.
 * Every function throws [IllegalArgumentException] for a year outside [supportedYears].
 */
object LiturgicalCalendar {

    /**
     * Years accepted by every function. The lower bound 1583 is the first full Gregorian year. The upper
     * bound 4099 is a deliberate, conservative cap, not a limit of the computus: Meeus/Jones/Butcher holds
     * for every Gregorian year from 1583 on. Widening the range is an API change, so it needs a test update.
     */
    val supportedYears: IntRange = 1583..4099

    /** Easter Sunday (부활 대축일), Gregorian computus of Meeus/Jones/Butcher (docs/04 §7-2). */
    fun easter(year: Int): LocalDate {
        requireSupported(year)
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = (h + l - 7 * m + 114) % 31 + 1
        return LocalDate(year, month, day)
    }

    /** Epiphany (주님 공현), kept on the Sunday between January 2 and 8 in Korea. */
    fun epiphany(year: Int): LocalDate = dateIn(year, month = 1, day = 2).nextOrSame(DayOfWeek.SUNDAY)

    /** Baptism of the Lord (주님 세례): the Sunday after [epiphany], or Monday when Epiphany is January 7 or 8. */
    fun baptism(year: Int): LocalDate {
        val epiphany = epiphany(year)
        return if (epiphany.day >= 7) epiphany.plusDays(1) else epiphany.next(DayOfWeek.SUNDAY)
    }

    /** Ash Wednesday (재의 수요일), Easter − 46 days. */
    fun ashWednesday(year: Int): LocalDate = easter(year).plusDays(ASH_WEDNESDAY)

    /** Palm Sunday of the Passion of the Lord (주님 수난 성지 주일), Easter − 7 days. */
    fun palmSunday(year: Int): LocalDate = easter(year).plusDays(PALM_SUNDAY)

    /** Good Friday (성금요일), Easter − 2 days. */
    fun goodFriday(year: Int): LocalDate = easter(year).plusDays(GOOD_FRIDAY)

    /** Ascension (주님 승천), transferred to Sunday in Korea: Easter + 42 days. */
    fun ascension(year: Int): LocalDate = easter(year).plusDays(ASCENSION)

    /** Pentecost (성령 강림 대축일), Easter + 49 days. */
    fun pentecost(year: Int): LocalDate = easter(year).plusDays(PENTECOST)

    /** Corpus Christi (성체 성혈 대축일), transferred to Sunday in Korea: Easter + 63 days. */
    fun corpusChristi(year: Int): LocalDate = easter(year).plusDays(CORPUS_CHRISTI)

    /** First Sunday of Advent (대림 제1주일): the Sunday between November 27 and December 3. */
    fun advent1(year: Int): LocalDate = dateIn(year, month = 11, day = 27).nextOrSame(DayOfWeek.SUNDAY)

    /** Season and colour of [date] (docs/04 §7-4, §7-5). */
    fun dayOf(date: LocalDate): LiturgicalDay {
        val daysFromEaster = easter(date.year).daysUntil(date)
        val season = seasonOf(date, daysFromEaster)
        val color = colorOf(season, daysFromEaster)
        return LiturgicalDay(date, season, color, seasonColor = if (season == TRIDUUM) color else seasonColorOf(season))
    }

    /** Every day of [year], January 1 to December 31, in order: `daysIn(y)[i] == dayOf(January 1 + i)`. */
    fun daysIn(year: Int): List<LiturgicalDay> {
        requireSupported(year)
        return (LocalDate(year, 1, 1)..LocalDate(year, 12, 31)).map(::dayOf)
    }

    private fun seasonColorOf(season: LiturgicalSeason): LiturgicalColor = when (season) {
        ADVENT, LENT -> VIOLET
        CHRISTMAS, EASTER -> WHITE
        ORDINARY -> GREEN
        TRIDUUM -> error("The Triduum has no season colour of its own")
    }

    /** docs/04 §7-4, whole days. January dates up to the Baptism close the Christmas season begun the year before. */
    private fun seasonOf(date: LocalDate, daysFromEaster: Int): LiturgicalSeason = when {
        date <= baptism(date.year) -> CHRISTMAS
        daysFromEaster < ASH_WEDNESDAY -> ORDINARY
        daysFromEaster < HOLY_THURSDAY -> LENT
        daysFromEaster < 0 -> TRIDUUM
        daysFromEaster <= PENTECOST -> EASTER
        date < advent1(date.year) -> ORDINARY
        date < LocalDate(date.year, 12, 25) -> ADVENT
        else -> CHRISTMAS
    }

    /** docs/04 §7-5: the season's colour, except on the days of the Easter cycle that carry their own. */
    private fun colorOf(season: LiturgicalSeason, daysFromEaster: Int): LiturgicalColor = when (season) {
        ADVENT -> VIOLET
        CHRISTMAS -> WHITE
        ORDINARY -> GREEN
        LENT -> if (daysFromEaster == PALM_SUNDAY) RED else VIOLET
        TRIDUUM -> when (daysFromEaster) {
            HOLY_THURSDAY -> WHITE
            GOOD_FRIDAY -> RED
            else -> HOLY_SATURDAY_COLOR
        }
        EASTER -> if (daysFromEaster == PENTECOST) RED else WHITE
    }

    /**
     * Holy Saturday has no daytime Mass and docs/04 §7-5 leaves its colour open. Provisional skeleton value:
     * violet, keeping the day sober and counting the white Easter Vigil with Easter Sunday (whole-day rule,
     * docs/04 §7-4). To be reviewed and checked against the CBCK 2026 매일미사.
     */
    private val HOLY_SATURDAY_COLOR = VIOLET

    // Offsets from Easter Sunday, in days (docs/04 §7-3).
    private const val ASH_WEDNESDAY = -46
    private const val PALM_SUNDAY = -7
    private const val HOLY_THURSDAY = -3
    private const val GOOD_FRIDAY = -2
    private const val ASCENSION = 42
    private const val PENTECOST = 49
    private const val CORPUS_CHRISTI = 63

    private fun requireSupported(year: Int) {
        require(year in supportedYears) { "Year $year is outside the supported range $supportedYears" }
    }

    private fun dateIn(year: Int, month: Int, day: Int): LocalDate {
        requireSupported(year)
        return LocalDate(year, month, day)
    }

    private fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
}
