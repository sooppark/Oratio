package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.NovenaDayStatus
import io.github.sooppark.oratio.core.data.novena.NovenaPhase
import io.github.sooppark.oratio.core.data.novena.NovenaSchedule
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.designsystem.component.CalendarMonthModel
import io.github.sooppark.oratio.core.designsystem.component.NovenaMark
import io.github.sooppark.oratio.feature.pray.displayName
import kotlinx.datetime.LocalDate

/**
 * One novena on [prayerDay] (design §5-5): the today card, the 기록이 없는 날 prompt, the 54칸 /
 * 달력 views, history, memo. Pure; the screen adds the selected day's panel with [dayPanel].
 *
 * An archived novena is read-only: no actions, no prompt.
 */
internal data class NovenaDetailUiState(
    val novenaId: Long,
    val prayerDay: LocalDate,
    val title: String,
    val today: TodayCard,
    val prompt: MissedPrompt?,
    val datesLine: String,
    val spokenDatesLine: String,
    val countsLine: String,
    val gridLabel: String,
    val sections: List<DaySection>,
    val months: List<CalendarMonthModel>,
    val history: List<HistoryLine>,
    val intention: String?,
    val archived: Boolean,
)

/**
 * The today card.
 *
 * @property day today's day number, or null (before the start, after the end, archived).
 * @property done today's day is recorded (the check row is ticked).
 * @property message after ticking, before the start, after the end, or when archived.
 * @property rosary the set to open the rosary with — only with a mystery cycle (design-review D-4).
 */
internal data class TodayCard(
    val heading: String,
    val spokenHeading: String,
    val day: Int?,
    val title: String?,
    val mystery: String?,
    val guide: String?,
    val checkLabel: String?,
    val done: Boolean,
    val message: String?,
    val rosary: RosaryMystery?,
)

/** A titled group of day cells: 청원 1–27, 감사 28–54, or 1–9. */
internal data class DaySection(
    val title: String,
    val spokenTitle: String,
    val supporting: String?,
    val cells: List<DayCell>,
)

internal data class DayCell(
    val day: Int,
    val mark: NovenaMark,
    val markLabel: String,
    val spokenLabel: String,
    val actions: List<DayAction>,
)

/** What can be done to a day; the label is the button text and the screen-reader action name. */
internal data class DayAction(val kind: Kind, val label: String, val hint: String?) {
    enum class Kind { ON_DAY, MAKEUP, CLEAR }
}

/** The selected day's panel. [statusLine] is announced when it changes (a polite live region). */
internal data class DayPanel(
    val day: Int,
    val heading: String,
    val spokenHeading: String,
    val detail: String?,
    val mark: NovenaMark,
    val markLabel: String,
    val statusLine: String?,
    val actions: List<DayAction>,
    val rosary: RosaryMystery?,
)

/** One 이어 가기, as written in 일정 기록. */
internal data class HistoryLine(val text: String, val spokenText: String)

internal fun novenaDetailUiState(novena: Novena, prayerDay: LocalDate): NovenaDetailUiState = NovenaDetailUiState(
    novenaId = novena.id,
    prayerDay = prayerDay,
    title = NovenaCopy.kindName(novena.kind),
    today = todayCard(novena, prayerDay),
    prompt = if (novena.archived) null else missedPrompt(novena, prayerDay),
    datesLine = NovenaCopy.datesLine(novena),
    spokenDatesLine = NovenaCopy.spokenDatesLine(novena),
    countsLine = NovenaCopy.countsLine(novena.counts(prayerDay)),
    gridLabel = NovenaCopy.gridView(novena.kind),
    sections = daySections(novena, prayerDay),
    months = novenaCalendarMonths(novena, prayerDay),
    history = historyLines(novena),
    intention = novena.intention?.text,
    archived = novena.archived,
)

private fun todayCard(novena: Novena, prayerDay: LocalDate): TodayCard {
    val heading = NovenaCopy.todayHeading(prayerDay)
    val spokenHeading = NovenaCopy.spokenTodayHeading(prayerDay)
    val day = novena.dayOn(prayerDay)?.takeUnless { novena.archived }
    if (day == null) {
        val message = when {
            novena.archived -> NovenaCopy.ARCHIVED_NOTE
            prayerDay < novena.startDate -> "${NovenaCopy.startsOn(novena.startDate)}."
            prayerDay > novena.endDate && novena.missedRun(prayerDay) == null -> NovenaCopy.finishedOn(novena.endDate)
            prayerDay > novena.endDate -> "${NovenaCopy.endedOn(novena.endDate)}."
            else -> "${NovenaCopy.nextOn(novena.plannedDates.first { it > prayerDay })}."
        }
        return TodayCard(heading, spokenHeading, null, null, null, null, null, done = false, message = message, rosary = null)
    }
    val mystery = novena.mystery(day)
    val done = novena.records[day] != null
    return TodayCard(
        heading = heading,
        spokenHeading = spokenHeading,
        day = day,
        title = NovenaCopy.todayTitle(novena, day),
        mystery = mystery?.displayName,
        guide = NovenaCopy.dailyGuide(mystery, novena.phase(day)),
        checkLabel = NovenaCopy.checkLabel(day),
        done = done,
        message = if (done) NovenaCopy.doneToday(novena, day) else null,
        rosary = mystery,
    )
}

