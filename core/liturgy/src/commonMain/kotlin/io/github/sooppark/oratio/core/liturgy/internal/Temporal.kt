package io.github.sooppark.oratio.core.liturgy.internal

import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason
import io.github.sooppark.oratio.core.liturgy.TemporalDay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

/** Movable anchors of one civil year, computed once (docs/04 §7-3). Day arithmetic runs on epoch days. */
internal class YearAnchors(val year: Int) {
    val easter: LocalDate = LiturgicalCalendar.easter(year)
    val epiphany: LocalDate = LiturgicalCalendar.epiphany(year)
    val baptism: LocalDate = LiturgicalCalendar.baptism(year)
    val advent1: LocalDate = LiturgicalCalendar.advent1(year)
    val ashWednesday: LocalDate = easter.plusDays(ASH_WEDNESDAY)
    val palmSunday: LocalDate = easter.plusDays(PALM_SUNDAY)

    private val easterDay = easter.toEpochDays()
    private val epiphanyDay = epiphany.toEpochDays()
    private val baptismDay = baptism.toEpochDays()
    private val advent1Day = advent1.toEpochDays()
    private val christmasDay = LocalDate(year, 12, 25).toEpochDays()

    /** Sunday from which Ordinary Time weeks are counted in January–February (docs/04 §7-6 B'). */
    private val ordinaryWeekBaseDay: Long = baptismDay - baptism.dayOfWeek.isoDayNumber % 7
    private val lentSunday1Day: Long = easterDay + ASH_WEDNESDAY + 4

    fun daysFromEaster(date: LocalDate): Int = (date.toEpochDays() - easterDay).toInt()

    /** docs/04 §7-4, whole days. January dates up to the Baptism close the Christmas season begun the year before. */
    fun season(date: LocalDate): LiturgicalSeason = season(date.toEpochDays())

    private fun season(day: Long): LiturgicalSeason {
        val fromEaster = day - easterDay
        return when {
            day <= baptismDay -> LiturgicalSeason.CHRISTMAS
            fromEaster < ASH_WEDNESDAY -> LiturgicalSeason.ORDINARY
            fromEaster < HOLY_THURSDAY -> LiturgicalSeason.LENT
            fromEaster < 0 -> LiturgicalSeason.TRIDUUM
            fromEaster <= PENTECOST -> LiturgicalSeason.EASTER
            day < advent1Day -> LiturgicalSeason.ORDINARY
            day < christmasDay -> LiturgicalSeason.ADVENT
            else -> LiturgicalSeason.CHRISTMAS
        }
    }

