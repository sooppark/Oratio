package io.github.sooppark.oratio.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * Text primitive of the design system. Use it for every Korean display string (docs/03 §4-4).
 *
 * With [keepKoreanWords] on (the default) it draws [KoreanLineBreak.insertWordJoiners] of [text],
 * so lines break only between words (어절), never between syllables. Semantics always carry
 * [text] without any U+2060, tagged with the style's locale, so screen readers and copy never see
 * the joiners. Semantics set through [modifier] are applied on top: `heading()` is kept, and
 * `clearAndSetSemantics {}` hides the text from accessibility.
 *
 * @param color overrides the style colour when specified.
 * @param keepKoreanWords false draws [text] as given (only for before/after comparisons).
 */
@Composable
fun OratioText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    keepKoreanWords: Boolean = true,
) {
    val display = remember(text, keepKoreanWords) { oratioTextDisplay(text, keepKoreanWords) }
    val semantics = remember(text, style.localeList) { oratioTextSemantics(text, style.localeList) }
    BasicText(
        text = display,
        // Same layout node as the text: replaces its semantics (the display string) with the original.
        modifier = modifier.clearAndSetSemantics { this.text = semantics },
        style = if (color.isSpecified) style.copy(color = color) else style,
        overflow = overflow,
        maxLines = maxLines,
    )
}

/** The string [OratioText] draws. */
internal fun oratioTextDisplay(text: String, keepKoreanWords: Boolean): String =
    if (keepKoreanWords) KoreanLineBreak.insertWordJoiners(text) else text

/** The semantics text of [OratioText]: [text] without U+2060, tagged with [localeList] when given. */
internal fun oratioTextSemantics(text: String, localeList: LocaleList?): AnnotatedString {
    val plain = KoreanLineBreak.removeWordJoiners(text)
    return if (localeList == null) AnnotatedString(plain) else AnnotatedString(plain, SpanStyle(localeList = localeList))
}

@Preview
@Composable
private fun OratioTextPreview() = OratioPreview {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioText("제목 스타일이에요", OratioTheme.typography.titleLarge)
        OratioText("본문 스타일이에요. 한국어는 어절 사이에서만 줄이 바뀌도록 직접 쓴 자리표시 문장을 길게 이어 놓았어요.", OratioTheme.typography.bodyLarge)
        OratioText("보조 글자예요", OratioTheme.typography.caption, color = OratioTheme.colors.inkMuted)
    }
}

@Preview
@Composable
private fun OratioTextDarkPreview() = OratioPreview(darkTheme = true) {
    OratioText("다크 테마의 본문이에요.", OratioTheme.typography.bodyLarge, Modifier.padding(16.dp))
}
