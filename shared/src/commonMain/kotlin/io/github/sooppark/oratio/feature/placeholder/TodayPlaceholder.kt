package io.github.sooppark.oratio.feature.placeholder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.LiturgicalDayHeader
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason
import io.github.sooppark.oratio.toOratioAccent
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

/**
 * Stand-in for the 오늘 tab until the F1 Today screen (feature/today) replaces it: the liturgical
 * header of the calendar date, kept current like the theme (midnight, resume, clock presets).
 * Uses only what the skeleton engine knows (season and colour).
 */
@Composable
internal fun TodayPlaceholder(graph: AppGraph) {
    val initialDate = remember(graph) { graph.today.snapshotNow(AppSettings.DEFAULT_PRAYER_DAY_BOUNDARY).calendarDate }
    val date by remember(graph) { graph.today.today.map { it.calendarDate }.distinctUntilChanged() }
        .collectAsStateWithLifecycle(initialValue = initialDate)
    val model = remember(date) { todayPlaceholderModel(LiturgicalCalendar.dayOf(date)) }

    val theme = OratioTheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.colors.paper)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = theme.spacing.screenHorizontal, vertical = theme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(theme.spacing.lg),
    ) {
        LiturgicalDayHeader(
            seasonLabel = model.seasonLabel,
            colorLabel = model.colorLabel,
            colorAccent = model.colorAccent,
            dayLabel = model.dateLabel,
        )
        OratioText(
            text = "오늘의 기도 목록과 매일미사·성경 바로가기가 곧 이 화면에 들어와요.",
            style = theme.typography.bodyMedium,
            color = theme.colors.inkMuted,
        )
    }
}

/** What [TodayPlaceholder] shows for [day]. */
internal data class TodayPlaceholderModel(
    val seasonLabel: String,
    val colorLabel: String,
    val colorAccent: OratioAccent,
    val dateLabel: String,
)

internal fun todayPlaceholderModel(day: LiturgicalDay): TodayPlaceholderModel = TodayPlaceholderModel(
    seasonLabel = when (day.season) {
        LiturgicalSeason.ADVENT -> "대림 시기"
        LiturgicalSeason.CHRISTMAS -> "성탄 시기"
        LiturgicalSeason.ORDINARY -> "연중 시기"
        LiturgicalSeason.LENT -> "사순 시기"
        LiturgicalSeason.TRIDUUM -> "파스카 성삼일"
        LiturgicalSeason.EASTER -> "부활 시기"
    },
    colorLabel = when (day.color) {
        LiturgicalColor.GREEN -> "녹색"
        LiturgicalColor.VIOLET -> "자색"
        LiturgicalColor.ROSE -> "장미색"
        LiturgicalColor.WHITE -> "백색"
        LiturgicalColor.RED -> "홍색"
    },
    colorAccent = day.color.toOratioAccent(),
    dateLabel = koreanDateLabel(day.date),
)

/** "10월 3일 토요일". */
internal fun koreanDateLabel(date: LocalDate): String {
    val weekday = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "월요일"
        DayOfWeek.TUESDAY -> "화요일"
        DayOfWeek.WEDNESDAY -> "수요일"
        DayOfWeek.THURSDAY -> "목요일"
        DayOfWeek.FRIDAY -> "금요일"
        DayOfWeek.SATURDAY -> "토요일"
        DayOfWeek.SUNDAY -> "일요일"
    }
    return "${date.month.number}월 ${date.day}일 $weekday"
}
