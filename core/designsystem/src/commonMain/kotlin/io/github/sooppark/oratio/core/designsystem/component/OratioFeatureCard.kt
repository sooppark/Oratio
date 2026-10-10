package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
