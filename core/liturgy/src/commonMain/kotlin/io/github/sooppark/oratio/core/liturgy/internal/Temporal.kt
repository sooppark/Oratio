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

/** 한 달력 연도의 이동 기준일. 한 번만 계산한다(docs/04 §7-3). 날짜 계산은 epoch day로 한다. */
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

    /** 1~2월에 연중 주간을 세기 시작하는 주일(docs/04 §7-6 B'). */
    private val ordinaryWeekBaseDay: Long = baptismDay - baptism.dayOfWeek.isoDayNumber % 7
    private val lentSunday1Day: Long = easterDay + ASH_WEDNESDAY + 4

    fun daysFromEaster(date: LocalDate): Int = (date.toEpochDays() - easterDay).toInt()

    /** docs/04 §7-4, 하루 전체 기준. 주님 세례까지의 1월 날짜는 전해에 시작한 성탄 시기를 마무리한다. */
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

    /** [date]의 시간 전례 쪽 모습: 전례일을 고려하기 전의 시기, 날, 기본 순위, 시기 색. */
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

    /** docs/04 §7-6. 1부는 주님 세례 주일부터 세고, 2부는 대림에서 거꾸로 세어 34주간으로 끝나게 한다. */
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
        LiturgicalSeason.TRIDUUM -> null // 고유한 시기 색이 없다: 그날의 색을 쓴다(docs/04 §7-5)
    }

    internal companion object {
        // 부활 주일로부터의 일수 차이(docs/04 §7-3).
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
 * 시간 전례가 본 한 날짜. 성삼일은 날마다 자기 색을 가지므로 [seasonColor]가 null이다.
 * [rank]는 전례일을 고려하기 전, 그날 자체의 단계(1, 2, 6, 9, 13)다.
 */
internal data class TemporalBase(
    val season: LiturgicalSeason,
    val day: TemporalDay,
    val rank: LiturgicalRank,
    val seasonColor: LiturgicalColor?,
)

internal fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
