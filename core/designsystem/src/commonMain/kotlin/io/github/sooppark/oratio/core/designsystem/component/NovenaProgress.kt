package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioColors
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.generated.resources.Res
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_check
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_download
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_history
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_radio_button_unchecked
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_remove
import io.github.sooppark.oratio.core.designsystem.generated.resources.icon_today
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * How one day of a 54-day or 9-day novena looks (docs/03 §6-6). Every mark is a colour **and** an
 * icon **and** a visible word, so no state depends on colour alone (docs/02 §8-4).
 */
enum class NovenaMark {
    /** 완료 — accent fill, check. */
    Done,

    /** 보충 — accent container with a 2dp accent outline, history arrow. */
    MadeUp,

    /** 가져옴 — sunken paper, download arrow. */
    Imported,

    /** 미완료 — paper with a dashed outline, dash. */
    Missed,

    /** 오늘 — raised paper with a 3dp accent outline, calendar icon. */
    Today,

    /** 예정 — paper, empty circle. */
    Upcoming,
}

/**
 * One day cell.
 *
 * @param dayLabel the big number ("12").
 * @param markLabel the visible state word ("완료").
 * @param spokenLabel everything a screen reader says for the cell, e.g. "12일째, 8월 3일 월요일,
 *   청원, 고통의 신비, 미완료". The visible number, icon and word are not read separately.
 * @param actions what can be done to the day without opening it (screen-reader custom actions).
 */
@Immutable
class NovenaCell(
    val day: Int,
    val dayLabel: String,
    val markLabel: String,
    val spokenLabel: String,
    val mark: NovenaMark,
    val actions: List<NovenaCellAction> = emptyList(),
)

/** A custom accessibility action of a [NovenaCell] (e.g. "그날 바쳤어요"). */
@Immutable
class NovenaCellAction(val label: String, val onAction: () -> Unit)

/** [actions] as screen-reader custom actions (none when empty): a day's cell in the grid or the calendar. */
internal fun SemanticsPropertyReceiver.offer(actions: List<NovenaCellAction>) {
    if (actions.isEmpty()) return
    customActions = actions.map { action ->
        CustomAccessibilityAction(action.label) {
            action.onAction()
            true
        }
    }
}

/**
 * A titled group of cells (청원 days, 감사 days). [title] is a heading; [spokenTitle] is what a
 * screen reader says for it when the visible title has symbols ("청원 · 1–27일째" →
 * "청원, 1일째부터 27일째까지").
 */
@Immutable
class NovenaCellSection(
    val title: String,
    val cells: List<NovenaCell>,
    val supporting: String? = null,
    val spokenTitle: String = title,
)

/**
 * 54칸 (or 9칸) view of a novena (docs/03 §6-6): the [sections] as grids of day cells that keep
 * at least 48dp at every width and font scale ([novenaGridColumns]). Cell heights wrap their
 * content, never clip it.
 *
 * Accessibility: each cell is one Button node read as its [NovenaCell.spokenLabel], selected when
 * it is [selectedDay], with [openLabel] as its click action and the cell's custom actions.
 */
