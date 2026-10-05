package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.MissedRun
import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.NovenaDayStatus
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.novena.NovenaLimits
import io.github.sooppark.oratio.core.data.novena.NovenaPhase
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.designsystem.component.NovenaMark
import io.github.sooppark.oratio.feature.pray.displayName
import io.github.sooppark.oratio.feature.today.koreanDateLabel
import io.github.sooppark.oratio.feature.today.koreanShortDateLabel
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.number

/**
 * Every Korean string of F3 54일·9일기도, in one place so the tone can be checked as a whole
 * (NovenaCopyToneTest). 해요체, inviting, never guilt: days without a record are "기록이 없는 날",
 * not missed or failed (docs/02 §8-4). Visible text avoids symbols that screen readers read
 * unpredictably (ranges, arrows); where a symbol helps the eye, a spoken form goes with it.
 *
 * No prayer text: only the names of the sets of mysteries and self-written guidance.
 */
internal object NovenaCopy {

    // REVIEW: draft — 지도 신부 검토 전 (docs/02 §8-4 임시 규칙 P6, P14). Self-written spiritual guidance.

    fun phaseDescription(phase: NovenaPhase): String = when (phase) {
        NovenaPhase.PETITION -> "바라는 은총을 청하는 27일이에요."
        NovenaPhase.THANKSGIVING -> "청한 은총에 감사드리는 27일이에요. 응답을 기다리는 중이어도 감사로 바쳐요."
    }

    /** What to pray today: a rosary of five decades in the day's set, or the same intention when there is no cycle. */
    fun dailyGuide(mystery: RosaryMystery?, phase: NovenaPhase?): String = when {
        mystery == null -> "오늘도 같은 지향으로 기도를 이어 가요."
        phase == NovenaPhase.THANKSGIVING -> "${mystery.displayName}로 묵주기도 5단을 바치며, 받은 은총에 감사드려요."
        else -> "${mystery.displayName}로 묵주기도 5단을 바치며, 바라는 은총을 청해요."
    }

    // ---- names ----

    fun kindName(kind: NovenaKind): String = when (kind) {
        NovenaKind.FIFTY_FOUR -> "54일기도"
        NovenaKind.NINE -> "9일기도"
    }

    fun kindDescription(kind: NovenaKind): String = when (kind) {
        NovenaKind.FIFTY_FOUR -> "청원 27일과 감사 27일, 모두 54일 동안 묵주기도를 바쳐요."
        NovenaKind.NINE -> "9일 동안 같은 지향으로 기도해요."
    }

    fun cycleName(cycle: MysteryCycle): String = when (cycle) {
        MysteryCycle.THREE_DAY -> "3일 주기"
        MysteryCycle.FOUR_DAY -> "4일 주기"
        MysteryCycle.NONE -> "신비 안내 없음"
    }

    fun cycleDescription(cycle: MysteryCycle): String = when (cycle) {
        MysteryCycle.THREE_DAY -> "환희, 고통, 영광 순서로 바쳐요. 전해 내려온 방식이에요."
        MysteryCycle.FOUR_DAY -> "환희, 빛, 고통, 영광 순서로, 빛의 신비도 함께 바쳐요."
        MysteryCycle.NONE -> "묵주기도가 아닌 9일기도라면 골라 주세요."
    }

    const val CYCLE_IS_FIXED = "신비 주기는 시작한 뒤에는 바꿀 수 없어요."

    fun phaseName(phase: NovenaPhase): String = when (phase) {
        NovenaPhase.PETITION -> "청원"
        NovenaPhase.THANKSGIVING -> "감사"
    }

    fun dayName(day: Int): String = "${day}일째"

    fun statusWord(status: NovenaDayStatus): String = when (status) {
        NovenaDayStatus.DONE -> "완료"
        NovenaDayStatus.MADE_UP -> "보충"
        NovenaDayStatus.IMPORTED -> "가져옴"
        NovenaDayStatus.MISSED -> "미완료"
        NovenaDayStatus.TODAY -> "오늘"
        NovenaDayStatus.UPCOMING -> "예정"
    }

    fun mark(status: NovenaDayStatus): NovenaMark = when (status) {
        NovenaDayStatus.DONE -> NovenaMark.Done
        NovenaDayStatus.MADE_UP -> NovenaMark.MadeUp
        NovenaDayStatus.IMPORTED -> NovenaMark.Imported
        NovenaDayStatus.MISSED -> NovenaMark.Missed
        NovenaDayStatus.TODAY -> NovenaMark.Today
        NovenaDayStatus.UPCOMING -> NovenaMark.Upcoming
    }

