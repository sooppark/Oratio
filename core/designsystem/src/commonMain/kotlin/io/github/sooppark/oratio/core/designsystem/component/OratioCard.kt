package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioElevation
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * Card (docs/03 §5): paperRaised, medium (12dp) corners, a 1dp line border instead of a shadow,
 * 16dp padding, children 8dp apart. It does not fill the width by itself — pass
 * `Modifier.fillMaxWidth()` for full-width cards. Not clickable; put buttons inside.
 */
@Composable
fun OratioCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val theme = OratioTheme
    Column(
        modifier = modifier
            .border(OratioElevation.CardBorder, theme.colors.line, theme.shapes.medium)
            .background(theme.colors.paperRaised, theme.shapes.medium)
            .padding(theme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        content = content,
    )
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
