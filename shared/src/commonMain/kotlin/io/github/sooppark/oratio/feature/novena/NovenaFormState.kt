package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.app.navigation.NovenaFormMode
import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.NovenaDraft
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.novena.NovenaRules
import io.github.sooppark.oratio.core.data.novena.NovenaSchedule
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import io.github.sooppark.oratio.feature.today.boundaryLabel
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlin.time.Instant

/**
 * What the user entered in the start / import form. The text fields are kept as typed.
 *
 * Import (review B1): the start date as month and day ([monthText], [dateText]) and the day number
 * of the shown prayer day ([dayText]) are two ways to say the same thing; the screen keeps them in
 * step with [startFieldsForDay] and [dayForStartFields]. The start date wins when both are filled.
 *
 * @property cycle the cycle the user picked, or null until they pick one: then the kind's default
 *   applies, so switching to 9일기도 gives 신비 안내 없음 (P4). A pick the kind does not allow
 *   gives the kind's default too, and applies again when the kind allows it.
 */
internal data class NovenaFormInput(
    val kind: NovenaKind = NovenaKind.FIFTY_FOUR,
    val cycle: MysteryCycle? = null,
    val dayText: String = "",
    val monthText: String = "",
    val dateText: String = "",
)

/**
 * The form as shown.
 *
 * @property cycle the cycle shown as chosen and started: the user's pick if [cycles] has it, else the kind's default.
 * @property startNote NEW: when day 1 is ("10월 5일 (월)부터 시작해요.", or yesterday before the boundary).
 * @property problem IMPORT: why the entry cannot be used yet, said kindly; null while empty or valid.
 * @property summary the dates and today's day of what would be started; null until the entry is valid.
 * @property draft what [submitLabel] starts; null until valid. Submitting is also off at the cap.
 */
internal data class NovenaFormUiState(
    val title: String,
    val submitLabel: String,
    val kinds: List<NovenaKind>,
    val cycles: List<MysteryCycle>,
    val cycle: MysteryCycle,
    val startNote: String?,
    val problem: String?,
    val summary: FormSummary?,
    val draft: NovenaDraft?,
    val atCap: Boolean,
) {
    val canSubmit: Boolean get() = draft != null && !atCap
}

/** "7월 3일 (금) 시작 · 8월 25일 (화) 마침" over "오늘은 23일째 · 청원 · 고통의 신비". */
internal data class FormSummary(val datesLine: String, val spokenDatesLine: String, val todayLine: String)

internal fun novenaFormUiState(
    mode: NovenaFormMode,
    input: NovenaFormInput,
    snapshot: TodaySnapshot,
    intention: String,
    atCap: Boolean,
): NovenaFormUiState {
    val prayerDay = snapshot.prayerDay
    val cycle = input.cycle?.takeIf { it in input.kind.allowedCycles } ?: input.kind.defaultCycle
    val day: ImportDay = when (mode) {
        NovenaFormMode.NEW -> ImportDay.Valid(1)
        NovenaFormMode.IMPORT -> importDay(input, prayerDay)
    }
    val draft = (day as? ImportDay.Valid)?.let { NovenaDraft(input.kind, cycle, it.day, intention) }
    return NovenaFormUiState(
        title = if (mode == NovenaFormMode.NEW) NovenaCopy.FORM_NEW_TITLE else NovenaCopy.FORM_IMPORT_TITLE,
        submitLabel = if (mode == NovenaFormMode.NEW) NovenaCopy.SUBMIT_NEW else NovenaCopy.SUBMIT_IMPORT,
        kinds = NovenaKind.entries,
        cycles = input.kind.allowedCycles,
        cycle = cycle,
        startNote = if (mode == NovenaFormMode.NEW) {
            NovenaCopy.startsToday(prayerDay, snapshot.calendarDate, boundaryLabel(snapshot.boundary))
        } else {
            null
        },
        problem = (day as? ImportDay.Problem)?.message,
        summary = draft?.let { summary(it, prayerDay) },
        draft = draft,
        atCap = atCap,
    )
}

/** The import's day number, or why there is none yet. */
internal sealed interface ImportDay {
    data class Valid(val day: Int) : ImportDay

    data class Problem(val message: String) : ImportDay

    data object Empty : ImportDay
}

/**
 * The start fields win: a complete start date must be 1..length − 1 days before [prayerDay]
 * (the latest such date — the year is never asked). Otherwise the day number must be 2..length.
 *
 * A day number no day can have is explained even over a valid start date: the screen writes only
 * valid numbers into that field, so it is what the user typed last, and the summary must not
 * quietly say another day.
 */
internal fun importDay(input: NovenaFormInput, prayerDay: LocalDate): ImportDay {
    val kind = input.kind
    val typedDay = importDayNumber(input.dayText, kind)
    val dayProblem = ImportDay.Problem(NovenaCopy.dayOutOfRange(kind))
    if (input.monthText.isNotBlank() || input.dateText.isNotBlank()) {
        if (input.monthText.isBlank() || input.dateText.isBlank()) return ImportDay.Empty
        val start = startDate(input.monthText, input.dateText, prayerDay) ?: return ImportDay.Problem(NovenaCopy.START_NOT_A_DATE)
        val day = NovenaSchedule.dayNumber(start, prayerDay)
        return when {
            day !in 2..kind.length -> ImportDay.Problem(
                NovenaCopy.startOutOfRange(
                    earliest = prayerDay.minus(kind.length - 1, DateTimeUnit.DAY),
                    latest = prayerDay.minus(1, DateTimeUnit.DAY),
                ),
            )
            input.dayText.isNotBlank() && typedDay == null -> dayProblem
            else -> ImportDay.Valid(day)
        }
    }
    if (input.dayText.isBlank()) return ImportDay.Empty
    return typedDay?.let(ImportDay::Valid) ?: dayProblem
}

/** [text] as the day number of an import (2..length), or null. */
private fun importDayNumber(text: String, kind: NovenaKind): Int? = text.toIntOrNull()?.takeIf { it in 2..kind.length }

/** The start fields for day [dayText] of a [kind] novena on [prayerDay], or null while [dayText] is not 2..length. */
internal fun startFieldsForDay(dayText: String, kind: NovenaKind, prayerDay: LocalDate): Pair<String, String>? {
    val day = importDayNumber(dayText, kind) ?: return null
    val start = NovenaSchedule.startForToday(prayerDay, day)
    return start.month.number.toString() to start.day.toString()
}

/** The day number for the start fields, or null while they are incomplete, not a date or out of range. */
internal fun dayForStartFields(monthText: String, dateText: String, kind: NovenaKind, prayerDay: LocalDate): String? {
    val start = startDate(monthText, dateText, prayerDay) ?: return null
    return start.daysUntil(prayerDay).let { back -> if (back in 1 until kind.length) (back + 1).toString() else null }
}

private fun startDate(monthText: String, dateText: String, prayerDay: LocalDate): LocalDate? {
    val month = monthText.toIntOrNull() ?: return null
    val date = dateText.toIntOrNull() ?: return null
    return NovenaSchedule.latestOnOrBefore(prayerDay, month, date)
}

private fun summary(draft: NovenaDraft, prayerDay: LocalDate): FormSummary? {
    val preview = NovenaRules.newNovena(draft, prayerDay, id = 0, now = Instant.fromEpochMilliseconds(0)) ?: return null
    return FormSummary(
        datesLine = NovenaCopy.datesLine(preview),
        spokenDatesLine = NovenaCopy.spokenDatesLine(preview),
        todayLine = NovenaCopy.todayIsDay(preview, draft.todayDay),
    )
}