    /** Legend: every mark with its word, in the order of a novena's life. */
    val legend: Map<NovenaMark, String> = listOf(
        NovenaDayStatus.DONE,
        NovenaDayStatus.MADE_UP,
        NovenaDayStatus.IMPORTED,
        NovenaDayStatus.MISSED,
        NovenaDayStatus.TODAY,
        NovenaDayStatus.UPCOMING,
    ).associate { mark(it) to statusWord(it) }

    // ---- dates ----

    /** "7월 3일 (금)": visible. */
    fun shortDate(date: LocalDate): String = koreanShortDateLabel(date)

    /** "7월 3일 금요일": spoken (screen readers read "(금)" inconsistently). */
    fun spokenDate(date: LocalDate): String = koreanDateLabel(date)

    /** "8월 25일". */
    fun monthDay(date: LocalDate): String = "${date.month.number}월 ${date.day}일"

    /** "2026년 5월 1일". */
    fun yearDate(date: LocalDate): String = "${date.year}년 ${monthDay(date)}"

    /** "2026년 5월 1일 – 6월 23일" (the year again only when it changes). */
    fun dateRange(start: LocalDate, end: LocalDate): String =
        "${yearDate(start)} – ${if (end.year == start.year) monthDay(end) else yearDate(end)}"

    /** "2026년 5월 1일부터 6월 23일까지". */
    fun spokenDateRange(start: LocalDate, end: LocalDate): String =
        "${yearDate(start)}부터 ${if (end.year == start.year) monthDay(end) else yearDate(end)}까지"

    // ---- lines ----

    /** "12일째 · 청원 · 고통의 신비" (parts without a value are left out). */
    fun dayLine(novena: Novena, day: Int): String =
        listOfNotNull(dayName(day), novena.phase(day)?.let(::phaseName), novena.mystery(day)?.displayName).joinToString(" · ")

    /** The same, as a screen reader should say it. */
    fun spokenDayLine(novena: Novena, day: Int): String = spoken(dayLine(novena, day))

    /** A visible line as a screen reader should say it: the " · " between its parts becomes a pause (", "). */
    fun spoken(visible: String): String = visible.replace(" · ", ", ")

    /** "7월 3일 (금) 시작 · 8월 25일 (화) 마침". */
    fun datesLine(novena: Novena): String = "${shortDate(novena.startDate)} 시작 · ${shortDate(novena.endDate)} 마침"

    fun spokenDatesLine(novena: Novena): String = "${spokenDate(novena.startDate)}에 시작해서 ${spokenDate(novena.endDate)}에 마쳐요"

    /** "54일 중 11일 바쳤어요". */
    fun progressLine(novena: Novena): String = "${novena.length}일 중 ${novena.prayedDays()}일 바쳤어요"

    /** "가져옴 22일 · 완료 9일 · 미완료 1일 · 오늘 1일 · 예정 21일" — statuses with no day are left out. */
    fun countsLine(counts: Map<NovenaDayStatus, Int>): String = COUNT_ORDER
        .mapNotNull { status -> counts[status]?.takeIf { it > 0 }?.let { "${statusWord(status)} ${it}일" } }
        .joinToString(" · ")

    private val COUNT_ORDER = listOf(
        NovenaDayStatus.IMPORTED,
        NovenaDayStatus.DONE,
        NovenaDayStatus.MADE_UP,
        NovenaDayStatus.MISSED,
        NovenaDayStatus.TODAY,
        NovenaDayStatus.UPCOMING,
    )

    /** Spoken label of one day cell: "12일째, 8월 3일 월요일, 청원, 고통의 신비, 미완료". */
    fun spokenCell(novena: Novena, day: Int, status: NovenaDayStatus): String = listOfNotNull(
        dayName(day),
        spokenDate(novena.plannedDate(day)),
        novena.phase(day)?.let(::phaseName),
        novena.mystery(day)?.displayName,
        statusWord(status),
    ).joinToString(", ")

    /** Section title "청원 · 1–27일째" (54일) or "1–9일째" (9일). */
    fun sectionTitle(phase: NovenaPhase?, days: IntRange): String =
        listOfNotNull(phase?.let(::phaseName), "${days.first}–${days.last}일째").joinToString(" · ")

