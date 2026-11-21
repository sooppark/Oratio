package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.OratioElevation
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme

/**
 * 카드(docs/03 §5): 회색 캔버스 위의 흰 면(paperRaised), 큰(24dp) 모서리, 테두리 없음, 20dp 안쪽 여백,
 * 자식 간격 12dp. 고대비 모드에서는 경계가 보이도록 테두리(line = inkSubtle, 3:1)를 둔다.
 * 스스로 너비를 채우지 않으므로 전체 너비 카드는 `Modifier.fillMaxWidth()`를 넘긴다. 클릭되지 않으며, 버튼은 안에 둔다.
 */
@Composable
fun OratioCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val theme = OratioTheme
    Column(
        modifier = modifier
            .oratioCardSurface()
            .padding(theme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(theme.spacing.sm),
        content = content,
    )
}

/** [OratioCard]의 면: 흰 바탕과 큰 모서리, 고대비에서만 테두리. 카드 틀을 직접 짜는 컴포넌트가 함께 쓴다. */
@Composable
fun Modifier.oratioCardSurface(): Modifier {
    val theme = OratioTheme
    val shape = theme.shapes.large
    return this
        .then(if (theme.colors.isHighContrast) Modifier.border(OratioElevation.CardBorder, theme.colors.line, shape) else Modifier)
        .clip(shape)
        .background(theme.colors.paperRaised)
}

@Preview
@Composable
private fun OratioCardPreview() = OratioPreview {
    OratioCard(Modifier.fillMaxWidth().padding(16.dp)) {
        OratioText("카드 제목", OratioTheme.typography.titleMedium)
        OratioText("카드 안의 내용이에요. 직접 쓴 자리표시 문장입니다.", OratioTheme.typography.bodyMedium)
    }
}

@Preview
@Composable
private fun OratioCardDarkPreview() = OratioPreview(darkTheme = true) {
    OratioCard(Modifier.fillMaxWidth().padding(16.dp)) {
        OratioText("다크 카드", OratioTheme.typography.titleMedium)
        OratioText("다크 테마에서도 테두리가 보여요.", OratioTheme.typography.bodyMedium)
    }
}
