package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme

/** [PrayerText] 블록의 종류(docs/03 §6-2). 종류마다 기도문 스타일과 기도서 기호·라벨이 정해져 있다(§4-2). */
enum class PrayerTextBlockType {
    /** 기도 제목 — prayerDisplay, 제목 의미. */
    Title,

    /** 지시문(예: 바칠 기도 이름) — 작은 산세리프, 강조색. */
    Rubric,

    /** 선창(기도서의 ○) — "○ 선창" + prayerBody. */
    Versicle,

    /** 응답(기도서의 ●) — "● 응답" + 색을 입힌 바탕 + prayerResponse. */
    Response,

    /** 다 함께(기도서의 ◎) — "◎ 함께" + 색을 입힌 바탕 + prayerResponse. */
    Together,

    /** 사제·주송자 부분(기도서의 ╋·┼·✠) — "✠ 주송" + prayerBody. */
    Leader,

    /** 본문 — prayerBody. */
    Body,
}

/** [PrayerText]가 그리는 한 덩어리. 도메인 타입을 모르는 표시용 값이다. */
@Immutable
data class PrayerTextBlock(val type: PrayerTextBlockType, val text: String)

/**
 * 기도문을 블록 종류별로 기도서처럼 보여 준다(docs/03 §6-2).
 *
 * - 선창·응답·함께·주송은 기도서 기호(○ ● ◎ ✠)와 글자 라벨을 함께 보인다. 기도서에 익숙한 사람은 기호로,
 *   처음 보는 사람은 글자로 알아본다. 기호는 서체마다 모양이 달라 직접 그린다.
 * - 보통은 왼쪽 라벨 칸 + 오른쪽 글 칸이라 줄이 바뀌어도 글 첫머리에 맞춰진다. 실효 배율(시스템 글꼴 배율 ×
 *   기도문 배율)이 [STACKED_LABEL_SCALE] 이상이면 라벨을 글 위 한 줄로 올린다. 큰 글자에서 라벨 칸이
 *   한 줄에 들어갈 글자를 빼앗지 않게 하기 위해서다.
 * - 신자가 바치는 응답·함께는 강조색을 옅게 입힌 상자(16dp 모서리)에 넣고, 라벨을 강조색 알약으로 그린다. 색만이 아니라 기호·라벨 글자와
 *   굵기로도 구별한다(색만으로 상태를 나타내지 않는다). "아멘"처럼 짧은 한 줄은 바탕을 글 길이만큼만 그린다.
 * - 지시문은 작은 산세리프 강조색 글자와 앞의 선으로, 기도문과 섞이지 않게 한다.
 * - 한 줄이 화면 폭을 넘어 꺾여도 들여 쓰지 않는다. 넘친 줄 앞의 빈칸이 잘못된 간격처럼 보여서 뺐다(2026-12-24).
 * - 블록 종류가 바뀌는 곳(본문 ↔ 선창·응답, 지시문 앞뒤)은 간격을 더 두고, 간격도 기도문 배율만큼 늘린다.
 * - 글자 크기와 줄 높이는 테마의 기도문 배율(`prayerScale`)을 따른다(§4-3). 고정 높이가 없어 최대
 *   배율에서도 내용에 맞춰 늘어난다.
 * - 스크린 리더는 글을 읽고 라벨을 상태로 덧붙인다(예: "…, 응답"). 보이는 기호·라벨은 두 번 읽지 않게 숨긴다.
 * - 복사·공유·텍스트 선택은 없다. `LazyColumn`이 아니라 `Column`이다(CMP-10735).
 */
