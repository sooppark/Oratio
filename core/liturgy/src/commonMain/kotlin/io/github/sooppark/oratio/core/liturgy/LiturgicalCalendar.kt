package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.RED
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.VIOLET
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.WHITE
import io.github.sooppark.oratio.core.liturgy.internal.YearAnchors
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.next
import kotlinx.datetime.nextOrSame
import kotlinx.datetime.number
import kotlinx.datetime.plus

/**
 * Liturgical calendar of the Catholic Church in Korea (docs/04 §7).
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
    fun ashWednesday(year: Int): LocalDate = easter(year).plusDays(YearAnchors.ASH_WEDNESDAY)

    /** Palm Sunday of the Passion of the Lord (주님 수난 성지 주일), Easter − 7 days. */
    fun palmSunday(year: Int): LocalDate = easter(year).plusDays(YearAnchors.PALM_SUNDAY)

    /** Good Friday (성금요일), Easter − 2 days. */
    fun goodFriday(year: Int): LocalDate = easter(year).plusDays(YearAnchors.GOOD_FRIDAY)

    /** Ascension (주님 승천), transferred to Sunday in Korea: Easter + 42 days. */
    fun ascension(year: Int): LocalDate = easter(year).plusDays(YearAnchors.ASCENSION)

    /** Pentecost (성령 강림 대축일), Easter + 49 days. */
    fun pentecost(year: Int): LocalDate = easter(year).plusDays(YearAnchors.PENTECOST)

    /** Most Holy Trinity (삼위일체 대축일), Easter + 56 days. */
    fun trinity(year: Int): LocalDate = easter(year).plusDays(YearAnchors.TRINITY)

    /** Corpus Christi (성체 성혈 대축일), transferred to Sunday in Korea: Easter + 63 days. */
    fun corpusChristi(year: Int): LocalDate = easter(year).plusDays(YearAnchors.CORPUS_CHRISTI)

    /** Most Sacred Heart of Jesus (예수 성심 대축일), Easter + 68 days. */
    fun sacredHeart(year: Int): LocalDate = easter(year).plusDays(YearAnchors.SACRED_HEART)

    /** First Sunday of Advent (대림 제1주일): the Sunday between November 27 and December 3. */
    fun advent1(year: Int): LocalDate = dateIn(year, month = 11, day = 27).nextOrSame(DayOfWeek.SUNDAY)

    /** Christ the King (그리스도왕 대축일), the last Sunday of Ordinary Time: [advent1] − 7 days. */
    fun christTheKing(year: Int): LocalDate = advent1(year).plusDays(-7)

    /**
     * Holy Family (성가정 축일): the Sunday within the Christmas octave (December 26–31); December 30 when
     * Christmas is a Sunday and the octave has no other Sunday (docs/04 §7-3).
     */
    fun holyFamily(year: Int): LocalDate {
        val christmas = dateIn(year, month = 12, day = 25)
        return if (christmas.dayOfWeek == DayOfWeek.SUNDAY) LocalDate(year, 12, 30) else christmas.next(DayOfWeek.SUNDAY)
    }

    /**
     * Liturgical year of [date] (docs/04 §7-7): it begins on Advent Sunday I and is named after the civil year in
     * which it ends, so dates from [advent1] on carry the next year's number.
     */
    fun liturgicalYear(date: LocalDate): Int = if (date >= advent1(date.year)) date.year + 1 else date.year

    /** What the calendar says about [date] (docs/04 §7-4 to §7-10). */
    fun dayOf(date: LocalDate): LiturgicalDay {
        requireSupported(date.year)
        return resolve(YearAnchors(date.year), date)
    }

    /** Every day of [year], January 1 to December 31, in order: `daysIn(y)[i] == dayOf(January 1 + i)`. */
    fun daysIn(year: Int): List<LiturgicalDay> {
        requireSupported(year)
        val anchors = YearAnchors(year)
        return (LocalDate(year, 1, 1)..LocalDate(year, 12, 31)).map { resolve(anchors, it) }
    }

    private fun resolve(anchors: YearAnchors, date: LocalDate): LiturgicalDay {
        val base = anchors.temporal(date)
        val fromEaster = anchors.daysFromEaster(date)
        val color = if (base.seasonColor == null) triduumColor(fromEaster) else skeletonColor(fromEaster) ?: base.seasonColor
        val liturgicalYear = if (date >= anchors.advent1) date.year + 1 else date.year
        return LiturgicalDay(
            date = date,
            season = base.season,
            color = color,
            seasonColor = base.seasonColor ?: color,
            rank = base.rank,
            temporal = base.day,
            sundayCycle = SundayCycle.entries[(liturgicalYear + 2) % 3],
            weekdayCycle = if (liturgicalYear % 2 == 1) WeekdayCycle.I else WeekdayCycle.II,
            devotionMonth = DevotionMonth.of(date.month.number),
        )
    }

    /** Skeleton day colours of the Easter cycle (docs/04 §7-5). */
    private fun skeletonColor(daysFromEaster: Int): LiturgicalColor? = when (daysFromEaster) {
        YearAnchors.PALM_SUNDAY, YearAnchors.PENTECOST -> RED
        else -> null
    }

    private fun triduumColor(daysFromEaster: Int): LiturgicalColor = when (daysFromEaster) {
        YearAnchors.HOLY_THURSDAY -> WHITE
        YearAnchors.GOOD_FRIDAY -> RED
        else -> HOLY_SATURDAY_COLOR
    }

    /**
     * Holy Saturday has no daytime Mass and docs/04 §7-5 leaves its colour open. Provisional skeleton value:
     * violet, keeping the day sober and counting the white Easter Vigil with Easter Sunday (whole-day rule,
     * docs/04 §7-4). To be reviewed and checked against the CBCK 2026 매일미사.
     */
    private val HOLY_SATURDAY_COLOR = VIOLET

    private fun requireSupported(year: Int) {
        require(year in supportedYears) { "Year $year is outside the supported range $supportedYears" }
    }

    private fun dateIn(year: Int, month: Int, day: Int): LocalDate {
        requireSupported(year)
        return LocalDate(year, month, day)
    }

    private fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
}
