package com.soo.oratio.core.designsystem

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
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified

/**
 * 디자인 시스템의 글 기본 요소다. 한국어 표시 문자열에는 모두 이것을 쓴다(docs/03 §4-4).
 *
 * [keepKoreanWords]가 켜져 있으면(기본값) [text]에 [KoreanLineBreak.insertWordJoiners]를 적용해 그리므로
 * 줄은 어절 사이에서만 바뀌고 음절 사이에서는 바뀌지 않는다. 시맨틱스에는 항상 U+2060이 없는 [text]를
 * 스타일의 로캘과 함께 실어, 스크린 리더와 복사가 joiner를 보지 않게 한다.
 * [modifier]로 지정한 시맨틱스는 그 위에 적용된다. `heading()`은 유지되고
 * `clearAndSetSemantics {}`는 글을 접근성에서 숨긴다.
 *
 * @param color 지정하면 스타일의 색을 덮어쓴다.
 * @param keepKoreanWords false면 [text]를 그대로 그린다(보정 전후 비교용으로만 쓴다).
 * @param restLineIndent 지정하면 줄(`\n`)마다 문단을 나누고, 화면 폭 때문에 꺾인 줄만 이만큼 들여 쓴다(기도문).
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
    restLineIndent: TextUnit = TextUnit.Unspecified,
) {
    val display = remember(text, keepKoreanWords) { oratioTextDisplay(text, keepKoreanWords) }
    val semantics = remember(text, style.localeList) { oratioTextSemantics(text, style.localeList) }
    BasicText(
        text = if (restLineIndent.isSpecified) hangingParagraphs(display, restLineIndent) else AnnotatedString(display),
        // 글과 같은 레이아웃 노드: 시맨틱스(표시 문자열)를 원문으로 바꾼다.
        modifier = modifier.clearAndSetSemantics { this.text = semantics },
        style = if (color.isSpecified) style.copy(color = color) else style,
        overflow = overflow,
        maxLines = maxLines,
    )
}

/**
 * [text]의 줄(`\n`)마다 따로 문단을 만들고, 화면 폭 때문에 꺾인 줄만 [restLine]만큼 들여 쓴다.
 * `TextIndent`만 주면 iOS(Skia)는 `\n` 뒤의 새 줄까지 들여 쓰므로 줄마다 `ParagraphStyle`을 건다.
 * 행간: 기본 `LineHeightStyle`은 문단의 첫 줄 위·마지막 줄 아래 여백을 잘라 내므로(Trim.Both), 한 줄짜리 문단이
 * 이어지면 행간이 모두 사라진다. 그래서 문단마다 잘라 내지 않고(Trim.None) 가운데 정렬한다.
 */
internal fun hangingParagraphs(text: String, restLine: TextUnit): AnnotatedString =
    buildAnnotatedString {
        text.split('\n').forEach { line ->
            withStyle(
                ParagraphStyle(textIndent = TextIndent(restLine = restLine), lineHeightStyle = KeepLeading),
            ) { append(line) }
        }
    }

private val KeepLeading = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/** [OratioText]가 그리는 문자열. */
internal fun oratioTextDisplay(text: String, keepKoreanWords: Boolean): String =
    if (keepKoreanWords) KoreanLineBreak.insertWordJoiners(text) else text

/** [OratioText]의 시맨틱스 글: U+2060을 뺀 [text]이며, [localeList]가 있으면 로캘을 붙인다. */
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
