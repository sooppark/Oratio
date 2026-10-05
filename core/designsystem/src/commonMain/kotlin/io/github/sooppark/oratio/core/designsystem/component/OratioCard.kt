package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.sooppark.oratio.core.designsystem.OratioElevation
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
