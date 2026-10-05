package io.github.sooppark.oratio.feature.today

import io.github.sooppark.oratio.app.displayName
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.component.LiturgicalDayEmphasis
import io.github.sooppark.oratio.core.designsystem.component.liturgicalDayHeaderSpokenLabel
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason
import io.github.sooppark.oratio.core.liturgy.ko.KoreanLiturgicalText
import io.github.sooppark.oratio.platform.OfficialLink
import io.github.sooppark.oratio.toOratioAccent
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.number

/**
 * Everything the 오늘 screen shows (docs/02 §8-2), already in Korean.
 *
 * Two days are involved (plan §1, docs/02 §8-2): the [calendarDate] drives the date line, the
 * header, the theme and the 매일미사 link; the checklist belongs to the prayer day
 * ([TodayChecklist.prayerDay]), which is the day before between midnight and the boundary (03:00).
 *
 * @property dateLabel "10월 3일 토요일".
 * @property devotion the devotion month line ("10월 묵주 기도 성월"), or null outside one. Text only:
 *   it never changes a colour (docs/03 §3-4).
 * @property novenas 진행 중인 54일·9일기도 of the checklist's prayer day (F3), or null when there is none.
 * @property linkFailure the official link that could not be opened; the screen then offers
 *   웹에서 열기 / 스토어에서 받기 instead of an error.
 */
internal data class TodayUiState(
    val calendarDate: LocalDate,
    val dateLabel: String,
    val header: TodayHeader,
    val devotion: String?,
    val checklist: TodayChecklist,
    val novenas: TodayNovenaSection? = null,
    val linkFailure: OfficialLink? = null,
)

/**
 * Arguments of [io.github.sooppark.oratio.core.designsystem.component.LiturgicalDayHeader] for the
 * calendar date, plus the lines it has no slot for.
 *
 * @property colorAccent the swatch: the day's own colour, not the theme accent (they differ on a memorial).
 * @property notes commemorations and votive or devotional Masses ("설 기원 미사"), one line each.
 * @property cycles "독서 주기 가해 · 2해".
 */
internal data class TodayHeader(
    val seasonLabel: String,
    val colorLabel: String,
    val colorAccent: OratioAccent,
    val dayLabel: String?,
    val celebration: String?,
    val rankLabel: String?,
    val emphasis: LiturgicalDayEmphasis,
    val notes: List<String>,
    val cycles: String?,
) {
    /** What a screen reader says for the header (the component's own label): "연중 시기, 녹색, 연중 제26주간 토요일". */
    val spokenLabel: String
        get() = liturgicalDayHeaderSpokenLabel(seasonLabel, colorLabel, dayLabel, celebration, rankLabel)
}

/**
 * The checklist of one prayer day.
 *
 * @property title "오늘의 기도", or "어제의 기도 · 10월 2일 (금)" before the boundary.
 * @property note why the list is yesterday's ("새벽 3시까지는 어제 기도로 기록돼요"), or null.
 * @property rows the items turned on in 나, in [ChecklistItem] order; empty when none is on.
 */
internal data class TodayChecklist(
    val prayerDay: LocalDate,
    val title: String,
    val note: String?,
    val rows: List<TodayChecklistRow>,
)

/** One checklist row. [label] may be seasonal (부활 삼종기도); the stored id is always [item]'s. */
internal data class TodayChecklistRow(
    val item: ChecklistItem,
    val label: String,
    val done: Boolean,
)

/**
 * The 오늘 screen for [snapshot]. Pure: [dayOf] is the liturgical calendar (a fake in tests).
 *
 * @param done the items recorded on the snapshot's prayer day.
 * @param novenas every stored novena; the section shows the active ones on the snapshot's prayer day.
 */
