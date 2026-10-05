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
