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
  * 오늘 화면이 보여 주는 모든 것(docs/02 §8-2). 이미 한국어로 만들어져 있다.
 *
  * 날짜가 둘 관여한다(plan §1, docs/02 §8-2). [calendarDate]는 날짜 줄·머리말·테마·매일미사 링크를 정하고,
  * 체크리스트는 기도일([TodayChecklist.prayerDay])에 속한다. 기도일은 자정부터 경계(03:00)까지는
  * 전날이다.
 *
  * @property dateLabel "10월 3일 토요일".
  * @property dailyWord 달력 날짜의 "오늘의 한 말씀"([dailyWordFor]).
  * @property devotion 신심 성월 줄("10월 묵주 기도 성월"). 해당하지 않으면 null이다. 글자로만 보여 주며
  *   색은 바꾸지 않는다(docs/03 §3-4).
  * @property novenas 체크리스트 기도일에 진행 중인 54일·9일기도(F3). 없으면 null이다.
  * @property linkFailure 열지 못한 공식 링크. 이때 화면은 오류 대신
  *   웹에서 열기 / 스토어에서 받기를 권한다.
 */
internal data class TodayUiState(
    val calendarDate: LocalDate,
    val dateLabel: String,
    val header: TodayHeader,
    val devotion: String?,
    val checklist: TodayChecklist,
    val novenas: TodayNovenaSection? = null,
    val linkFailure: OfficialLink? = null,
    val dailyWord: DailyWord = dailyWordFor(calendarDate),
)

/**
  * 달력 날짜의 [io.github.sooppark.oratio.core.designsystem.component.LiturgicalDayHeader] 인자와,
  * 그 컴포넌트에 자리가 없는 줄들.
 *
  * @property colorAccent 색 견본. 테마 강조색이 아니라 그날 자신의 색이다(기념일에는 둘이 다르다).
  * @property notes 기념과 봉헌·신심 미사("설 기원 미사"). 한 줄에 하나씩이다.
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
    /** 스크린 리더가 머리말에 대해 읽는 문장(컴포넌트 자체 라벨): "연중 시기, 녹색, 연중 제26주간 토요일". */
    val spokenLabel: String
        get() = liturgicalDayHeaderSpokenLabel(seasonLabel, colorLabel, dayLabel, celebration, rankLabel)
}

/**
  * 기도일 하루의 체크리스트.
 *
  * @property title "오늘의 기도", 또는 경계 전에는 "어제의 기도 · 10월 2일 (금)".
  * @property note 목록이 어제 것인 이유("새벽 3시까지는 어제 기도로 기록돼요"). 없으면 null이다.
  * @property rows 나에서 켠 항목을 [ChecklistItem] 순서로 담는다. 켠 것이 없으면 비어 있다.
 */
internal data class TodayChecklist(
    val prayerDay: LocalDate,
    val title: String,
    val note: String?,
    val rows: List<TodayChecklistRow>,
)

/** 체크리스트 한 줄. [label]은 시기별로 다를 수 있다(부활 삼종기도). 저장되는 id는 항상 [item]의 것이다. */
internal data class TodayChecklistRow(
    val item: ChecklistItem,
    val label: String,
    val done: Boolean,
)

/**
  * [snapshot]에 대한 오늘 화면. 순수 함수이며 [dayOf]는 전례력이다(테스트에서는 가짜).
 *
  * @param done 스냅샷의 기도일에 기록된 항목.
  * @param novenas 저장된 모든 9일기도. 섹션은 스냅샷의 기도일에 진행 중인 것만 보여 준다.
 */
internal fun buildTodayUiState(
    snapshot: TodaySnapshot,
    settings: AppSettings,
    done: Set<ChecklistItem>,
    dayOf: (LocalDate) -> LiturgicalDay = LiturgicalCalendar::dayOf,
    novenas: List<Novena> = emptyList(),
): TodayUiState {
    val calendarDay = dayOf(snapshot.calendarDate)
    // 삼종기도 이름은 기도일의 시기를 따른다. 성령 강림 대축일 다음 00:30에는 목록이 아직 성령 강림의 것이다.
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
  * [day]의 머리말. 축일 이름(등급 단어를 뺀 것)과 등급 태그를 시기 날 위에 놓는다.
  * 포매터가 보여 주는 경우에만 시기 날을 쓰고, 아니면 시기 날만 쓴다.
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
            // 등급이 없는 축일·기념일·이름 있는 날(재의 수요일, 성금요일, 위령의 날):
            // 축일이 제목이고, 시기 날(있으면)이 둘째 줄이다.
            else -> LiturgicalDayEmphasis.Celebration
        },
        notes = title.notes,
        cycles = text.cycles(day).takeIf { it.isNotEmpty() }?.let { "독서 주기 $it" },
    )
}

/** 시기 [season]의 기도일에서 [item]의 체크리스트 이름. 삼종기도는 부활 시기에만 부활 삼종기도가 된다. */
internal fun checklistLabel(item: ChecklistItem, season: LiturgicalSeason): String =
    if (item == ChecklistItem.ANGELUS && season == LiturgicalSeason.EASTER) "부활 삼종기도" else item.displayName

/** "10월 3일 토요일". */
internal fun koreanDateLabel(date: LocalDate): String = "${date.month.number}월 ${date.day}일 ${date.dayOfWeek.koreanName}"

/** "10월 2일 (금)". */
internal fun koreanShortDateLabel(date: LocalDate): String =
    "${date.month.number}월 ${date.day}일 (${date.dayOfWeek.koreanName.first()})"

/** "새벽 3시", "새벽 4시 30분", "자정" — 기도일 경계를 말로 나타낸 것. */
internal fun boundaryLabel(boundary: LocalTime): String = when {
    boundary.hour == 0 && boundary.minute == 0 -> "자정"
    boundary.minute == 0 -> "새벽 ${boundary.hour}시"
    else -> "새벽 ${boundary.hour}시 ${boundary.minute}분"
}

/** 월요일 … 일요일(묵주기도 시작 화면의 "금요일에는 고통의 신비를 바쳐요"에도 쓴다). */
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
