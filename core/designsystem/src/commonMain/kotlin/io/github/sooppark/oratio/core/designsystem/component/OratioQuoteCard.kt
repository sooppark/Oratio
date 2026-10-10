package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.OratioElevation
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import kotlin.random.Random

/**
 * 인용 카드(docs/03 §6-18): 작은 [label], 인용문 [text](기도문 본문 서체), 오른쪽 아래 출처 [source].
 * 스크린 리더는 세 줄을 한 번에 읽는다.
 *
 * [backgroundSeed]가 있으면 카드 바탕에 강조색(그날의 전례색)의 부드러운 빛 번짐을 그린다.
 * 같은 seed는 같은 모양이다. 번짐은 겹쳐도 [QuoteGlowMaxAlpha]를 넘지 않아 글자 대비가 유지되고,
 * 고대비 모드에서는 그리지 않는다.
 */
@Composable
fun OratioQuoteCard(
    text: String,
    source: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    backgroundSeed: Int? = null,
) {
    val theme = OratioTheme
    val colors = theme.colors
    val glow = backgroundSeed?.takeUnless { colors.isHighContrast }
    // OratioCard와 같은 모양이지만, 번짐을 종이 위·글자 아래에 그려야 해서 틀을 직접 짠다.
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .border(OratioElevation.CardBorder, colors.line, theme.shapes.medium)
            .clip(theme.shapes.medium)
            .background(colors.paperRaised)
            .then(if (glow != null) Modifier.drawBehind { drawQuoteGlow(glow, colors.accent) } else Modifier)
            .padding(horizontal = theme.spacing.md, vertical = theme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
    ) {
        label?.let { OratioText(it, theme.typography.caption, color = colors.inkMuted) }
        OratioText(text, theme.typography.prayerBody, modifier = Modifier.padding(vertical = theme.spacing.xxs))
        OratioText(
            "— $source",
            theme.typography.caption.copy(textAlign = TextAlign.End),
            color = colors.inkMuted,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 번짐 하나의 가장 진한 불투명도. */
internal const val QuoteGlowAlpha: Float = 0.08f

/** 번짐 수. */
internal const val QuoteGlowCount: Int = 3

/** 번짐이 모두 한 점에 겹쳤을 때의 불투명도(대비 테스트가 이 값으로 최악의 바탕을 만든다). */
internal val QuoteGlowMaxAlpha: Float = 1f - (1f - QuoteGlowAlpha).let { a -> a * a * a }

/** [seed]로 자리와 크기를 정한 [QuoteGlowCount]개의 둥근 빛 번짐. */
private fun DrawScope.drawQuoteGlow(seed: Int, accent: Color) {
    val random = Random(seed)
    val reach = maxOf(size.width, size.height)
    repeat(QuoteGlowCount) {
        val center = Offset(size.width * random.nextFloat(), size.height * random.nextFloat())
        val radius = reach * (0.35f + 0.45f * random.nextFloat())
        drawCircle(
            brush = Brush.radialGradient(listOf(accent.copy(alpha = QuoteGlowAlpha), Color.Transparent), center, radius),
            radius = radius,
            center = center,
        )
    }
}

@Preview
@Composable
private fun OratioQuoteCardPreview() = OratioPreview {
    OratioQuoteCard(
        text = "직접 쓴 자리표시 인용문이에요. 두 줄이 넘어가도 자연스럽게 줄이 바뀌어요.",
        source = "지은이, 『책 이름』",
        label = "오늘의 한 말씀",
        backgroundSeed = 7,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
    )
}

@Preview
@Composable
private fun OratioQuoteCardVioletDarkPreview() = OratioPreview(accent = OratioAccent.Violet, darkTheme = true) {
    OratioQuoteCard(text = "다크 테마의 인용문이에요.", source = "지은이", backgroundSeed = 3, modifier = Modifier.fillMaxWidth().padding(16.dp))
}

@Preview
@Composable
private fun OratioQuoteCardPlainPreview() = OratioPreview {
    OratioQuoteCard(text = "배경 없는 인용문이에요.", source = "지은이", modifier = Modifier.fillMaxWidth().padding(16.dp))
}