@Composable
fun NovenaProgress(
    sections: List<NovenaCellSection>,
    selectedDay: Int?,
    onDayClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    openLabel: String = "자세히 보기",
) {
    val theme = OratioTheme
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = novenaGridColumns(maxWidth, fontScale)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.lg)) {
            sections.forEach { section ->
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
                    OratioText(
                        section.title,
                        theme.typography.titleMedium,
                        Modifier.clearAndSetSemantics {
                            heading()
                            contentDescription = section.spokenTitle
                        },
                    )
                    section.supporting?.let { OratioText(it, theme.typography.bodyMedium, color = theme.colors.inkMuted) }
                    section.cells.chunked(columns).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(CELL_GAP),
                        ) {
                            row.forEach { cell ->
                                NovenaDayCell(
                                    cell = cell,
                                    selected = cell.day == selectedDay,
                                    openLabel = openLabel,
                                    onClick = { onDayClick(cell.day) },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

/** The marks with their words, as plain text (icons are decorative). */
@Composable
fun NovenaLegend(labels: Map<NovenaMark, String>, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
    ) {
        labels.forEach { (mark, label) -> NovenaMarkBadge(mark, label) }
    }
}

/** A mark inline — its icon and [label] in the mark's colours — for panels, lists and the legend. Read as [label]. */
@Composable
fun NovenaMarkBadge(mark: NovenaMark, label: String, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    val style = novenaMarkStyle(mark, theme.colors)
    val shape = theme.shapes.pill
    Row(
        modifier = modifier
            .clip(shape)
            .background(style.fill, shape)
            .markOutline(style, shape)
            .padding(horizontal = theme.spacing.xs, vertical = theme.spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.xxs),
    ) {
        MarkIcon(mark, style.icon, 16.dp)
        OratioText(label, theme.typography.caption, color = style.content)
    }
}

/**
 * Columns of the 54칸 grid for [availableWidth] and the system [fontScale], keeping every cell at
 * least 48dp wide with [CELL_GAP] between cells: 9 (≥ 464dp), 6 (≥ 308dp), else 3; at a large
 * font 3 (> 1.15×) or 2 (> 2.0×), so the word under the number never clips. Thresholds are
 * estimates from the type sizes (to be checked on devices at 1.15 / 1.3 / 2.0 and iOS AX5).
 */
fun novenaGridColumns(availableWidth: Dp, fontScale: Float): Int = when {
    fontScale > 2.0f -> 2
    fontScale > 1.15f -> 3
    availableWidth >= gridWidth(9) -> 9
    availableWidth >= gridWidth(6) -> 6
    else -> 3
}

/** Width that [columns] cells of 48dp with [CELL_GAP] between them need. */
private fun gridWidth(columns: Int): Dp = MIN_CELL * columns + CELL_GAP * (columns - 1)

/** Gap between grid cells. */
internal val CELL_GAP: Dp = 4.dp

private val MIN_CELL: Dp = 48.dp

/** One day: number, icon and word in the mark's colours; a 2dp ink ring around it when selected. */
@Composable
internal fun NovenaDayCell(
    cell: NovenaCell,
    selected: Boolean,
    openLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = OratioTheme
    val style = novenaMarkStyle(cell.mark, theme.colors)
    val shape = theme.shapes.small
    Column(
        modifier = modifier
            .defaultMinSize(minWidth = theme.spacing.minTouchTarget, minHeight = theme.spacing.minTouchTarget)
            // Outermost, so this node's semantics are exactly these (and the texts inside are not read again).
            .clearAndSetSemantics {
                contentDescription = cell.spokenLabel
                role = Role.Button
                this.selected = selected
                onClick(label = openLabel) {
                    onClick()
                    true
                }
                offer(cell.actions)
            }
            .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onClick)
            .border(SELECTION_RING, if (selected) theme.colors.ink else Color.Transparent, shape)
            .padding(SELECTION_RING)
            .clip(shape)
            .background(style.fill, shape)
            .markOutline(style, shape)
            .padding(horizontal = 1.dp, vertical = theme.spacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        OratioText(
            cell.dayLabel,
            theme.typography.label.copy(fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
            color = style.content,
        )
        MarkIcon(cell.mark, style.icon, 16.dp)
        OratioText(cell.markLabel, theme.typography.caption.copy(textAlign = TextAlign.Center), color = style.content)
    }
}

private val SELECTION_RING: Dp = 2.dp

@Composable
private fun MarkIcon(mark: NovenaMark, tint: Color, size: Dp) {
    Image(
        painter = painterResource(mark.icon),
        contentDescription = null,
        modifier = Modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

/** Colours of a mark in the current theme. Role colours only — no new hex values (docs/03 §2). */
@Immutable
internal class NovenaMarkStyle(
    val fill: Color,
    /** Number and word. */
    val content: Color,
    val icon: Color,
    val outline: Color,
    val outlineWidth: Dp,
    val dashed: Boolean,
)

internal fun novenaMarkStyle(mark: NovenaMark, colors: OratioColors): NovenaMarkStyle = when (mark) {
    NovenaMark.Done -> NovenaMarkStyle(colors.accent, colors.onAccent, colors.onAccent, colors.accent, 1.dp, dashed = false)
    NovenaMark.MadeUp -> NovenaMarkStyle(
        colors.accentContainer,
        colors.onAccentContainer,
        colors.onAccentContainer,
        colors.accent,
        2.dp,
        dashed = false,
    )
    NovenaMark.Imported -> NovenaMarkStyle(colors.paperSunken, colors.inkMuted, colors.inkMuted, colors.line, 1.dp, dashed = false)
    NovenaMark.Missed -> NovenaMarkStyle(colors.paper, colors.inkMuted, colors.inkMuted, colors.inkSubtle, 1.dp, dashed = true)
    NovenaMark.Today -> NovenaMarkStyle(colors.paperRaised, colors.ink, colors.accent, colors.accent, 3.dp, dashed = false)
    NovenaMark.Upcoming -> NovenaMarkStyle(colors.paper, colors.inkMuted, colors.inkSubtle, colors.line, 1.dp, dashed = false)
}

/** Marks whose outline carries the state (so it must stand out at 3:1); the others are decorative. */
internal val NovenaMark.outlineCarriesState: Boolean
    get() = this == NovenaMark.Done || this == NovenaMark.MadeUp || this == NovenaMark.Missed || this == NovenaMark.Today

internal val NovenaMark.icon: DrawableResource
    get() = when (this) {
        NovenaMark.Done -> Res.drawable.icon_check
        NovenaMark.MadeUp -> Res.drawable.icon_history
        NovenaMark.Imported -> Res.drawable.icon_download
        NovenaMark.Missed -> Res.drawable.icon_remove
        NovenaMark.Today -> Res.drawable.icon_today
        NovenaMark.Upcoming -> Res.drawable.icon_radio_button_unchecked
    }

/** The mark's outline: solid, or dashed for 미완료. */
internal fun Modifier.markOutline(style: NovenaMarkStyle, shape: Shape): Modifier =
    if (!style.dashed) {
        border(style.outlineWidth, style.outline, shape)
    } else {
        drawBehind {
            val stroke = style.outlineWidth.toPx()
            val radius = 8.dp.toPx()
            drawRoundRect(
                color = style.outline,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
            )
        }
    }

private fun previewCell(day: Int, mark: NovenaMark, word: String) =
    NovenaCell(day, "$day", word, "${day}일째, $word", mark)

private val PreviewSections = listOf(
    NovenaCellSection(
        title = "예시 구간 · 1–9일째",
        cells = listOf(
            previewCell(1, NovenaMark.Imported, "가져옴"),
            previewCell(2, NovenaMark.Done, "완료"),
            previewCell(3, NovenaMark.Done, "완료"),
            previewCell(4, NovenaMark.MadeUp, "보충"),
            previewCell(5, NovenaMark.Missed, "미완료"),
            previewCell(6, NovenaMark.Today, "오늘"),
            previewCell(7, NovenaMark.Upcoming, "예정"),
            previewCell(8, NovenaMark.Upcoming, "예정"),
            previewCell(9, NovenaMark.Upcoming, "예정"),
        ),
    ),
)

private val PreviewLegend = linkedMapOf(
    NovenaMark.Done to "완료",
    NovenaMark.MadeUp to "보충",
    NovenaMark.Imported to "가져옴",
    NovenaMark.Missed to "미완료",
    NovenaMark.Today to "오늘",
    NovenaMark.Upcoming to "예정",
)

@Preview
@Composable
private fun NovenaProgressPreview() = OratioPreview {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NovenaProgress(PreviewSections, selectedDay = 6, onDayClick = {})
        NovenaLegend(PreviewLegend)
    }
}

@Preview
@Composable
private fun NovenaProgressDarkPreview() = OratioPreview(darkTheme = true) {
    NovenaProgress(PreviewSections, selectedDay = null, onDayClick = {}, modifier = Modifier.padding(16.dp))
}

@Preview(fontScale = 2f)
@Composable
private fun NovenaProgressLargeFontPreview() = OratioPreview {
    NovenaProgress(PreviewSections, selectedDay = 6, onDayClick = {}, modifier = Modifier.padding(16.dp))
}
