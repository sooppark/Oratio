package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.LocalDate

/**
 * Liturgical calendar of the Catholic Church in Korea — skeleton scope (docs/04 §7).
 *
 * Pure and deterministic: no clock, time zone or platform access. Callers pass the civil date.
 * Every function throws [IllegalArgumentException] for a year outside [supportedYears].
 */
object LiturgicalCalendar {

    /** Years accepted by every function: the Gregorian range of the Meeus/Jones/Butcher computus. */
    val supportedYears: IntRange = 1583..4099

    /** Easter Sunday (부활 대축일), Gregorian computus of Meeus/Jones/Butcher (docs/04 §7-2). */
    fun easter(year: Int): LocalDate = TODO("red phase")

    /** Epiphany (주님 공현), kept on the Sunday between January 2 and 8 in Korea. */
    fun epiphany(year: Int): LocalDate = TODO("red phase")

    /** Baptism of the Lord (주님 세례): the Sunday after [epiphany], or Monday when Epiphany is January 7 or 8. */
    fun baptism(year: Int): LocalDate = TODO("red phase")

    /** Ash Wednesday (재의 수요일), Easter − 46 days. */
    fun ashWednesday(year: Int): LocalDate = TODO("red phase")

    /** Palm Sunday of the Passion of the Lord (주님 수난 성지 주일), Easter − 7 days. */
    fun palmSunday(year: Int): LocalDate = TODO("red phase")

    /** Good Friday (성금요일), Easter − 2 days. */
    fun goodFriday(year: Int): LocalDate = TODO("red phase")

    /** Ascension (주님 승천), transferred to Sunday in Korea: Easter + 42 days. */
    fun ascension(year: Int): LocalDate = TODO("red phase")

    /** Pentecost (성령 강림 대축일), Easter + 49 days. */
    fun pentecost(year: Int): LocalDate = TODO("red phase")

    /** Corpus Christi (성체 성혈 대축일), transferred to Sunday in Korea: Easter + 63 days. */
    fun corpusChristi(year: Int): LocalDate = TODO("red phase")

    /** First Sunday of Advent (대림 제1주일): the Sunday between November 27 and December 3. */
    fun advent1(year: Int): LocalDate = TODO("red phase")

    /** Season and colour of [date] (docs/04 §7-4, §7-5). */
    fun dayOf(date: LocalDate): LiturgicalDay = TODO("red phase")
}
