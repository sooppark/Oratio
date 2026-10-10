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

/** How strongly [LiturgicalDayHeader] presents the day (docs/03 §6-1 states). */
enum class LiturgicalDayEmphasis {
    /** Weekday or Sunday without a celebration: the day label is the title. */
    Ordinary,

    /** A feast or memorial: the celebration is the title, the day label below it. */
    Celebration,

    /** A solemnity: the celebration in the prayerDisplay size (serif 28/40). */
    Solemnity,
}

/**
 * Top of the Today screen: the liturgical day (docs/03 §6-1).
 *
 * Shows a colour swatch with "[seasonLabel] · [colorLabel]" (plus a [rankLabel] tag), the title
 * chosen by [emphasis], an optional second line and an optional [devotionNote].
 *
 * Accessibility: everything except [devotionNote] is one heading node whose description is
 * [liturgicalDayHeaderSpokenLabel] — screen readers read the day as one phrase. The swatch is
 * decorative; the colour is always named in text. [devotionNote] stays a separate text node.
 *
 * @param colorLabel the day's liturgical colour name (a memorial's own colour), e.g. 녹색.
 * @param colorAccent the swatch colour = the day's liturgical colour. It is not the theme accent:
 *   on a memorial the theme keeps the season colour while the swatch shows the memorial's (§3-3).
 * @param dayLabel e.g. 연중 제26주간 월요일.
 * @param celebration name of the celebration of the day, if any.
 * @param rankLabel e.g. 대축일 / 축일 / 기념일.
 * @param devotionNote devotional-month line (성월 문구).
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
    // The season already sits on the first line, so it is never repeated as the title.
    val title = if (celebrationIsTitle) celebrationName else day ?: celebrationName
    val secondLine = if (celebrationIsTitle || day == null) day else celebrationName
    val titleStyle = if (celebrationIsTitle && emphasis == LiturgicalDayEmphasis.Solemnity) {
        // prayerDisplay at 1.0×: the header is UI text, so the in-app prayer scale does not apply (§4-3).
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
 * The phrase a screen reader says for [LiturgicalDayHeader]: the given parts in display order,
 * joined with ", " — blank or null parts are skipped, U+2060 is removed.
 *
 * Example: ("연중 시기", "녹색", "연중 제26주간 월요일", null, null) → "연중 시기, 녹색, 연중 제26주간 월요일".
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
