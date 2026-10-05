package io.github.sooppark.oratio.core.data.novena

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * What the user asks to start.
 *
 * @property todayDay the day number the shown prayer day gets: 1 for a new novena, 2..length when
 *   bringing in a novena already prayed elsewhere (days before it become 가져옴).
 */
data class NovenaDraft(
    val kind: NovenaKind,
    val cycle: MysteryCycle,
    val todayDay: Int = 1,
    val intention: String? = null,
)

/** Why a [NovenaDraft] cannot be started. */
enum class DraftProblem {
    /** [NovenaDraft.todayDay] is outside 1..length. */
    DAY_OUT_OF_RANGE,

    /** The cycle is not one of the kind's [NovenaKind.allowedCycles]. */
    CYCLE_NOT_ALLOWED,
}

/**
 * 이어 가기 as a write: insert [shift]; if today's day was already ticked, move that record from
 * day [movedFrom] to the shift's first day (review S1), so ticking today never takes 이어 가기 away.
 */
data class ContinuePlan(val shift: NovenaShift, val movedFrom: Int?)

/**
 * Every write of F3, decided by pure functions. The Room repository and the in-memory test fake
 * both ask these, so the rules are tested once (NovenaRulesTest, NovenaInvariantsTest).
 */
object NovenaRules {
    /** Longest intention memo kept (characters). */
    const val INTENTION_MAX_CHARS: Int = 500

    fun validate(draft: NovenaDraft): DraftProblem? = when {
        draft.todayDay !in 1..draft.kind.length -> DraftProblem.DAY_OUT_OF_RANGE
        draft.cycle !in draft.kind.allowedCycles -> DraftProblem.CYCLE_NOT_ALLOWED
        else -> null
    }

    /** Trimmed, at most [INTENTION_MAX_CHARS] characters (never splitting a surrogate pair); blank → null. */
    fun normalizeIntention(text: String?): Intention? {
        val trimmed = text?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        var end = minOf(trimmed.length, INTENTION_MAX_CHARS)
        if (end < trimmed.length && trimmed[end - 1].isHighSurrogate()) end--
        return Intention(trimmed.substring(0, end).trimEnd())
    }

    /**
     * The novena [draft] starts on [prayerDay] (the shown prayer day): day [NovenaDraft.todayDay]
     * falls on it and the days before are imported. Null when the draft is invalid.
     */
    fun newNovena(draft: NovenaDraft, prayerDay: LocalDate, id: Long, now: Instant): Novena? {
        if (validate(draft) != null) return null
        return Novena(
            id = id,
            kind = draft.kind,
            startDate = NovenaSchedule.startForToday(prayerDay, draft.todayDay),
            cycle = draft.cycle,
            importedThrough = draft.todayDay - 1,
            intention = normalizeIntention(draft.intention),
            reminderTime = null,
            missedAcknowledgedThrough = 0,
            archived = false,
            createdAt = now,
            shifts = emptyList(),
            records = emptyMap(),
        )
    }

    /**
     * The record to store for [day], or null when not allowed: out of range, imported, in the
     * future, or a make-up for a day that is not past yet.
     * - [RecordKind.ON_DAY]: the day's planned date is today or past; `prayedOn` = the planned date.
     * - [RecordKind.MAKEUP]: the planned date is past; `prayedOn` = [prayerDay].
     */
    fun recordFor(novena: Novena, day: Int, prayerDay: LocalDate, kind: RecordKind, now: Instant): NovenaDayRecord? {
        if (day !in 1..novena.length || day <= novena.importedThrough) return null
        val planned = novena.plannedDate(day)
        return when (kind) {
            RecordKind.ON_DAY -> if (planned <= prayerDay) NovenaDayRecord(day, kind, planned, now) else null
            RecordKind.MAKEUP -> if (planned < prayerDay) NovenaDayRecord(day, kind, prayerDay, now) else null
        }
    }

    /**
     * 이어 가기 on [prayerDay]: the trailing run's first day moves to [prayerDay] and the rest
     * follows (the end date moves back by the same number of days). Null when there is no run or
     * a later day has a record.
     */
    fun continuePlan(novena: Novena, prayerDay: LocalDate): ContinuePlan? {
        val run = novena.missedRun(prayerDay)?.takeIf { it.canContinue } ?: return null
        val seq = (novena.shifts.maxOfOrNull { it.seq } ?: 0) + 1
        val today = novena.dayOn(prayerDay)
        val movedFrom = today?.takeIf { novena.records[it]?.kind == RecordKind.ON_DAY }
        return ContinuePlan(NovenaShift(seq, run.days.first, prayerDay), movedFrom)
    }

    /** [novena] after [plan]: the shift added and today's record (if any) moved to the shift's first day. */
    fun applyContinue(novena: Novena, plan: ContinuePlan): Novena {
        val records = novena.records.toMutableMap()
        plan.movedFrom?.let { from ->
            records.remove(from)?.let { moved -> records[plan.shift.fromDay] = moved.copy(day = plan.shift.fromDay) }
        }
        return novena.copy(shifts = novena.shifts + plan.shift, records = records)
    }

    /** 보충하기 on [prayerDay]: the day through which the prompt is answered (the run's last day), or null without a run. */
    fun acknowledgeThrough(novena: Novena, prayerDay: LocalDate): Int? = novena.missedRun(prayerDay)?.days?.last
}