    /** The temporal-cycle side of [date]: season, day, base rank and season colour, before any celebration. */
    fun temporal(date: LocalDate): TemporalBase {
        val epochDay = date.toEpochDays()
        val fromEaster = (epochDay - easterDay).toInt()
        val season = season(epochDay)
        val dow = date.dayOfWeek
        val sunday = dow == DayOfWeek.SUNDAY
        val day: TemporalDay
        val rank: LiturgicalRank
        when (season) {
            LiturgicalSeason.CHRISTMAS -> if (date.month == Month.DECEMBER || date.day == 1) {
                day = TemporalDay.ChristmasOctave(if (date.month == Month.DECEMBER) date.day - 24 else 8, dow)
                rank = if (sunday) LiturgicalRank.SUNDAY else LiturgicalRank.PRIVILEGED_WEEKDAY
            } else {
                day = TemporalDay.ChristmasTime(date.day, afterEpiphany = epochDay > epiphanyDay, dayOfWeek = dow)
                rank = if (sunday) LiturgicalRank.SUNDAY else LiturgicalRank.WEEKDAY
            }
            LiturgicalSeason.ORDINARY -> {
                day = TemporalDay.Ordinary(ordinaryWeek(epochDay, fromEaster, dow), dow)
                rank = if (sunday) LiturgicalRank.SUNDAY else LiturgicalRank.WEEKDAY
            }
            LiturgicalSeason.LENT -> if (fromEaster < PALM_SUNDAY) {
                day = TemporalDay.Lent(if (epochDay < lentSunday1Day) 0 else ((epochDay - lentSunday1Day) / 7 + 1).toInt(), dow)
                rank = if (sunday || fromEaster == ASH_WEDNESDAY) LiturgicalRank.PRINCIPAL else LiturgicalRank.PRIVILEGED_WEEKDAY
            } else {
                day = TemporalDay.HolyWeek(dow)
                rank = LiturgicalRank.PRINCIPAL
            }
            LiturgicalSeason.TRIDUUM -> {
                day = TemporalDay.HolyWeek(dow)
                rank = LiturgicalRank.TRIDUUM
            }
            LiturgicalSeason.EASTER -> if (fromEaster < 7) {
                day = TemporalDay.EasterOctave(dow)
                rank = if (fromEaster == 0) LiturgicalRank.TRIDUUM else LiturgicalRank.PRINCIPAL
            } else {
                day = TemporalDay.Easter(fromEaster / 7 + 1, dow)
                rank = if (sunday) LiturgicalRank.PRINCIPAL else LiturgicalRank.WEEKDAY
            }
            LiturgicalSeason.ADVENT -> {
                val privileged = !sunday && date.month == Month.DECEMBER && date.day >= 17
                day = TemporalDay.Advent(((epochDay - advent1Day) / 7 + 1).toInt(), dow, decemberDay = if (privileged) date.day else null)
                rank = when {
                    sunday -> LiturgicalRank.PRINCIPAL
                    privileged -> LiturgicalRank.PRIVILEGED_WEEKDAY
                    else -> LiturgicalRank.WEEKDAY
                }
            }
        }
        return TemporalBase(season, day, rank, seasonColor(season))
    }

    /** docs/04 §7-6. Part 1 counts from the Baptism Sunday; part 2 counts back from Advent so that it ends at 34. */
    private fun ordinaryWeek(epochDay: Long, fromEaster: Int, dow: DayOfWeek): Int =
        if (fromEaster < 0) {
            ((epochDay - ordinaryWeekBaseDay) / 7 + 1).toInt()
        } else {
            val sunday = epochDay - dow.isoDayNumber % 7
            (35 - (advent1Day - sunday) / 7).toInt()
        }

    private fun seasonColor(season: LiturgicalSeason): LiturgicalColor? = when (season) {
        LiturgicalSeason.ADVENT, LiturgicalSeason.LENT -> LiturgicalColor.VIOLET
        LiturgicalSeason.CHRISTMAS, LiturgicalSeason.EASTER -> LiturgicalColor.WHITE
        LiturgicalSeason.ORDINARY -> LiturgicalColor.GREEN
        LiturgicalSeason.TRIDUUM -> null // no season colour of its own: the day's colour (docs/04 §7-5)
    }

    internal companion object {
        // Offsets from Easter Sunday, in days (docs/04 §7-3).
        const val ASH_WEDNESDAY = -46
        const val PALM_SUNDAY = -7
        const val HOLY_THURSDAY = -3
        const val GOOD_FRIDAY = -2
        const val HOLY_SATURDAY = -1
        const val ASCENSION = 42
        const val PENTECOST = 49
        const val MARY_MOTHER_OF_THE_CHURCH = 50
        const val TRINITY = 56
        const val CORPUS_CHRISTI = 63
        const val SACRED_HEART = 68
        const val IMMACULATE_HEART = 69
    }
}

/**
 * The temporal cycle's view of a date. [seasonColor] is null in the Triduum, whose days take their own colour.
 * [rank] is the day's own level (1, 2, 6, 9 or 13) before any celebration is considered.
 */
internal data class TemporalBase(
    val season: LiturgicalSeason,
    val day: TemporalDay,
    val rank: LiturgicalRank,
    val seasonColor: LiturgicalColor?,
)

internal fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
