package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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

@Preview
@Composable
private fun OratioSectionHeaderPreview() = OratioPreview {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OratioSectionHeader("제목만 있어요")
        OratioSectionHeader("설명도 있어요", supporting = "직접 쓴 자리표시 설명이에요.")
    }
}

@Preview
@Composable
private fun OratioSectionHeaderDarkPreview() = OratioPreview(darkTheme = true) {
    OratioSectionHeader("다크 테마", Modifier.padding(16.dp), supporting = "직접 쓴 자리표시 설명이에요.")
}
