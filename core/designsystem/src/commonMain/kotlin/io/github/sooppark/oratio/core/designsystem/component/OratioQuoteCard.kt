package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * 인용 카드(docs/03 §6-18): 작은 [label], 인용문 [text](기도문 본문 서체), 오른쪽 아래 출처 [source].
 * 스크린 리더는 세 줄을 한 번에 읽는다.
 */
@Composable
fun OratioQuoteCard(text: String, source: String, modifier: Modifier = Modifier, label: String? = null) {
    val theme = OratioTheme
    OratioCard(modifier.semantics(mergeDescendants = true) {}) {
        label?.let { OratioText(it, theme.typography.caption, color = theme.colors.inkMuted) }
        OratioText(text, theme.typography.prayerBody, modifier = Modifier.padding(vertical = theme.spacing.xxs))
        OratioText(
            "— $source",
            theme.typography.caption.copy(textAlign = TextAlign.End),
            color = theme.colors.inkMuted,
            modifier = Modifier.fillMaxWidth(),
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
        modifier = Modifier.fillMaxWidth().padding(16.dp),
    )
}

@Preview
@Composable
private fun OratioQuoteCardDarkPreview() = OratioPreview(darkTheme = true) {
    OratioQuoteCard(text = "다크 테마의 인용문이에요.", source = "지은이", modifier = Modifier.fillMaxWidth().padding(16.dp))
}
