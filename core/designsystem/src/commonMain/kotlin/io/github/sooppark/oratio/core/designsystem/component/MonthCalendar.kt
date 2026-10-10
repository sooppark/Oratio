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
 * One date of a [CalendarMonthModel] grid. Dates that belong to the novena have a [key] (the day
 * number), a [mark] with its [markLabel] word and a [spokenLabel]; other dates show only their
 * number and are not exposed to screen readers.
 */
@Immutable
class CalendarDay(
    val dateLabel: String,
    val key: Int? = null,
    val mark: NovenaMark? = null,
    val markLabel: String? = null,
    val spokenLabel: String? = null,
)

/** One line of the list shown instead of the grid: "7월 3일 (금) · 1일째 · 환희의 신비" + the mark. */
@Immutable
class CalendarAgendaRow(
    val key: Int,
    val text: String,
    val mark: NovenaMark,
    val markLabel: String,
    val spokenText: String = text,
)

/**
 * A month for [MonthCalendar], built by the feature (the design system knows no dates).
 *
 * @param weekdayLabels 7 labels, in the order of the week columns.
 * @param weeks rows of 7; null = a blank before the 1st or after the last date.
 * @param agenda the novena's days of this month, for the list form.
 */
@Immutable
class CalendarMonthModel(
    val title: String,
    val weekdayLabels: List<String>,
    val weeks: List<List<CalendarDay?>>,
    val agenda: List<CalendarAgendaRow>,
)

/**
 * A month of a novena (docs/03 §6-6 달력 보기): [CalendarMonthModel.title] as a heading, then a
 * 7-column grid when 48dp cells fit ([monthGridFits]), otherwise a list with one row per novena day.
 * The grid may spill 12dp into each screen margin to fit 48dp cells on 352dp-wide screens.
 *
 * Accessibility: only novena days are focusable (Button, read as their spoken label, selected when
 * [selectedKey]); the weekday row and other dates are visual only.
 *
 * @param forceAgenda always the list (catalog and tests).
 * @param actions what can be done to the day with that key without opening it, offered as
 *   screen-reader custom actions in both forms — as [NovenaCell.actions] are in [NovenaProgress].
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
 * Whether the 7-column grid fits: cells of at least 48dp across [availableWidth] plus the margin
 * spill, and a font scale of at most 1.15× (beyond that the word under the date would wrap).
 */
fun monthGridFits(availableWidth: Dp, fontScale: Float): Boolean =
    fontScale <= 1.15f && (availableWidth + CALENDAR_SPILL) / 7 >= 48.dp

/** 12dp into each 20dp screen margin. */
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

/** A short sample month: the 1st is a Wednesday, the sample run starts on the 3rd. */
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
