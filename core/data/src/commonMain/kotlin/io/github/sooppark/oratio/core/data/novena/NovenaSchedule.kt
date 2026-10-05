package io.github.sooppark.oratio.core.data.novena

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * 이어 가기 (continue): from now on day [fromDay] falls on [newDate], and every later day follows
 * it one day at a time. [seq] orders the shifts of one novena (later shifts win).
 */
data class NovenaShift(val seq: Int, val fromDay: Int, val newDate: LocalDate)

/**
 * The only date and mystery arithmetic of F3 (docs/02 §8-4, docs/04 §9-2). Pure functions.
 *
 * Day n of a novena that starts on S falls on S + (n − 1) days. A shift moves day `fromDay` and
 * everything after it; the days before keep their dates. Phase and mystery depend on the day
 * number only, never on the date, so a shift keeps the sequence of mysteries.
 */
object NovenaSchedule {

    /** The planned date of every day 1..[length] (index 0 = day 1), with [shifts] applied. */
    fun plannedDates(start: LocalDate, shifts: List<NovenaShift>, length: Int): List<LocalDate> {
        require(length > 0) { "length must be positive: $length" }
        return List(length) { index -> plannedDate(start, shifts, index + 1) }
    }

    /**
     * The planned date of [day] (1-based): start + (day − 1) days, or — when shifts reach it — the
     * date of the latest shift (highest [NovenaShift.seq]) whose `fromDay` ≤ [day], counted on from there.
     */
    fun plannedDate(start: LocalDate, shifts: List<NovenaShift>, day: Int): LocalDate {
        require(day >= 1) { "day must be at least 1: $day" }
        val shift = shifts.filter { it.fromDay <= day }.maxByOrNull { it.seq }
        return if (shift == null) {
            start.plus(day - 1, DateTimeUnit.DAY)
        } else {
            shift.newDate.plus(day - shift.fromDay, DateTimeUnit.DAY)
        }
    }

    /**
     * The day whose planned date is [date], or null: before the start, after the end, or a date a
     * shift left behind. [plannedDates] must be strictly increasing (they are, by construction).
     */
    fun dayOn(plannedDates: List<LocalDate>, date: LocalDate): Int? {
        val index = plannedDates.binarySearch(date)
        return if (index >= 0) index + 1 else null
    }

    /** 청원 or 감사 for [day]; null for a novena without phases. */
    fun phaseOf(kind: NovenaKind, day: Int): NovenaPhase? = kind.phaseLength?.let { petitionDays ->
        if (day <= petitionDays) NovenaPhase.PETITION else NovenaPhase.THANKSGIVING
    }

    /**
     * The set of mysteries of [day], or null for [MysteryCycle.NONE].
     *
     * PROVISIONAL (P1–P3, to be confirmed by the spiritual director): day 1 is the cycle's first set
     * whatever the weekday, and the cycle runs on across the 27/28 boundary. The alternative —
     * restarting at day 28 — would be one line here: position = day − phaseLength − 1 after the
     * boundary. [kind] is a parameter for that reason.
     */
    @Suppress("UNUSED_PARAMETER")
    fun mysteryOf(kind: NovenaKind, cycle: MysteryCycle, day: Int): RosaryMystery? {
        if (cycle.sets.isEmpty()) return null
        return cycle.sets[(day - 1) % cycle.sets.size]
    }

    /** Import: the start date that makes [prayerDay] day [todayDay]. */
    fun startForToday(prayerDay: LocalDate, todayDay: Int): LocalDate = prayerDay.minus(todayDay - 1, DateTimeUnit.DAY)

    /** Import: the day number [prayerDay] has in a novena that started on [start] (1 on the start date). */
    fun dayNumber(start: LocalDate, prayerDay: LocalDate): Int = start.daysUntil(prayerDay) + 1

    /**
     * Import by start date (month and day only): the latest such date on or before [prayerDay].
     * Within the 53 days an import can reach back, month and day identify the date uniquely, so
     * the year is never asked. Null when no such date exists in this or the previous year
     * (e.g. 13월, or 2월 29일 when neither year is a leap year).
     */
    fun latestOnOrBefore(prayerDay: LocalDate, month: Int, dayOfMonth: Int): LocalDate? =
        listOf(prayerDay.year, prayerDay.year - 1)
            .firstNotNullOfOrNull { year -> LocalDate.orNull(year, month, dayOfMonth)?.takeIf { it <= prayerDay } }
}
