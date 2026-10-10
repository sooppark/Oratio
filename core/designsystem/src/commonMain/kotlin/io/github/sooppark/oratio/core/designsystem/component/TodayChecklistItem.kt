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
import androidx.compose.ui.graphics.Color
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
 * One row of today's prayer checklist (docs/03 §6-4).
 *
 * The whole row (≥ 48dp) toggles. Done is shown by a check mark in a filled box plus the visible
 * [checkedLabel] text — never by colour alone.
 *
 * Accessibility: one node with the Checkbox role, text = [label] (+ [timeLabel] · [detail]) and
 * state description [checkedLabel] / [uncheckedLabel]. The check mark and the visible state text
 * are not read separately.
 *
 * @param label e.g. 삼종기도 (부활 시기엔 부활 삼종기도).
 * @param detail e.g. 54일기도 12일째.
 * @param timeLabel e.g. 정오.
 */
@Composable
fun TodayChecklistItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    timeLabel: String? = null,
    enabled: Boolean = true,
    checkedLabel: String = "완료됨",
    uncheckedLabel: String = "완료 안 됨",
) {
    val theme = OratioTheme
    val colors = theme.colors
    val typography = theme.typography
    val state = if (checked) checkedLabel else uncheckedLabel
    val secondLine = listOfNotNull(timeLabel, detail).filter { it.isNotBlank() }.joinToString(" · ")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = theme.spacing.minTouchTarget)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
            .semantics { stateDescription = state }
            .padding(vertical = theme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        CheckBox(checked, enabled)
        Column(Modifier.weight(1f)) {
            // Disabled text uses inkSubtle (WCAG 1.4.3 exemption for inactive components, §2-4).
            OratioText(label, typography.bodyLarge, color = if (enabled) colors.ink else colors.inkSubtle)
            if (secondLine.isNotEmpty()) {
                OratioText(secondLine, typography.bodyMedium, color = if (enabled) colors.inkMuted else colors.inkSubtle)
            }
        }
        if (checked) {
            OratioText(
                text = checkedLabel,
                style = typography.label,
                color = if (enabled) colors.inkMuted else colors.inkSubtle,
                // Announced once through stateDescription.
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

/** 24dp box: an inkSubtle outline when not done, accent fill + check mark when done. Decorative. */
@Composable
private fun CheckBox(checked: Boolean, enabled: Boolean) {
    val theme = OratioTheme
    val colors = theme.colors
    val shape = theme.shapes.small
    val fill = when {
        !checked -> Color.Transparent
        enabled -> colors.accent
        else -> colors.inkSubtle
    }
    Box(
        modifier = Modifier
            .size(24.dp)
            .background(fill, shape)
            .border(2.dp, if (checked) fill else colors.inkSubtle, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) OratioIconImage(OratioIcon.Check, contentDescription = null, tint = colors.onAccent, size = 20.dp)
    }
}

@Preview
@Composable
private fun TodayChecklistItemPreview() = OratioPreview {
    OratioCard(Modifier.padding(16.dp)) {
        TodayChecklistItem("완료한 기도", checked = true, onCheckedChange = {}, timeLabel = "정오")
        TodayChecklistItem("아직 안 한 기도", checked = false, onCheckedChange = {}, detail = "직접 쓴 자리표시 설명")
        TodayChecklistItem("비활성 항목", checked = false, onCheckedChange = {}, enabled = false)
    }
}

@Preview
@Composable
private fun TodayChecklistItemDarkPreview() = OratioPreview(darkTheme = true) {
    OratioCard(Modifier.padding(16.dp)) {
        TodayChecklistItem("완료한 기도", checked = true, onCheckedChange = {})
        TodayChecklistItem("아직 안 한 기도", checked = false, onCheckedChange = {})
    }
}