    /** "청원, 1일째부터 27일째까지". */
    fun spokenSectionTitle(phase: NovenaPhase?, days: IntRange): String =
        listOfNotNull(phase?.let(::phaseName), "${days.first}일째부터 ${days.last}일째까지").joinToString(", ")

    // ---- the 기록이 없는 날 prompt ----

    /**
     * "어제(12일째)는 아직 기록이 없어요" / "12일째부터 14일째까지 3일은 아직 기록이 없어요". Readable aloud as written.
     */
    fun missedMessage(run: MissedRun, novena: Novena, prayerDay: LocalDate): String {
        val first = run.days.first
        val last = run.days.last
        return when {
            first == last && novena.plannedDate(first) == prayerDay.minus(1, DateTimeUnit.DAY) -> "어제(${dayName(first)})는 아직 기록이 없어요"
            first == last -> "${dayName(first)}는 아직 기록이 없어요"
            else -> "${dayName(first)}부터 ${dayName(last)}까지 ${last - first + 1}일은 아직 기록이 없어요"
        }
    }

    const val MISSED_INVITATION = "편한 방법으로 이어 가요."
    const val KEEP = "보충하기"
    const val KEEP_HINT = "날짜는 그대로 두고, 바칠 수 있을 때 채워요."
    const val CONTINUE = "이어 가기"

    /** What 이어 가기 does: "12일째를 오늘 바치고, 마치는 날이 8월 25일에서 8월 28일로 바뀌어요." */
    fun continueHint(run: MissedRun, novena: Novena, todayTicked: Boolean): String {
        val first = dayName(run.days.first)
        val dates = "마치는 날이 ${monthDay(novena.endDate)}에서 ${monthDay(run.endDateIfContinued)}로 바뀌어요."
        return if (todayTicked) "오늘 바친 기도가 ${first}가 되고, $dates" else "${first}를 오늘 바치고, $dates"
    }

    const val CONTINUE_BLOCKED = "뒤의 날에 기록이 있어서 이어 가기는 고를 수 없어요."

    // ---- list ----

    const val LIST_TITLE = "54일·9일기도"
    const val ACTIVE_SECTION = "진행 중인 기도"
    const val PAST_SECTION = "지난 기도"
    const val START_NEW = "새 기도 시작"
    const val IMPORT = "진행 중인 기도 가져오기"
    const val OPEN = "기도 보기"
    const val VIEW = "보기"
    const val EMPTY_TITLE = "54일·9일기도를 시작해 볼까요?"
    const val EMPTY_MESSAGE =
        "시작한 날부터 오늘이 며칠째인지, 오늘은 어떤 신비인지 세어 드려요. 다른 곳에서 바치던 기도도 이어서 기록할 수 있어요."
    val CAP_NOTE = "한 번에 ${NovenaLimits.MAX_ACTIVE}개까지 함께 바칠 수 있어요. 기도를 마치거나 보관하면 새로 시작할 수 있어요."
    val CAP_REACHED = "한 번에 ${NovenaLimits.MAX_ACTIVE}개까지 함께 바칠 수 있어요."

    /** Title of a novena where several are listed: "54일기도", or "54일기도 · 7월 3일 시작" when another active one has the same kind. */
    fun listTitle(novena: Novena, sameKindActive: Boolean): String =
        if (sameKindActive) "${kindName(novena.kind)} · ${monthDay(novena.startDate)} 시작" else kindName(novena.kind)

    fun startsOn(date: LocalDate): String = "${shortDate(date)}에 시작해요"

    fun endedOn(date: LocalDate): String = "마치는 날(${shortDate(date)})이 지났어요"

    fun nextOn(date: LocalDate): String = "다음 기도는 ${shortDate(date)}이에요"

    fun intentionPreview(text: String): String = "지향: $text"

    const val FINISHED = "마침"
    const val ARCHIVED = "보관함"

    /** "54일기도 · 2026년 5월 1일 – 6월 23일 · 마침". */
    fun pastLine(novena: Novena): String =
        "${kindName(novena.kind)} · ${dateRange(novena.startDate, novena.endDate)} · ${if (novena.archived) ARCHIVED else FINISHED}"

    fun spokenPastLine(novena: Novena): String =
        "${kindName(novena.kind)}, ${spokenDateRange(novena.startDate, novena.endDate)}, ${if (novena.archived) ARCHIVED else FINISHED}"

