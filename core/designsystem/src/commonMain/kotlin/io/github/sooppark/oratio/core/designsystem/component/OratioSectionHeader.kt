package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * Section title (titleMedium, heading) with an optional [supporting] line (bodyMedium, inkMuted).
 */
@Composable
fun OratioSectionHeader(title: String, modifier: Modifier = Modifier, supporting: String? = null) {
    val theme = OratioTheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xxs)) {
        OratioText(title, theme.typography.titleMedium, Modifier.semantics { heading() })
        supporting?.let { OratioText(it, theme.typography.bodyMedium, color = theme.colors.inkMuted) }
    }
}