internal fun buildTodayUiState(
    snapshot: TodaySnapshot,
    settings: AppSettings,
    done: Set<ChecklistItem>,
    dayOf: (LocalDate) -> LiturgicalDay = LiturgicalCalendar::dayOf,
    novenas: List<Novena> = emptyList(),
): TodayUiState {
    val calendarDay = dayOf(snapshot.calendarDate)
    // The Angelus name follows the prayer day's season: at 00:30 after Pentecost the list is still Pentecost's.
    val prayerDaySeason = if (snapshot.prayerDay == snapshot.calendarDate) calendarDay.season else dayOf(snapshot.prayerDay).season
    return TodayUiState(
        calendarDate = snapshot.calendarDate,
        dateLabel = koreanDateLabel(snapshot.calendarDate),
        header = todayHeader(calendarDay),
        devotion = KoreanLiturgicalText.devotionNote(calendarDay)?.let { "${snapshot.calendarDate.month.number}월 $it" },
        checklist = TodayChecklist(
            prayerDay = snapshot.prayerDay,
            title = if (snapshot.prayerDay == snapshot.calendarDate) {
                "오늘의 기도"
            } else {
                "어제의 기도 · ${koreanShortDateLabel(snapshot.prayerDay)}"
            },
            note = if (snapshot.prayerDay == snapshot.calendarDate) null else "${boundaryLabel(snapshot.boundary)}까지는 어제 기도로 기록돼요",
            rows = ChecklistItem.entries
                .filter { it in settings.enabledChecklist }
                .map { item -> TodayChecklistRow(item, checklistLabel(item, prayerDaySeason), done = item in done) },
        ),
        novenas = todayNovenaSection(novenas, snapshot.prayerDay),
    )
}

/**
 * Header of [day]: the celebration (name without the grade word, the grade as the rank tag) over
 * the temporal day where the formatter shows it, or just the temporal day.
 */
internal fun todayHeader(day: LiturgicalDay): TodayHeader {
    val text = KoreanLiturgicalText
    val title = text.title(day)
    val celebration = day.celebration
    return TodayHeader(
        seasonLabel = text.season(day.season),
        colorLabel = text.color(day.color),
        colorAccent = day.color.toOratioAccent(),
        dayLabel = if (celebration == null) title.primary else title.secondary,
        celebration = celebration?.let { text.celebrationName(it, withGrade = false) },
        rankLabel = celebration?.grade?.let(text::grade),
        emphasis = when {
            celebration == null -> LiturgicalDayEmphasis.Ordinary
            celebration.grade == CelebrationGrade.SOLEMNITY -> LiturgicalDayEmphasis.Solemnity
            // Feasts, memorials, and named days without a grade (재의 수요일, 성금요일, 위령의 날):
            // the celebration is the title, the temporal day (if any) the second line.
            else -> LiturgicalDayEmphasis.Celebration
        },
        notes = title.notes,
        cycles = text.cycles(day).takeIf { it.isNotEmpty() }?.let { "독서 주기 $it" },
    )
}

/** Checklist name of [item] on a prayer day in [season]: 삼종기도 becomes 부활 삼종기도 in Easter time only. */
internal fun checklistLabel(item: ChecklistItem, season: LiturgicalSeason): String =
    if (item == ChecklistItem.ANGELUS && season == LiturgicalSeason.EASTER) "부활 삼종기도" else item.displayName

/** "10월 3일 토요일". */
internal fun koreanDateLabel(date: LocalDate): String = "${date.month.number}월 ${date.day}일 ${date.dayOfWeek.koreanName}"

/** "10월 2일 (금)". */
internal fun koreanShortDateLabel(date: LocalDate): String =
    "${date.month.number}월 ${date.day}일 (${date.dayOfWeek.koreanName.first()})"

/** "새벽 3시", "새벽 4시 30분", "자정" — the prayer-day boundary in words. */
internal fun boundaryLabel(boundary: LocalTime): String = when {
    boundary.hour == 0 && boundary.minute == 0 -> "자정"
    boundary.minute == 0 -> "새벽 ${boundary.hour}시"
    else -> "새벽 ${boundary.hour}시 ${boundary.minute}분"
}

/** 월요일 … 일요일 (also the rosary start screen's "금요일에는 고통의 신비를 바쳐요"). */
internal val DayOfWeek.koreanName: String
    get() = when (this) {
        DayOfWeek.MONDAY -> "월요일"
        DayOfWeek.TUESDAY -> "화요일"
        DayOfWeek.WEDNESDAY -> "수요일"
        DayOfWeek.THURSDAY -> "목요일"
        DayOfWeek.FRIDAY -> "금요일"
        DayOfWeek.SATURDAY -> "토요일"
        DayOfWeek.SUNDAY -> "일요일"
    }