    // ---- form ----

    const val FORM_NEW_TITLE = "새 기도 시작"
    const val FORM_IMPORT_TITLE = "진행 중인 기도 가져오기"
    const val KIND_SECTION = "어떤 기도인가요?"
    const val CYCLE_SECTION = "신비 주기"
    const val IMPORT_SECTION = "언제 시작했나요?"
    const val IMPORT_HELP =
        "다른 앱이나 종이로 바치던 기도라면, 시작한 날이나 오늘이 며칠째인지 알려 주세요. 앞의 날들은 '가져옴'으로 표시해요."
    const val START_DATE_LABEL = "시작한 날"
    const val MONTH_FIELD = "시작한 달"
    const val DATE_FIELD = "시작한 날짜"
    const val TODAY_DAY_PREFIX = "오늘은"
    const val TODAY_DAY_FIELD = "오늘 일차"
    const val DAY_DOWN = "하루 줄이기"
    const val DAY_UP = "하루 늘리기"
    const val INTENTION_SECTION = "지향 메모 (선택)"
    const val INTENTION_PLACEHOLDER = "누구를 위해, 무엇을 청하는지 적어 두세요."
    const val INTENTION_FIELD = "지향 메모"
    const val INTENTION_PRIVACY = "이 메모는 이 기기에만 저장되고, 어디로도 보내지 않아요."
    const val SUBMIT_NEW = "시작하기"
    const val SUBMIT_IMPORT = "가져오기"

    /** NEW: day 1 is the shown prayer day; before the boundary that is yesterday. */
    fun startsToday(prayerDay: LocalDate, calendarDate: LocalDate, boundary: String): String =
        if (prayerDay == calendarDate) {
            "${shortDate(prayerDay)}부터 시작해요."
        } else {
            "${boundary}까지는 어제 기도일로 쳐서, ${shortDate(prayerDay)}부터 시작해요."
        }

    fun dayOutOfRange(kind: NovenaKind): String = "2일째부터 ${kind.length}일째 사이로 적어 주세요."

    const val START_NOT_A_DATE = "시작한 날을 다시 확인해 주세요."

    fun startOutOfRange(earliest: LocalDate, latest: LocalDate): String =
        "시작한 날은 ${shortDate(earliest)}부터 ${shortDate(latest)} 사이로 적어 주세요."

    /** "오늘은 23일째 · 청원 · 고통의 신비". */
    fun todayIsDay(novena: Novena, day: Int): String = "오늘은 ${dayLine(novena, day)}"

    // ---- detail ----

    /** "오늘 · 7월 14일 (화)". */
    fun todayHeading(prayerDay: LocalDate): String = "오늘 · ${shortDate(prayerDay)}"

    fun spokenTodayHeading(prayerDay: LocalDate): String = "오늘, ${spokenDate(prayerDay)}"

    /** "12일째 · 청원". */
    fun todayTitle(novena: Novena, day: Int): String =
        listOfNotNull(dayName(day), novena.phase(day)?.let(::phaseName)).joinToString(" · ")

    /** The check row on the today card: "12일째 기도". */
    fun checkLabel(day: Int): String = "${dayName(day)} 기도"

    /** After ticking today: tomorrow's day, or the end of the novena. */
    fun doneToday(novena: Novena, day: Int): String =
        if (day == novena.length) {
            "${kindName(novena.kind)}를 마쳤어요. 처음부터 마지막 날까지의 기록이 아래에 있어요."
        } else {
            "오늘 기도를 바쳤어요. 내일은 ${dayName(day + 1)}예요."
        }

    fun finishedOn(end: LocalDate): String = "${shortDate(end)}에 마친 기도예요."

    const val ARCHIVED_NOTE = "보관한 기도예요. 기록은 그대로 남아 있어요."

    /** "고통의 신비로 묵주기도 열기". */
    fun rosaryLabel(mystery: RosaryMystery): String = "${mystery.displayName}로 묵주기도 열기"

    /** Under the rosary button: finishing the rosary does not tick the novena day (design-review D-5). */
    const val ROSARY_HINT = "묵주기도를 마치면 위 체크를 눌러 주세요."

    /** "54칸 보기" / "9칸 보기". */
    fun gridView(kind: NovenaKind): String = "${kind.length}칸 보기"

    const val CALENDAR_VIEW = "달력 보기"

