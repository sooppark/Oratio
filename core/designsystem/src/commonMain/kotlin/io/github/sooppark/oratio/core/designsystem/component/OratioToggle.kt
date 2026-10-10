package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * Settings switch (docs/03 §6-9): the whole row (≥ 48dp) toggles.
 *
 * On = accent track with the thumb at the end; off = inkSubtle outline with the thumb at the
 * start; the visible 켜짐/꺼짐 text says it in words too.
 *
 * Accessibility: one node with the Switch role, text = [label] (+ [description]) and an explicit
 * state description 켜짐/꺼짐 — iOS VoiceOver does not announce "off" by itself (CMP-10834). The
 * visible state text is not read a second time.
 */
@Composable
fun OratioToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
) {
    val theme = OratioTheme
    val colors = theme.colors
    val typography = theme.typography
    val state = if (checked) "켜짐" else "꺼짐"
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = theme.spacing.minTouchTarget)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { stateDescription = state }
            .padding(vertical = theme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        Column(Modifier.weight(1f)) {
            // Disabled text uses inkSubtle (WCAG 1.4.3 exemption for inactive components, §2-4).
            OratioText(label, typography.bodyLarge, color = if (enabled) colors.ink else colors.inkSubtle)
            description?.let {
                OratioText(it, typography.bodyMedium, color = if (enabled) colors.inkMuted else colors.inkSubtle)
            }
        }
        OratioText(
            text = state,
            style = typography.label,
            color = if (enabled) colors.inkMuted else colors.inkSubtle,
            modifier = Modifier.clearAndSetSemantics {},
        )
        SwitchTrack(checked, enabled)
    }
}

/** 52 × 32 track. Decorative: the row carries the semantics. */
@Composable
private fun SwitchTrack(checked: Boolean, enabled: Boolean) {
    val theme = OratioTheme
    val colors = theme.colors
    val on = if (enabled) colors.accent else colors.inkSubtle
    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 32.dp)
            .background(if (checked) on else colors.paperRaised, theme.shapes.pill)
            .border(2.dp, if (checked) on else colors.inkSubtle, theme.shapes.pill)
            .padding(4.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(24.dp).background(if (checked) colors.onAccent else colors.inkSubtle, theme.shapes.pill))
    }
}

@Preview
@Composable
private fun OratioTogglePreview() = OratioPreview {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioToggle("켜진 항목", checked = true, onCheckedChange = {}, description = "직접 쓴 자리표시 설명이에요.")
        OratioToggle("꺼진 항목", checked = false, onCheckedChange = {})
        OratioToggle("비활성 항목", checked = false, onCheckedChange = {}, enabled = false)
    }
}

@Preview
@Composable
private fun OratioToggleDarkPreview() = OratioPreview(darkTheme = true) {
    OratioToggle("다크 테마", checked = true, onCheckedChange = {}, modifier = Modifier.padding(16.dp))
}
