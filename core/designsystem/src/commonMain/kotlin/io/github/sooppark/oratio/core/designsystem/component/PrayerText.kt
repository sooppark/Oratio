package io.github.sooppark.oratio.core.designsystem.component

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/** [PrayerText] 블록의 종류(docs/03 §6-2). 종류마다 기도문 스타일과 라벨이 정해져 있다(§4-2). */
enum class PrayerTextBlockType {
    /** 기도 제목 — prayerDisplay, 제목 의미. */
    Title,

    /** 지시문(예: 바칠 기도 이름) — 작은 산세리프, 강조색. */
    Rubric,

    /** 선창(기도서의 ○) — 라벨 "선창" + prayerBody. */
    Versicle,

    /** 응답(기도서의 ●) — 라벨 "응답" + 색을 입힌 바탕 + prayerResponse. */
    Response,

    /** 다 함께(기도서의 ◎) — 라벨 "함께" + 색을 입힌 바탕 + prayerResponse. */
    Together,

    /** 성호를 그으며(기도서의 ╋) — 라벨 "성호" + prayerBody. */
    Sign,

    /** 본문 — prayerBody. */
    Body,
}

/** [PrayerText]가 그리는 한 덩어리. 도메인 타입을 모르는 표시용 값이다. */
@Immutable
data class PrayerTextBlock(val type: PrayerTextBlockType, val text: String)

/**
 * 기도문을 블록 종류별로 기도서처럼 보여 준다(docs/03 §6-2).
 *
 * - 선창·응답·함께·성호는 왼쪽 라벨 칸에 이름을 적고, 글은 오른쪽 칸에 둔다. 그래서 줄이 바뀌어도
 *   둘째 줄이 라벨 아래로 밀리지 않고 글 첫머리에 맞춰진다.
 * - 신자가 바치는 응답·함께는 강조색을 옅게 입힌 바탕과 테두리로 구별한다. 색만이 아니라
 *   라벨 글자와 굵기로도 구별한다(색만으로 상태를 나타내지 않는다).
 * - 지시문은 작은 산세리프 강조색 글자로, 기도문과 섞이지 않게 한다.
 * - 블록 종류가 바뀌는 곳(본문 ↔ 선창·응답, 지시문 앞뒤)은 간격을 더 둔다.
 * - 글자 크기와 줄 높이는 테마의 기도문 배율(`prayerScale`)을 따른다(§4-3). 고정 높이가 없어 최대
 *   배율에서도 내용에 맞춰 늘어난다.
 * - 스크린 리더는 글을 읽고 라벨을 상태로 덧붙인다(예: "…, 응답"). 보이는 라벨은 두 번 읽지 않게 숨긴다.
 * - 복사·공유·텍스트 선택은 없다. `LazyColumn`이 아니라 `Column`이다(CMP-10735).
 */
@Composable
fun PrayerText(
    blocks: List<PrayerTextBlock>,
    modifier: Modifier = Modifier,
    responseLabel: String = "응답",
) {
    val theme = OratioTheme
    Column(modifier.fillMaxWidth()) {
        blocks.forEachIndexed { index, block ->
            if (index > 0) Spacer(Modifier.height(gapBefore(blocks[index - 1].type, block.type)))
            when (block.type) {
                PrayerTextBlockType.Title ->
                    OratioText(block.text, theme.typography.prayerDisplay, Modifier.semantics { heading() })
                PrayerTextBlockType.Rubric -> RubricLine(block.text)
                PrayerTextBlockType.Versicle -> LabeledLine("선창", block.text, emphasized = false)
                PrayerTextBlockType.Response -> LabeledLine(responseLabel, block.text, emphasized = true)
                PrayerTextBlockType.Together -> LabeledLine("함께", block.text, emphasized = true)
                PrayerTextBlockType.Sign -> LabeledLine("성호", block.text, emphasized = false)
                PrayerTextBlockType.Body -> OratioText(block.text, theme.typography.prayerBody)
            }
        }
    }
}

/** 이어지는 선창·응답 쌍은 촘촘하게, 종류가 크게 바뀌는 곳은 넉넉하게 띄운다. */
@Composable
private fun gapBefore(previous: PrayerTextBlockType, current: PrayerTextBlockType): Dp {
    val spacing = OratioTheme.spacing
    val dialogue = setOf(
        PrayerTextBlockType.Versicle, PrayerTextBlockType.Response,
        PrayerTextBlockType.Together, PrayerTextBlockType.Sign,
    )
    return when {
        previous == PrayerTextBlockType.Rubric -> spacing.xs
        current == PrayerTextBlockType.Rubric -> spacing.xl
        previous in dialogue && current in dialogue -> spacing.xs
        else -> spacing.lg
    }
}

/** 라벨 칸 + 글 칸. [emphasized]면 응답·함께처럼 옅은 강조색 바탕과 테두리를 둔다. */
@Composable
private fun LabeledLine(label: String, text: String, emphasized: Boolean) {
    val theme = OratioTheme
    val colors = theme.colors
    val shape = theme.shapes.small
    val container = if (emphasized) colors.accentContainer else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(container, shape)
            .then(if (emphasized) Modifier.border(1.dp, colors.accent.copy(alpha = 0.25f), shape) else Modifier)
            .padding(vertical = if (emphasized) theme.spacing.xs else 0.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.widthIn(min = 52.dp).padding(start = theme.spacing.xs, top = theme.spacing.xxs),
            contentAlignment = Alignment.TopStart,
        ) {
            OratioText(
                label,
                theme.typography.label.copy(
                    color = colors.accent,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Start,
                ),
                // 눈에 보이는 라벨은 장식이다. 스크린 리더에는 글의 상태로 한 번만 알린다.
                Modifier.clearAndSetSemantics {},
            )
        }
        OratioText(
            text,
            if (emphasized) theme.typography.prayerResponse else theme.typography.prayerBody,
            Modifier.weight(1f).padding(end = theme.spacing.xs).semantics { stateDescription = label },
        )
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
    PrayerTextBlock(PrayerTextBlockType.Sign, "자리표시 성호 문장입니다."),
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
