package io.github.sooppark.oratio.core.data.novena

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.jvm.JvmInline
import kotlin.time.Instant

/**
 * The intention memo of a novena (지향 메모). Stored on the device only and never sent anywhere
 * (docs/02 §8-4, docs/04 §6-3): [toString] hides the text so it cannot leak into logs.
 */
@JvmInline
value class Intention(val text: String) {
    override fun toString(): String = "Intention(…)"
}

/**
 * One prayed day.
 *
 * @property prayedOn the prayer day it was prayed: the planned date for [RecordKind.ON_DAY], the
 *   later prayer day of a [RecordKind.MAKEUP].
 */
data class NovenaDayRecord(val day: Int, val kind: RecordKind, val prayedOn: LocalDate, val checkedAt: Instant)

/**
 * The trailing days planned before the prayer day that have no record and were not set aside by
 * 보충하기 — what the "기록이 없는 날" prompt offers to 보충하기 or 이어 가기 (docs/02 §8-4).
 *
 * @property canContinue whether 이어 가기 is possible: no day after today's has a record (true
 *   unless the data was changed behind the rules' back). A record on today's own day does not
 *   block it: 이어 가기 moves that record to the run's first day (review S1).
 * @property endDateIfContinued the last day's date after 이어 가기.
 */
data class MissedRun(val days: IntRange, val canContinue: Boolean, val endDateIfContinued: LocalDate)

/**
 * A 54-day or 9-day novena with its whole history. Immutable; everything else is derived.
 *
 * Every function that takes a `prayerDay` wants the prayer day **shown on screen** (03:00 rule,
 * docs/02 §8-4), never "now".
 *
 * @property startDate day 1 before any shift.
 * @property importedThrough days 1..importedThrough were prayed elsewhere (가져옴); 0 = none.
 * @property reminderTime F5 hook (no UI in F3); null = no reminder.
 * @property missedAcknowledgedThrough 보충하기 was chosen for days up to this one: they are not asked about again.
 * @property shifts 이어 가기 events, in [NovenaShift.seq] order.
 * @property records by day number.
 */
data class Novena(
    val id: Long,
    val kind: NovenaKind,
    val startDate: LocalDate,
    val cycle: MysteryCycle,
    val importedThrough: Int,
    val intention: Intention?,
    val reminderTime: LocalTime?,
    val missedAcknowledgedThrough: Int,
    val archived: Boolean,
    val createdAt: Instant,
    val shifts: List<NovenaShift>,
    val records: Map<Int, NovenaDayRecord>,
) {
    val length: Int get() = kind.length

    /** Planned date of every day (index 0 = day 1); strictly increasing. */
    val plannedDates: List<LocalDate> = NovenaSchedule.plannedDates(startDate, shifts, kind.length)

    /** The planned date of the last day. */
    val endDate: LocalDate get() = plannedDates.last()

    fun plannedDate(day: Int): LocalDate = plannedDates[day - 1]

    /** The day planned on [prayerDay], or null (before the start, after the end, or a date a shift left behind). */
    fun dayOn(prayerDay: LocalDate): Int? = NovenaSchedule.dayOn(plannedDates, prayerDay)

    fun phase(day: Int): NovenaPhase? = NovenaSchedule.phaseOf(kind, day)

    fun mystery(day: Int): RosaryMystery? = NovenaSchedule.mysteryOf(kind, cycle, day)

    fun status(day: Int, prayerDay: LocalDate): NovenaDayStatus {
        val planned = plannedDate(day)
        return when {
            day <= importedThrough -> NovenaDayStatus.IMPORTED
            records[day]?.kind == RecordKind.ON_DAY -> NovenaDayStatus.DONE
            records[day]?.kind == RecordKind.MAKEUP -> NovenaDayStatus.MADE_UP
            planned < prayerDay -> NovenaDayStatus.MISSED
            planned == prayerDay -> NovenaDayStatus.TODAY
            else -> NovenaDayStatus.UPCOMING
        }
    }

    /**
     * The days to ask about on [prayerDay], or null. Only the **trailing** run counts: walking back
     * from the last day planned before [prayerDay] while days are unrecorded (and not imported),
     * minus the days 보충하기 already set aside. Earlier gaps stay 미완료 and can be filled any time.
     */
    fun missedRun(prayerDay: LocalDate): MissedRun? {
        val last = (length downTo 1).firstOrNull { plannedDate(it) < prayerDay } ?: return null
        var first = last + 1
        while (first - 1 >= 1 && first - 1 > importedThrough && (first - 1) !in records) first--
        val from = maxOf(first, missedAcknowledgedThrough + 1)
        if (from > last) return null
        val today = dayOn(prayerDay)
        val canContinue = records.values.none { record ->
            record.day >= from && !(record.day == today && record.kind == RecordKind.ON_DAY && record.prayedOn == prayerDay)
        }
        return MissedRun(
            days = from..last,
            canContinue = canContinue,
            endDateIfContinued = prayerDay.plus(length - from, DateTimeUnit.DAY),
        )
    }

    /**
     * Shown under 진행 중 and occupies one of the [NovenaLimits.MAX_ACTIVE] slots: not archived and
     * either not over yet or ended with a trailing run still unanswered (the user may still 이어 가기).
     */
    fun isActive(prayerDay: LocalDate): Boolean = !archived && (endDate >= prayerDay || missedRun(prayerDay) != null)

    /** Number of days per status on [prayerDay] (statuses with no day are absent). */
    fun counts(prayerDay: LocalDate): Map<NovenaDayStatus, Int> = (1..length).groupingBy { status(it, prayerDay) }.eachCount()

    /** Days prayed so far: 완료 + 보충 + 가져옴. */
    fun prayedDays(): Int = importedThrough + records.keys.count { it > importedThrough }
}
