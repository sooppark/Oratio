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
 * 54일 또는 9일 novena의 하루가 어떻게 보이는지(docs/03 §6-6). 모든 표시는 색, 아이콘,
 * 눈에 보이는 글자를 함께 쓰므로 어떤 상태도 색에만 기대지 않는다(docs/02 §8-4).
 */
enum class NovenaMark {
    /** 완료 — 강조색 채움, 체크. */
    Done,

    /** 보충 — 2dp 강조색 윤곽이 있는 강조 컨테이너, 되돌림 화살표. */
    MadeUp,

    /** 가져옴 — 가라앉은 종이, 내려받기 화살표. */
    Imported,

    /** 미완료 — 점선 윤곽의 종이, 대시. */
    Missed,

    /** 오늘 — 3dp 강조색 윤곽의 떠오른 종이, 달력 아이콘. */
    Today,

    /** 예정 — 종이, 빈 원. */
    Upcoming,
}

/**
 * 하루 칸 하나.
 *
 * @param dayLabel 큰 숫자("12").
 * @param markLabel 눈에 보이는 상태 글("완료").
 * @param spokenLabel 스크린 리더가 칸에 대해 읽는 전부. 예: "12일째, 8월 3일 월요일,
 *   청원, 고통의 신비, 미완료". 보이는 숫자, 아이콘, 글은 따로 읽지 않는다.
 * @param actions 그날을 열지 않고 할 수 있는 일(스크린 리더 사용자 지정 동작).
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

/** [NovenaCell]의 접근성 사용자 지정 동작(예: "그날 바쳤어요"). */
@Immutable
class NovenaCellAction(val label: String, val onAction: () -> Unit)

/** [actions]를 스크린 리더 사용자 지정 동작으로 바꾼다(비어 있으면 없음). 격자나 달력의 하루 칸에 쓴다. */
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
 * 제목이 붙은 칸 묶음(청원 days, 감사 days). [title]은 제목이고, [spokenTitle]은 보이는 제목에
 * 기호가 있을 때("청원 · 1–27일째") 스크린 리더가 읽는 말이다
 * ("청원, 1일째부터 27일째까지").
 */
@Immutable
class NovenaCellSection(
    val title: String,
    val cells: List<NovenaCell>,
    val supporting: String? = null,
    val spokenTitle: String = title,
)

/**
 * novena의 54칸(또는 9칸) 보기(docs/03 §6-6): [sections]를 하루 칸 격자로 보여 주며 어떤 너비와
 * 글자 배율에서도 칸이 48dp 이상이다([novenaGridColumns]). 칸 높이는 내용에 맞추며 내용을 자르지 않는다.
 *
 * 접근성: 칸마다 Button 노드 하나이며 [NovenaCell.spokenLabel]로 읽히고, [selectedDay]이면 선택됨이다.
 * 클릭 동작은 [openLabel]이고 칸의 사용자 지정 동작도 함께 있다.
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

/** 표시와 그 글을 일반 글로 보여 준다(아이콘은 장식이다). */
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

/** 표시 하나를 줄 안에 보여 준다. 표시의 색으로 칠한 아이콘과 [label]이며 패널, 목록, 범례에 쓴다. [label]로 읽힌다. */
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
 * [availableWidth]와 시스템 [fontScale]에 맞춘 54칸 격자의 열 수이며, 칸 사이 [CELL_GAP]을 두고
 * 모든 칸이 48dp 이상이 되게 한다. 9(≥ 464dp), 6(≥ 308dp), 그 밖에는 3이고, 글자가 크면
 * 3(> 1.15×) 또는 2(> 2.0×)라서 숫자 아래 글이 잘리지 않는다. 임계값은
 * 글자 크기에서 구한 추정치이며 기기에서 1.15 / 1.3 / 2.0과 iOS AX5로 확인해야 한다.
 */
fun novenaGridColumns(availableWidth: Dp, fontScale: Float): Int = when {
    fontScale > 2.0f -> 2
    fontScale > 1.15f -> 3
    availableWidth >= gridWidth(9) -> 9
    availableWidth >= gridWidth(6) -> 6
    else -> 3
}

/** 48dp 칸 [columns]개와 그 사이 [CELL_GAP]이 필요로 하는 너비. */
private fun gridWidth(columns: Int): Dp = MIN_CELL * columns + CELL_GAP * (columns - 1)

/** 격자 칸 사이 간격. */
internal val CELL_GAP: Dp = 4.dp

private val MIN_CELL: Dp = 48.dp

/** 하루: 표시의 색으로 칠한 숫자, 아이콘, 글. 선택되면 둘레에 2dp ink 고리가 붙는다. */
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
            // 가장 바깥에 두므로 이 노드의 시맨틱스가 정확히 이것이 된다(안의 글은 다시 읽히지 않는다).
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

/** 현재 테마에서 표시의 색. 역할 색만 쓰며 새 hex 값은 없다(docs/03 §2). */
@Immutable
internal class NovenaMarkStyle(
    val fill: Color,
    /** 숫자와 글. */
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

/** 윤곽이 상태를 나타내는 표시(그래서 3:1로 눈에 띄어야 한다). 나머지는 장식이다. */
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

/** 표시의 윤곽: 실선이며, 미완료는 점선이다. */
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