@Composable
fun PrayerText(
    blocks: List<PrayerTextBlock>,
    modifier: Modifier = Modifier,
    responseLabel: String = "응답",
) {
    val theme = OratioTheme
    val stacked = LocalDensity.current.fontScale * theme.prayerScale >= STACKED_LABEL_SCALE
    val gapScale = theme.prayerScale.coerceAtLeast(1f)
    Column(modifier.fillMaxWidth()) {
        blocks.forEachIndexed { index, block ->
            if (index > 0) Spacer(Modifier.height(gapBefore(blocks[index - 1].type, block.type) * gapScale))
            when (block.type) {
                PrayerTextBlockType.Title ->
                    OratioText(block.text, theme.typography.prayerDisplay, Modifier.semantics { heading() })
                PrayerTextBlockType.Rubric -> RubricLine(block.text)
                PrayerTextBlockType.Versicle -> LabeledLine(RoleMark.Open, "선창", block.text, emphasized = false, stacked)
                PrayerTextBlockType.Response -> LabeledLine(RoleMark.Filled, responseLabel, block.text, emphasized = true, stacked)
                PrayerTextBlockType.Together -> LabeledLine(RoleMark.Double, "함께", block.text, emphasized = true, stacked)
                PrayerTextBlockType.Leader -> LabeledLine(RoleMark.Cross, "주송", block.text, emphasized = false, stacked)
                PrayerTextBlockType.Body -> OratioText(block.text, theme.typography.prayerBody.copy(lineHeightStyle = KeepLeading))
            }
        }
    }
}

/** 첫 줄 위·마지막 줄 아래 여백을 잘라 내지 않는다. 기본값(Trim.Both)이면 블록 높이와 라벨 맞춤이 어긋난다. */
private val KeepLeading = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/** 이 실효 배율부터 라벨을 글 위로 올린다. 2.0배 화면에서는 한 줄이 8자 남짓이라 라벨 칸을 둘 수 없다. */
const val STACKED_LABEL_SCALE: Float = 1.5f

/** 이 길이 이하의 한 줄(예: "아멘.")은 바탕을 글 길이만큼만 그린다. */
private const val SHORT_LINE_LENGTH = 6

/** 이어지는 선창·응답 쌍은 촘촘하게, 종류가 크게 바뀌는 곳은 넉넉하게 띄운다. */
@Composable
private fun gapBefore(previous: PrayerTextBlockType, current: PrayerTextBlockType): Dp {
    val spacing = OratioTheme.spacing
    val dialogue = setOf(
        PrayerTextBlockType.Versicle, PrayerTextBlockType.Response,
        PrayerTextBlockType.Together, PrayerTextBlockType.Leader,
    )
    return when {
        previous == PrayerTextBlockType.Rubric -> spacing.xs
        current == PrayerTextBlockType.Rubric -> spacing.xl
        previous in dialogue && current in dialogue -> spacing.xs
        else -> spacing.lg
    }
}

/** 기도서 기호: ○ 선창, ● 응답, ◎ 함께, ✠ 주송. */
private enum class RoleMark { Open, Filled, Double, Cross }

/**
 * 기호 + 라벨 + 글. [emphasized]면 응답·함께처럼 옅은 강조색 바탕과 테두리를 둔다.
 * [stacked]면 기호·라벨을 글 위 한 줄에 둔다.
 */
@Composable
private fun LabeledLine(mark: RoleMark, label: String, text: String, emphasized: Boolean, stacked: Boolean) {
    val theme = OratioTheme
    val colors = theme.colors
    val shape = theme.shapes.medium
    val short = '\n' !in text && text.length <= SHORT_LINE_LENGTH
    // 라이트는 옅은 강조색 면만, 다크·고대비는 면이 종이와 비슷해지므로 윤곽을 더한다.
    val outlined = colors.isDark || colors.isHighContrast
    val frame = Modifier
        .then(if (short) Modifier else Modifier.fillMaxWidth())
        .then(
            if (emphasized) {
                Modifier.background(colors.accentContainer, shape)
                    .then(if (outlined) Modifier.border(1.dp, colors.line, shape) else Modifier)
            } else {
                Modifier
            },
        )
        .padding(vertical = if (emphasized) theme.spacing.sm else 0.dp)
    val body: @Composable (Modifier) -> Unit = { textModifier ->
        OratioText(
            text,
            (if (emphasized) theme.typography.prayerResponse else theme.typography.prayerBody).copy(lineHeightStyle = KeepLeading),
            textModifier.padding(end = theme.spacing.xs).semantics { stateDescription = label },
        )
    }
    if (stacked) {
        Column(frame, verticalArrangement = Arrangement.spacedBy(theme.spacing.xxs)) {
            RoleLabel(mark, label, filled = emphasized, modifier = Modifier.padding(start = theme.spacing.xs))
            body(Modifier.padding(start = theme.spacing.xs))
        }
    } else {
        Row(frame, verticalAlignment = Alignment.Top) {
            Box(Modifier.widthIn(min = 72.dp).padding(start = theme.spacing.xs, top = theme.spacing.xxs, end = theme.spacing.xs)) {
                RoleLabel(mark, label, filled = emphasized)
            }
            body(if (short) Modifier else Modifier.weight(1f))
        }
    }
}

