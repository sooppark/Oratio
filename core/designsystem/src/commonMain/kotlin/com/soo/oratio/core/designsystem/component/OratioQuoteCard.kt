package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme

/**
 * 인용 카드(docs/03 §6-18): 강조색 [label], 인용문 [text](응답 굵기, 기도문 배율 따름), 얇은 구분선, 출처 [source].
 * 카드 면은 [OratioCard]와 같다. 스크린 리더는 세 줄을 한 번에 읽는다.
 * (2026-10-11 개편 전에는 전례색 빛 번짐을 그렸다. 시안의 "장식 없는 면"을 따라 뺐다.)
 */
@Composable
fun OratioQuoteCard(
    text: String,
    source: String,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val theme = OratioTheme
    val colors = theme.colors
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .oratioCardSurface()
            .padding(theme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        label?.let { OratioText(it, theme.typography.label, color = colors.accent) }
        OratioText(text, theme.typography.prayerResponse)
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
        OratioText(source, theme.typography.caption, color = colors.inkMuted)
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
