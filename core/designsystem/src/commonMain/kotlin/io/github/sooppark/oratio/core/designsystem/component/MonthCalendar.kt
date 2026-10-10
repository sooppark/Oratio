package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * [CalendarMonthModel] 격자의 날짜 하나. 노베나에 속한 날짜는 [key](일차 번호),
 * [markLabel] 글이 붙은 [mark], [spokenLabel]을 가지며, 다른 날짜는 숫자만 보이고
 * 스크린 리더에는 드러나지 않는다.
 */
@Immutable
class CalendarDay(
    val dateLabel: String,
    val key: Int? = null,
    val mark: NovenaMark? = null,
    val markLabel: String? = null,
    val spokenLabel: String? = null,
)

/** 격자 대신 보여 주는 목록의 한 줄: "7월 3일 (금) · 1일째 · 환희의 신비"와 표시. */
@Immutable
class CalendarAgendaRow(
    val key: Int,
    val text: String,
    val mark: NovenaMark,
    val markLabel: String,
    val spokenText: String = text,
)

/**
 * [MonthCalendar]용 한 달이며 기능이 만든다(디자인 시스템은 날짜를 모른다).
 *
 * @param weekdayLabels 요일 열 순서대로 7개 라벨.
 * @param weeks 7칸짜리 행들. null = 1일 앞이나 마지막 날짜 뒤의 빈 칸.
 * @param agenda 목록 형태를 위한 이 달의 novena 날들.
 */
@Immutable
class CalendarMonthModel(
    val title: String,
    val weekdayLabels: List<String>,
    val weeks: List<List<CalendarDay?>>,
    val agenda: List<CalendarAgendaRow>,
)

/**
 * novena의 한 달(docs/03 §6-6 달력 보기): [CalendarMonthModel.title]을 제목으로 보여 주고, 48dp 칸이 들어가면
 * ([monthGridFits]) 7열 격자를, 아니면 novena 날마다 한 줄인 목록을 보여 준다.
 * 352dp 너비 화면에서 48dp 칸을 맞추려고 격자가 화면 여백 안으로 양쪽 12dp씩 넘칠 수 있다.
 *
 * 접근성: novena 날만 초점을 받는다(Button이며 spoken 라벨로 읽히고, [selectedKey]면 선택됨).
 * 요일 줄과 다른 날짜는 시각 요소일 뿐이다.
 *
 * @param forceAgenda 항상 목록으로 보인다(카탈로그와 테스트용).
 * @param actions 그 key의 날을 열지 않고 할 수 있는 일이며, 두 형태 모두에서 스크린 리더
 *   사용자 지정 동작으로 제공된다. [NovenaProgress]의 [NovenaCell.actions]와 같다.
 */
@Composable
fun MonthCalendar(
    month: CalendarMonthModel,
    selectedKey: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    openLabel: String = "자세히 보기",
    forceAgenda: Boolean = false,
    actions: (key: Int) -> List<NovenaCellAction> = { emptyList() },
) {
    val theme = OratioTheme
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val grid = !forceAgenda && monthGridFits(maxWidth, fontScale)
        val gridWidth = maxWidth + CALENDAR_SPILL
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
            OratioText(month.title, theme.typography.titleMedium, Modifier.semantics { heading() })
            if (grid) {
                MonthGrid(month, selectedKey, onSelect, openLabel, gridWidth, actions)
            } else {
                month.agenda.forEach { row -> AgendaRow(row, row.key == selectedKey, openLabel, actions(row.key)) { onSelect(row.key) } }
            }
        }
    }
}

/**
 * 7열 격자가 맞는지 여부: [availableWidth]와 여백 넘침을 합쳐 칸이 48dp 이상이고,
 * 글자 배율이 1.15× 이하여야 한다(그 이상이면 날짜 아래 글이 줄바꿈된다).
 */
fun monthGridFits(availableWidth: Dp, fontScale: Float): Boolean =
    fontScale <= 1.15f && (availableWidth + CALENDAR_SPILL) / 7 >= 48.dp

/** 20dp 화면 여백 안으로 12dp. */
private val CALENDAR_SPILL: Dp = 24.dp