/**
 * 기도서 기호와 라벨 글자. [filled]면(신자가 바치는 응답·함께) 강조색 알약 안에 onAccent로 그린다.
 * 눈에 보이는 장식이라 스크린 리더에는 글의 상태로 한 번만 알린다.
 */
@Composable
private fun RoleLabel(mark: RoleMark, label: String, filled: Boolean, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    val colors = theme.colors
    val content = if (filled) colors.onAccent else colors.accent
    val style = theme.typography.label.copy(color = content, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Start)
    val markSize = with(LocalDensity.current) { style.fontSize.toDp() } * 0.85f
    Row(
        modifier
            .clearAndSetSemantics {}
            .then(
                if (filled) Modifier.background(colors.accent, theme.shapes.pill).padding(horizontal = theme.spacing.xs, vertical = 2.dp) else Modifier,
            ),
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoleMarkIcon(mark, content, Modifier.size(markSize))
        OratioText(label, style)
    }
}

/** 기호를 서체 없이 그린다. 서체에 따라 ◎·✠가 없거나 크기가 제각각이기 때문이다. */
@Composable
private fun RoleMarkIcon(mark: RoleMark, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.14f
        val radius = size.minDimension / 2f
        when (mark) {
            RoleMark.Open -> drawCircle(color, radius - stroke / 2f, style = Stroke(stroke))
            RoleMark.Filled -> drawCircle(color, radius)
            RoleMark.Double -> {
                drawCircle(color, radius - stroke / 2f, style = Stroke(stroke))
                drawCircle(color, radius * 0.45f, style = Stroke(stroke))
            }
            RoleMark.Cross -> {
                val bar = stroke * 1.6f
                drawRect(color, Offset(center.x - bar / 2f, 0f), Size(bar, size.height))
                drawRect(color, Offset(0f, center.y - bar / 2f), Size(size.width, bar))
            }
        }
    }
}

/** 지시문: 강조색 작은 글자와 앞의 짧은 선. */
@Composable
private fun RubricLine(text: String) {
    val theme = OratioTheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
        Box(
            Modifier.width(16.dp).height(2.dp).background(theme.colors.accent).clearAndSetSemantics {},
        )
        OratioText(
            text,
            theme.typography.rubric.copy(color = theme.colors.accent, fontWeight = FontWeight.SemiBold),
        )
    }
}

private val PreviewBlocks = listOf(
    PrayerTextBlock(PrayerTextBlockType.Rubric, "자리표시 지시문"),
    PrayerTextBlock(PrayerTextBlockType.Versicle, "자리표시 선창 문장입니다."),
    PrayerTextBlock(PrayerTextBlockType.Response, "자리표시 응답 문장입니다. 줄이 바뀌어도 글 첫머리에 맞춰져요."),
    PrayerTextBlock(PrayerTextBlockType.Rubric, "자리표시 지시문"),
    PrayerTextBlock(PrayerTextBlockType.Together, "자리표시로 다 함께 바치는 문장입니다."),
    PrayerTextBlock(PrayerTextBlockType.Together, "아멘."),
    PrayerTextBlock(PrayerTextBlockType.Leader, "자리표시 주송 문장입니다."),
    PrayerTextBlock(PrayerTextBlockType.Body, "이 문장은 레이아웃을 확인하려고 직접 쓴 자리표시 본문입니다. 줄이 바뀌는 모습을 보려고 조금 길게 이어 놓았어요."),
)

@Preview
@Composable
private fun PrayerTextPreview() = OratioPreview {
    PrayerText(PreviewBlocks, Modifier.padding(20.dp))
}

@Preview
@Composable
private fun PrayerTextDarkPreview() = OratioPreview(darkTheme = true) {
    PrayerText(PreviewBlocks, Modifier.padding(20.dp))
}

@Preview(fontScale = 2f)
@Composable
private fun PrayerTextLargePreview() = OratioPreview {
    PrayerText(PreviewBlocks, Modifier.padding(20.dp))
}
