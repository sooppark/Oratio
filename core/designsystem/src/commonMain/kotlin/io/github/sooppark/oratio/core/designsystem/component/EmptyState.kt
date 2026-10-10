package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * Empty state (docs/03 §6-14): a centred [title] (heading), an inviting [message] and an optional
 * [action] (usually an [OratioButton]). Write the message as an invitation ("~해 볼까요?"),
 * never as guilt.
 */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val theme = OratioTheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = theme.spacing.lg, vertical = theme.spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
    ) {
        OratioText(
            text = title,
            style = theme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            modifier = Modifier.semantics { heading() },
        )
        OratioText(
            text = message,
            style = theme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
            color = theme.colors.inkMuted,
        )
        if (action != null) {
            Column(Modifier.padding(top = theme.spacing.sm)) { action() }
        }
    }
}

@Preview
@Composable
private fun EmptyStatePreview() = OratioPreview {
    EmptyState(
        title = "아직 고른 기도가 없어요",
        message = "직접 쓴 자리표시 안내 문장이에요.",
        action = { OratioButton("기도 고르기", {}, variant = OratioButtonVariant.Secondary) },
    )
}

@Preview
@Composable
private fun EmptyStateDarkPreview() = OratioPreview(darkTheme = true) {
    EmptyState(title = "다크 테마", message = "버튼 없이 안내만 있는 빈 상태예요.")
}