    /** Day panel heading: "4일째 · 7월 6일 (월)". */
    fun panelHeading(novena: Novena, day: Int): String = "${dayName(day)} · ${shortDate(novena.plannedDate(day))}"

    fun spokenPanelHeading(novena: Novena, day: Int): String = "${dayName(day)}, ${spokenDate(novena.plannedDate(day))}"

    /** "청원 · 환희의 신비", or null for a 9-day novena without a cycle. */
    fun panelDetail(novena: Novena, day: Int): String? =
        listOfNotNull(novena.phase(day)?.let(::phaseName), novena.mystery(day)?.displayName).joinToString(" · ").ifEmpty { null }

    const val TODAY_PANEL = "오늘 바칠 날이에요."

    fun prayedOnLine(date: LocalDate): String = "${shortDate(date)}에 바쳤어요."

    fun madeUpOnLine(date: LocalDate): String = "${shortDate(date)}에 보충했어요."

    const val IMPORTED_LINE = "다른 곳에서 바친 날로 가져왔어요."

    fun upcomingLine(date: LocalDate): String = "${shortDate(date)}에 바칠 날이에요."

    const val PRAYED_TODAY = "오늘 바쳤어요"
    const val PRAYED_THAT_DAY = "그날 바쳤어요"
    const val PRAYED_THAT_DAY_HINT = "그날 바친 기도를 이제 표시해요."
    const val MADE_UP_TODAY = "오늘 보충했어요"
    const val MADE_UP_TODAY_HINT = "오늘 따로 바쳤다면 '보충'으로 남겨요."
    const val CLEAR_RECORD = "기록 지우기"

    const val HISTORY_SECTION = "일정 기록"

    /** "7월 17일 (금)에 12일째부터 이어 갔어요. 마치는 날이 8월 25일에서 8월 28일로 바뀌었어요." */
    fun historyLine(on: LocalDate, fromDay: Int, oldEnd: LocalDate, newEnd: LocalDate): String =
        "${shortDate(on)}에 ${dayName(fromDay)}부터 이어 갔어요. 마치는 날이 ${monthDay(oldEnd)}에서 ${monthDay(newEnd)}로 바뀌었어요."

    fun spokenHistoryLine(on: LocalDate, fromDay: Int, oldEnd: LocalDate, newEnd: LocalDate): String =
        "${spokenDate(on)}에 ${dayName(fromDay)}부터 이어 갔어요. 마치는 날이 ${monthDay(oldEnd)}에서 ${monthDay(newEnd)}로 바뀌었어요."

    const val INTENTION_HEADING = "지향 메모"
    const val EDIT_MEMO = "메모 고치기"
    const val WRITE_MEMO = "메모 쓰기"
    const val NO_MEMO = "지향을 적어 두면 이 기기에만 저장돼요."

    const val ARCHIVE = "보관하기"
    const val ARCHIVE_CONFIRM = "보관하면 진행 중인 기도에서 빠지고, 기록은 그대로 남아요. 보관한 기도는 다시 꺼낼 수 없어요."
    const val DELETE = "삭제하기"
    const val DELETE_CONFIRM = "이 기도와 기록을 모두 지울까요? 되돌릴 수 없어요."
    const val CANCEL = "취소"

    // ---- calendar ----

    /** Sunday first (provisional P12). */
    val WEEKDAYS: List<String> = listOf("일", "월", "화", "수", "목", "금", "토")

    fun monthTitle(year: Int, month: Int): String = "${year}년 ${month}월"

    /** Agenda row: "7월 3일 (금) · 1일째 · 환희의 신비". */
    fun agendaText(novena: Novena, day: Int): String = "${shortDate(novena.plannedDate(day))} · ${dayLine(novena, day)}"

    fun spokenAgendaText(novena: Novena, day: Int): String = "${spokenDate(novena.plannedDate(day))}, ${spokenDayLine(novena, day)}"

    /** Calendar cell: "8월 3일 월요일, 12일째, 청원, 고통의 신비, 미완료". */
    fun spokenCalendarDay(novena: Novena, day: Int, status: NovenaDayStatus): String =
        "${spokenAgendaText(novena, day)}, ${statusWord(status)}"

    // ---- memo ----

    const val INTENTION_TITLE = "지향 메모"
    const val SAVE = "저장"
    const val CLEAR_MEMO = "메모 지우기"
}
