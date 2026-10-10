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
 * [prayerDay]의 기도 하나(design §5-5): 오늘 카드, 기록이 없는 날 안내, 54칸 / 달력 보기, 이력, 메모.
 * 순수하다. 화면이 [dayPanel]로 선택한 날의 패널을 덧붙인다.
 *
 * 보관된 기도는 읽기 전용이다: 동작도 안내도 없다.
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
 * 오늘 카드.
 *
 * @property day 오늘의 일차, 없으면 null(시작 전, 끝난 뒤, 보관됨).
 * @property done 오늘 일차가 기록됨(체크 줄에 체크가 되어 있다).
 * @property message 체크한 뒤, 시작 전, 끝난 뒤, 또는 보관됐을 때의 안내.
 * @property rosary 묵주기도를 열 때의 묶음 — 신비 주기가 있을 때만(design-review D-4).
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

/** 제목이 붙은 날짜 칸 묶음: 청원 1–27, 감사 28–54, 또는 1–9. */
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

/** 한 날에 할 수 있는 일. 라벨은 버튼 글이자 스크린 리더 동작 이름이다. */
internal data class DayAction(val kind: Kind, val label: String, val hint: String?) {
    enum class Kind { ON_DAY, MAKEUP, CLEAR }
}

/** 선택한 날의 패널. [statusLine]은 바뀔 때 안내된다(polite live region). */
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

/** 일정 기록에 적힌 이어 가기 한 번. */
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

/** [prayerDay]의 [day] 패널. */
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

/** 각 변경과 그 전후의 마치는 날. */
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

/** [DayAction.Kind]가 쓰는 기록 종류, 지우기면 null. */
internal val DayAction.Kind.recordKind: RecordKind?
    get() = when (this) {
        DayAction.Kind.ON_DAY -> RecordKind.ON_DAY
        DayAction.Kind.MAKEUP -> RecordKind.MAKEUP
        DayAction.Kind.CLEAR -> null
    }
