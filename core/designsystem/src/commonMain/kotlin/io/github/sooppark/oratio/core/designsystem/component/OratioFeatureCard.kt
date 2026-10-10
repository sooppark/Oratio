package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * A feature entry card (docs/03 §6-17): the feature's name (a heading, so screen readers can jump
 * between cards), one line about it, optional [status] such as progress, and one full-width
 * action button. Fills the width.
 */
@Composable
fun OratioFeatureCard(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    status: @Composable ColumnScope.() -> Unit = {},
) {
    val theme = OratioTheme
    OratioCard(modifier.fillMaxWidth()) {
        OratioText(title, theme.typography.titleMedium, Modifier.semantics { heading() })
        OratioText(description, theme.typography.bodyMedium, color = theme.colors.inkMuted)
        status()
        OratioButton(text = actionLabel, onClick = onAction, modifier = Modifier.fillMaxWidth())
    }
}

@Preview
@Composable
private fun OratioFeatureCardPreview() = OratioPreview {
    OratioFeatureCard(
        title = "예시 기도",
        description = "기능을 소개하는 한 줄이에요.",
        actionLabel = "시작하기",
        onAction = {},
        modifier = Modifier.padding(16.dp),
    )
}

@Preview
@Composable
private fun OratioFeatureCardStatusDarkPreview() = OratioPreview(darkTheme = true) {
    OratioFeatureCard(
        title = "진행 중인 기도",
        description = "진행 상태가 있는 카드예요.",
        actionLabel = "이어 하기",
        onAction = {},
        modifier = Modifier.padding(16.dp),
        status = { OratioText("3일째 · 직접 쓴 자리표시 상태", OratioTheme.typography.bodyMedium) },
    )
}