private fun daySections(novena: Novena, prayerDay: LocalDate): List<DaySection> {
    val split = novena.kind.phaseLength
    val ranges: List<Pair<NovenaPhase?, IntRange>> = if (split == null) {
        listOf(null to 1..novena.length)
    } else {
        listOf(NovenaPhase.PETITION to 1..split, NovenaPhase.THANKSGIVING to (split + 1)..novena.length)
    }
    return ranges.map { (phase, days) ->
        DaySection(
            title = NovenaCopy.sectionTitle(phase, days),
            spokenTitle = NovenaCopy.spokenSectionTitle(phase, days),
            supporting = phase?.let(NovenaCopy::phaseDescription),
            cells = days.map { day ->
                val status = novena.status(day, prayerDay)
                DayCell(day, NovenaCopy.mark(status), NovenaCopy.statusWord(status), NovenaCopy.spokenCell(novena, day, status), dayActions(novena, day, status))
            },
        )
    }
}

/** The panel of [day] on [prayerDay]. */
internal fun dayPanel(novena: Novena, day: Int, prayerDay: LocalDate): DayPanel {
    val status = novena.status(day, prayerDay)
    val record = novena.records[day]
    val statusLine = when (status) {
        NovenaDayStatus.TODAY -> NovenaCopy.TODAY_PANEL
        NovenaDayStatus.DONE -> record?.let { NovenaCopy.prayedOnLine(it.prayedOn) }
        NovenaDayStatus.MADE_UP -> record?.let { NovenaCopy.madeUpOnLine(it.prayedOn) }
        NovenaDayStatus.IMPORTED -> NovenaCopy.IMPORTED_LINE
        NovenaDayStatus.UPCOMING -> NovenaCopy.upcomingLine(novena.plannedDate(day))
        NovenaDayStatus.MISSED -> null
    }
    val openRosary = !novena.archived && (status == NovenaDayStatus.TODAY || status == NovenaDayStatus.MISSED)
    return DayPanel(
        day = day,
        heading = NovenaCopy.panelHeading(novena, day),
        spokenHeading = NovenaCopy.spokenPanelHeading(novena, day),
        detail = NovenaCopy.panelDetail(novena, day),
        mark = NovenaCopy.mark(status),
        markLabel = NovenaCopy.statusWord(status),
        statusLine = statusLine,
        actions = dayActions(novena, day, status),
        rosary = if (openRosary) novena.mystery(day) else null,
    )
}

private fun dayActions(novena: Novena, day: Int, status: NovenaDayStatus): List<DayAction> {
    if (novena.archived) return emptyList()
    return when (status) {
        NovenaDayStatus.TODAY -> listOf(DayAction(DayAction.Kind.ON_DAY, NovenaCopy.PRAYED_TODAY, null))
        NovenaDayStatus.MISSED -> listOf(
            DayAction(DayAction.Kind.ON_DAY, NovenaCopy.PRAYED_THAT_DAY, NovenaCopy.PRAYED_THAT_DAY_HINT),
            DayAction(DayAction.Kind.MAKEUP, NovenaCopy.MADE_UP_TODAY, NovenaCopy.MADE_UP_TODAY_HINT),
        )
        NovenaDayStatus.DONE, NovenaDayStatus.MADE_UP -> listOf(DayAction(DayAction.Kind.CLEAR, NovenaCopy.CLEAR_RECORD, null))
        NovenaDayStatus.IMPORTED, NovenaDayStatus.UPCOMING -> emptyList()
    }
}

/** Each shift with the end date before and after it. */
private fun historyLines(novena: Novena): List<HistoryLine> {
    val ordered = novena.shifts.sortedBy { it.seq }
    return ordered.mapIndexed { index, shift ->
        val oldEnd = NovenaSchedule.plannedDate(novena.startDate, ordered.take(index), novena.length)
        val newEnd = NovenaSchedule.plannedDate(novena.startDate, ordered.take(index + 1), novena.length)
        HistoryLine(
            NovenaCopy.historyLine(shift.newDate, shift.fromDay, oldEnd, newEnd),
            NovenaCopy.spokenHistoryLine(shift.newDate, shift.fromDay, oldEnd, newEnd),
        )
    }
}

/** The record kind a [DayAction.Kind] writes, or null for clearing. */
internal val DayAction.Kind.recordKind: RecordKind?
    get() = when (this) {
        DayAction.Kind.ON_DAY -> RecordKind.ON_DAY
        DayAction.Kind.MAKEUP -> RecordKind.MAKEUP
        DayAction.Kind.CLEAR -> null
    }
