package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.oratioColors

/** [LiturgicalDayHeader]가 그날을 얼마나 강하게 드러낼지(docs/03 §6-1 상태). */
enum class LiturgicalDayEmphasis {
    /** 기념 없는 평일이나 주일: 날짜 라벨이 제목이다. */
    Ordinary,

    /** 축일이나 기념일: 기념 이름이 제목이고 날짜 라벨이 그 아래에 온다. */
    Celebration,

    /** 대축일: 기념 이름을 prayerDisplay 크기(세리프 28/40)로 보여 준다. */
    Solemnity,
}

/**
 * 오늘 화면의 맨 위: 전례일(docs/03 §6-1).
 *
 * 색 견본과 "[seasonLabel] · [colorLabel]"([rankLabel] 태그 포함), [emphasis]가 고른 제목,
 * 선택적인 둘째 줄과 [devotionNote]를 보여 준다.
 *
 * 접근성: [devotionNote]를 뺀 전부가 제목 노드 하나이며 설명은
 * [liturgicalDayHeaderSpokenLabel]이다. 스크린 리더가 그날을 한 구절로 읽는다. 색 견본은
 * 장식이고, 색은 항상 글로도 이름을 밝힌다. [devotionNote]는 별도의 글 노드로 남는다.
 *
 * @param colorLabel 그날 전례색의 이름(기념일은 그 기념일 고유의 색). 예: 녹색.
 * @param colorAccent 색 견본의 색 = 그날의 전례색. 테마 강조색이 아니다.
 *   기념일에는 테마가 시기의 색을 유지하고 색 견본이 기념일의 색을 보여 준다(§3-3).
 * @param dayLabel 예: 연중 제26주간 월요일.
 * @param celebration 그날 기념의 이름(있을 때).
 * @param rankLabel 예: 대축일 / 축일 / 기념일.
 * @param devotionNote 성월 문구(devotional-month line).
 */
@Composable
fun LiturgicalDayHeader(
    seasonLabel: String,
    colorLabel: String,
    colorAccent: OratioAccent,
    modifier: Modifier = Modifier,
    dayLabel: String? = null,
    celebration: String? = null,
    rankLabel: String? = null,
    devotionNote: String? = null,
    emphasis: LiturgicalDayEmphasis = LiturgicalDayEmphasis.Ordinary,
) {
    val theme = OratioTheme
    val colors = theme.colors
    val typography = theme.typography
    val spoken = remember(seasonLabel, colorLabel, dayLabel, celebration, rankLabel) {
        liturgicalDayHeaderSpokenLabel(seasonLabel, colorLabel, dayLabel, celebration, rankLabel)
    }
    val swatch = oratioColors(colorAccent, colors.isDark, colors.isHighContrast).accent
    val celebrationName = celebration?.takeIf { it.isNotBlank() }
    val day = dayLabel?.takeIf { it.isNotBlank() }
    val celebrationIsTitle = emphasis != LiturgicalDayEmphasis.Ordinary && celebrationName != null
    // 시기는 이미 첫 줄에 있으므로 제목으로 되풀이하지 않는다.
    val title = if (celebrationIsTitle) celebrationName else day ?: celebrationName
    val secondLine = if (celebrationIsTitle || day == null) day else celebrationName
    val titleStyle = if (celebrationIsTitle && emphasis == LiturgicalDayEmphasis.Solemnity) {
        // prayerDisplay를 1.0×로 쓴다. 머리글은 UI 글이므로 앱 안 기도문 배율을 적용하지 않는다(§4-3).
        typography.prayerDisplay.copy(fontSize = 28.sp, lineHeight = 40.sp)
    } else {
        typography.titleLarge
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {
                    heading()
                    contentDescription = spoken
                },
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xxs),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(theme.spacing.xxs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(14.dp)
                        .background(swatch, theme.shapes.pill)
                        .border(1.dp, colors.inkSubtle, theme.shapes.pill),
                )
                OratioText("$seasonLabel · $colorLabel", typography.label, color = colors.inkMuted)
                rankLabel?.takeIf { it.isNotBlank() }?.let { rank ->
                    OratioText(
                        text = rank,
                        style = typography.caption,
                        color = colors.inkMuted,
                        modifier = Modifier
                            .border(1.dp, colors.inkSubtle, theme.shapes.pill)
                            .padding(horizontal = theme.spacing.xs, vertical = 1.dp),
                    )
                }
            }
            title?.let { OratioText(it, titleStyle) }
            secondLine?.let {
                OratioText(it, if (celebrationIsTitle) typography.bodyMedium else typography.bodyLarge, color = colors.inkMuted)
            }
        }
        devotionNote?.takeIf { it.isNotBlank() }?.let {
            OratioText(it, typography.bodyMedium, color = colors.inkMuted)
        }
    }
}

/**
 * [LiturgicalDayHeader]를 스크린 리더가 읽는 구절: 주어진 부분을 표시 순서대로
 * ", "로 이은 것이며 비었거나 null인 부분은 건너뛰고 U+2060은 지운다.
 *
 * 예: ("연중 시기", "녹색", "연중 제26주간 월요일", null, null) → "연중 시기, 녹색, 연중 제26주간 월요일".
 */
fun liturgicalDayHeaderSpokenLabel(
    seasonLabel: String,
    colorLabel: String,
    dayLabel: String?,
    celebration: String?,
    rankLabel: String?,
): String =
    listOf(seasonLabel, colorLabel, dayLabel, celebration, rankLabel)
        .mapNotNull { part -> part?.let { KoreanLineBreak.removeWordJoiners(it).trim() }?.takeIf { it.isNotEmpty() } }
        .joinToString(", ")

@Preview
@Composable
private fun LiturgicalDayHeaderOrdinaryPreview() = OratioPreview {
    LiturgicalDayHeader(
        seasonLabel = "연중 시기",
        colorLabel = "녹색",
        colorAccent = OratioAccent.Green,
        dayLabel = "연중 제26주간 토요일",
        devotionNote = "자리표시 성월 안내예요.",
    )
}

@Preview
@Composable
private fun LiturgicalDayHeaderCelebrationPreview() = OratioPreview(accent = OratioAccent.Gold) {
    LiturgicalDayHeader(
        seasonLabel = "연중 시기",
        colorLabel = "백색",
        colorAccent = OratioAccent.Gold,
        dayLabel = "연중 제27주간 수요일",
        celebration = "자리표시 기념일 이름",
        rankLabel = "기념일",
        emphasis = LiturgicalDayEmphasis.Celebration,
    )
}

@Preview
@Composable
private fun LiturgicalDayHeaderSolemnityDarkPreview() = OratioPreview(accent = OratioAccent.Red, darkTheme = true) {
    LiturgicalDayHeader(
        seasonLabel = "연중 시기",
        colorLabel = "홍색",
        colorAccent = OratioAccent.Red,
        dayLabel = "연중 제25주일",
        celebration = "자리표시 대축일 이름",
        rankLabel = "대축일",
        emphasis = LiturgicalDayEmphasis.Solemnity,
    )
}
