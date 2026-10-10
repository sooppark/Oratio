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
 * 시작/가져오기 폼에 사용자가 입력한 것. 텍스트 필드는 입력한 그대로 둔다.
 *
 * 가져오기(리뷰 B1): 시작 날짜인 월·일([monthText], [dateText])과 보여 주는 기도일의 일차([dayText])는
 * 같은 것을 말하는 두 방식이며, 화면이 [startFieldsForDay]와 [dayForStartFields]로 둘을 맞춘다.
 * 둘 다 채워져 있으면 시작 날짜가 우선한다.
 *
 * @property cycle 사용자가 고른 주기이며 고르기 전에는 null이다. 그때는 종류의 기본값이 적용되므로 9일기도로
 * 바꾸면 신비 안내 없음이 된다(P4). 종류가 허용하지 않는 선택도 종류의 기본값을 주고, 종류가 허용하면 다시 적용된다.
 */
internal data class NovenaFormInput(
    val kind: NovenaKind = NovenaKind.FIFTY_FOUR,
    val cycle: MysteryCycle? = null,
    val dayText: String = "",
    val monthText: String = "",
    val dateText: String = "",
)

/**
 * 보여 주는 폼.
 *
 * @property cycle 선택되어 시작될 것으로 보여 주는 주기. [cycles]에 있으면 사용자의 선택이고 아니면 종류의 기본값이다.
 * @property startNote NEW: 1일차가 언제인지("10월 5일 (월)부터 시작해요.", 경계 이전이면 어제).
 * @property problem IMPORT: 입력을 아직 쓸 수 없는 이유를 친절하게 적은 것. 비었거나 유효하면 null.
 * @property summary 시작될 기도의 날짜와 오늘의 일차. 입력이 유효하기 전에는 null.
 * @property draft [submitLabel]이 시작하는 것. 유효하기 전에는 null. 한도에 이르면 제출도 꺼진다.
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

/** "7월 3일 (금) 시작 · 8월 25일 (화) 마침" 아래에 "오늘은 23일째 · 청원 · 고통의 신비". */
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

/** 가져오기의 일차, 또는 아직 일차가 없는 이유. */
internal sealed interface ImportDay {
    data class Valid(val day: Int) : ImportDay

    data class Problem(val message: String) : ImportDay

    data object Empty : ImportDay
}

/**
 * 시작 필드가 우선한다. 완성된 시작 날짜는 [prayerDay]보다 1..length − 1일 전이어야 한다
 * (그런 날짜 중 가장 늦은 것이며 연도는 묻지 않는다). 아니면 일차가 2..length여야 한다.
 *
 * 어떤 날도 가질 수 없는 일차는 시작 날짜가 유효해도 설명한다. 화면은 그 필드에 유효한 숫자만 쓰므로 이것은
 * 사용자가 마지막에 입력한 것이고, 요약이 다른 날을 조용히 말해서는 안 된다.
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

/** [text]를 가져오기의 일차(2..length)로 읽은 값, 아니면 null. */
private fun importDayNumber(text: String, kind: NovenaKind): Int? = text.toIntOrNull()?.takeIf { it in 2..kind.length }

/** [prayerDay]의 [kind] 기도에서 [dayText]일차에 해당하는 시작 필드. [dayText]가 2..length가 아니면 null. */
internal fun startFieldsForDay(dayText: String, kind: NovenaKind, prayerDay: LocalDate): Pair<String, String>? {
    val day = importDayNumber(dayText, kind) ?: return null
    val start = NovenaSchedule.startForToday(prayerDay, day)
    return start.month.number.toString() to start.day.toString()
}

/** 시작 필드에 해당하는 일차. 필드가 덜 채워졌거나 날짜가 아니거나 범위를 벗어나면 null. */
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
