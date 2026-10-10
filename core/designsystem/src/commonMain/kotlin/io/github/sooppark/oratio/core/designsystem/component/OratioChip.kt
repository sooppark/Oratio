package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * Choice chip (docs/03 §6-8): pill, at least 48dp tall.
 *
 * Selected = accent outline + accentContainer + a check mark; unselected = inkSubtle outline on
 * paperRaised. The container alone is nearly invisible (1.11–1.17:1 against paper), so the check
 * mark always carries the state.
 *
 * Accessibility: the label is the only text read; the check mark and [swatch] are decorative.
 * With [Role.RadioButton] (default; put the chips in a `Modifier.selectableGroup()`) or
 * [Role.Tab] the chip is selectable (selected / not selected); with [Role.Checkbox] or
 * [Role.Switch] it is toggleable (checked / not checked) for multi-choice groups.
 *
 * @param swatch an optional colour dot before the label (the label must still name the colour).
 */
@Composable
fun OratioChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    swatch: Color? = null,
    enabled: Boolean = true,
    role: Role = Role.RadioButton,
) {
    val theme = OratioTheme
    val colors = theme.colors
    val shape = theme.shapes.pill
    val content = when {
        !enabled -> colors.inkSubtle
        selected -> colors.onAccentContainer
        else -> colors.ink
    }
    val selection = if (role == Role.Checkbox || role == Role.Switch) {
        Modifier.toggleable(value = selected, enabled = enabled, role = role, onValueChange = { onClick() })
    } else {
        Modifier.selectable(selected = selected, enabled = enabled, role = role, onClick = onClick)
    }
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = theme.spacing.minTouchTarget)
            .clip(shape)
            .background(if (selected) colors.accentContainer else colors.paperRaised, shape)
            .border(1.dp, if (selected && enabled) colors.accent else colors.inkSubtle, shape)
            .then(selection)
            .padding(horizontal = theme.spacing.md, vertical = theme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
    ) {
        if (selected) OratioIconImage(OratioIcon.Check, contentDescription = null, tint = content, size = 18.dp)
        swatch?.let {
            Box(Modifier.size(14.dp).background(it, shape).border(1.dp, colors.inkSubtle, shape))
        }
        OratioText(label, theme.typography.label, color = content)
    }
}

@Preview
@Composable
private fun OratioChipPreview() = OratioPreview {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioChip("선택됨", selected = true, onClick = {})
        OratioChip("선택 안 됨", selected = false, onClick = {})
        OratioChip("색 견본", selected = false, onClick = {}, swatch = Color(0xFF2E7D32))
        OratioChip("비활성", selected = false, onClick = {}, enabled = false)
    }
}

@Preview
@Composable
private fun OratioChipDarkPreview() = OratioPreview(darkTheme = true) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioChip("선택됨", selected = true, onClick = {})
        OratioChip("선택 안 됨", selected = false, onClick = {})
    }
}