@Composable
private fun MonthGrid(
    month: CalendarMonthModel,
    selectedKey: Int?,
    onSelect: (Int) -> Unit,
    openLabel: String,
    width: Dp,
    actions: (key: Int) -> List<NovenaCellAction>,
) {
    val theme = OratioTheme
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(Modifier.requiredWidth(width), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
                month.weekdayLabels.forEach { label ->
                    OratioText(
                        label,
                        theme.typography.caption.copy(textAlign = TextAlign.Center),
                        Modifier.weight(1f),
                        color = theme.colors.inkMuted,
                    )
                }
            }
            month.weeks.forEach { week ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    week.forEach { day ->
                        val cellModifier = Modifier.weight(1f).fillMaxHeight()
                        when {
                            day == null -> Spacer(cellModifier)
                            day.key != null && day.mark != null -> NovenaDayCell(
                                cell = NovenaCell(
                                    day = day.key,
                                    dayLabel = day.dateLabel,
                                    markLabel = day.markLabel.orEmpty(),
                                    spokenLabel = day.spokenLabel ?: day.dateLabel,
                                    mark = day.mark,
                                    actions = actions(day.key),
                                ),
                                selected = day.key == selectedKey,
                                openLabel = openLabel,
                                onClick = { onSelect(day.key) },
                                modifier = cellModifier,
                            )
                            else -> Box(
                                cellModifier.defaultMinSize(minHeight = theme.spacing.minTouchTarget).clearAndSetSemantics {},
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                OratioText(
                                    day.dateLabel,
                                    theme.typography.label.copy(textAlign = TextAlign.Center),
                                    Modifier.padding(top = theme.spacing.xs),
                                    color = theme.colors.inkMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgendaRow(row: CalendarAgendaRow, selected: Boolean, openLabel: String, actions: List<NovenaCellAction>, onClick: () -> Unit) {
    val theme = OratioTheme
    val shape = theme.shapes.small
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = theme.spacing.minTouchTarget)
            .clearAndSetSemantics {
                contentDescription = "${row.spokenText}, ${row.markLabel}"
                role = Role.Button
                this.selected = selected
                onClick(label = openLabel) {
                    onClick()
                    true
                }
                offer(actions)
            }
            .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onClick)
            .border(2.dp, if (selected) theme.colors.ink else Color.Transparent, shape)
            .padding(horizontal = theme.spacing.xs, vertical = theme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        OratioText(row.text, theme.typography.bodyMedium, Modifier.weight(1f))
        NovenaMarkBadge(row.mark, row.markLabel)
    }
}

/** 짧은 샘플 달: 1일이 수요일이고 샘플 기간은 3일에 시작한다. */
private val PreviewMonth = run {
    val marks = listOf(NovenaMark.Done, NovenaMark.Done, NovenaMark.MadeUp, NovenaMark.Missed, NovenaMark.Today, NovenaMark.Upcoming, NovenaMark.Upcoming)
    val words = listOf("완료", "완료", "보충", "미완료", "오늘", "예정", "예정")
    val dates: List<CalendarDay?> = List(3) { null } + (1..14).map { date ->
        val day = date - 2
        if (day >= 1) {
            CalendarDay("$date", key = day, mark = marks[(day - 1).coerceAtMost(6)], markLabel = words[(day - 1).coerceAtMost(6)], spokenLabel = "${date}일, ${day}일째, ${words[(day - 1).coerceAtMost(6)]}")
        } else {
            CalendarDay("$date")
        }
    }
    CalendarMonthModel(
        title = "예시 달",
        weekdayLabels = listOf("일", "월", "화", "수", "목", "금", "토"),
        weeks = (dates + List((7 - dates.size % 7) % 7) { null }).chunked(7),
        agenda = (3..14).map { date ->
            val day = date - 2
            CalendarAgendaRow(day, "${date}일 · ${day}일째", marks[(day - 1).coerceAtMost(6)], words[(day - 1).coerceAtMost(6)])
        },
    )
}

@Preview
@Composable
private fun MonthCalendarPreview() = OratioPreview {
    MonthCalendar(PreviewMonth, selectedKey = 5, onSelect = {}, modifier = Modifier.padding(16.dp))
}

@Preview
@Composable
private fun MonthCalendarAgendaDarkPreview() = OratioPreview(darkTheme = true) {
    MonthCalendar(PreviewMonth, selectedKey = 5, onSelect = {}, modifier = Modifier.padding(16.dp), forceAgenda = true)
}
