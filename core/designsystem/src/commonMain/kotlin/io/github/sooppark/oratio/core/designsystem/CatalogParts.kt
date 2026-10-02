package io.github.sooppark.oratio.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// Building blocks of DesignCatalog only. Not product components (docs/03 §6 comes later).

/**
 * Displays [original] with the U+2060 line-break fix when [fixLineBreaks] is on, while
 * accessibility semantics always carry the original text (docs/03 §4-4, §6-2).
 */
@Composable
internal fun CatalogText(
    original: String,
    style: TextStyle,
    fixLineBreaks: Boolean,
    modifier: Modifier = Modifier,
) {
    val display = remember(original, fixLineBreaks) {
        if (fixLineBreaks) KoreanLineBreak.insertWordJoiners(original) else original
    }
    Box(
        modifier.clearAndSetSemantics {
            text = AnnotatedString(original, SpanStyle(localeList = style.localeList))
        },
    ) {
        BasicText(text = display, style = style)
    }
}

@Composable
internal fun SectionTitle(title: String) {
    val theme = OratioTheme
    BasicText(
        text = title,
        style = theme.typography.titleMedium,
        modifier = Modifier
            .padding(top = theme.spacing.md)
            .semantics { heading() },
    )
}

@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    BasicText(text = text, style = theme.typography.caption.copy(color = theme.colors.inkMuted), modifier = modifier)
}

/** Accent chip: selection shown by check mark + text, never by the container colour alone (§2-3). */
@Composable
internal fun AccentChip(
    label: String,
    swatch: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val theme = OratioTheme
    val colors = theme.colors
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = theme.spacing.minTouchTarget)
            .border(1.dp, if (selected) colors.accent else colors.inkSubtle, theme.shapes.pill)
            .background(if (selected) colors.accentContainer else colors.paperRaised, theme.shapes.pill)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = theme.spacing.md, vertical = theme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
    ) {
        Box(Modifier.size(14.dp).background(swatch, theme.shapes.pill).border(1.dp, colors.inkSubtle, theme.shapes.pill))
        BasicText(
            text = if (selected) "✓ $label" else label,
            style = theme.typography.label.copy(color = if (selected) colors.onAccentContainer else colors.ink),
        )
    }
}

/**
 * Full-row switch: label + visible 켜짐/꺼짐 text. The state is announced once, through
 * stateDescription (CMP-10834); the visible state text is kept out of the merged node.
 */
@Composable
internal fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val theme = OratioTheme
    val colors = theme.colors
    val state = if (checked) "켜짐" else "꺼짐"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = theme.spacing.minTouchTarget)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { stateDescription = state },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(text = label, style = theme.typography.bodyLarge, modifier = Modifier.weight(1f))
        BasicText(
            text = state,
            style = theme.typography.label.copy(color = colors.inkMuted),
            modifier = Modifier
                .padding(horizontal = theme.spacing.sm)
                .clearAndSetSemantics {},
        )
        SwitchTrack(checked)
    }
}

@Composable
private fun SwitchTrack(checked: Boolean) {
    val theme = OratioTheme
    val colors = theme.colors
    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 32.dp)
            .background(if (checked) colors.accent else colors.paperRaised, theme.shapes.pill)
            .border(2.dp, if (checked) colors.accent else colors.inkSubtle, theme.shapes.pill)
            .padding(4.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(24.dp).background(if (checked) colors.onAccent else colors.inkSubtle, theme.shapes.pill))
    }
}

/**
 * −/+ stepper with 48dp buttons. The value node carries "label value" and is announced as it
 * changes; the visible label is kept out of semantics so it is not read twice.
 */
@Composable
internal fun Stepper(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val theme = OratioTheme
    Row(
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = theme.spacing.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        BasicText(
            text = label,
            style = theme.typography.bodyLarge,
            modifier = Modifier.weight(1f).clearAndSetSemantics {},
        )
        StepButton(symbol = "−", description = "$label 줄이기", enabled = canDecrease, onClick = onDecrease)
        BasicText(
            text = valueText,
            style = theme.typography.titleMedium,
            modifier = Modifier
                .widthIn(min = 64.dp)
                .semantics {
                    contentDescription = "$label $valueText"
                    liveRegion = LiveRegionMode.Polite
                },
        )
        StepButton(symbol = "+", description = "$label 키우기", enabled = canIncrease, onClick = onIncrease)
    }
}

@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val theme = OratioTheme
    val colors = theme.colors
    // Disabled text uses inkSubtle (WCAG 1.4.3 exemption for inactive components, §2-4).
    val content = if (enabled) colors.ink else colors.inkSubtle
    Box(
        modifier = Modifier
            .sizeIn(minWidth = theme.spacing.minTouchTarget, minHeight = theme.spacing.minTouchTarget)
            .border(1.dp, colors.inkSubtle, theme.shapes.small)
            .background(colors.paperRaised, theme.shapes.small)
            // clickable first: it merges descendants, so the label below joins the button node.
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text = symbol, style = theme.typography.titleLarge.copy(color = content))
    }
}

/** A colour square with a non-text boundary (inkSubtle ≥ 3:1) so paper-coloured swatches stay visible. */
@Composable
internal fun Swatch(color: Color, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    Box(modifier.size(40.dp).background(color, theme.shapes.small).border(1.dp, theme.colors.inkSubtle, theme.shapes.small))
}

/** A filled sample with text drawn in [content] on [surface], labelled with their contrast. */
@Composable
internal fun ContrastSample(text: String, content: Color, surface: Color, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .background(surface, theme.shapes.small)
            .border(1.dp, theme.colors.inkSubtle, theme.shapes.small)
            .padding(horizontal = theme.spacing.sm, vertical = theme.spacing.xs),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(text = "$text ${formatRatio(contrastRatio(content, surface))}", style = theme.typography.label.copy(color = content))
    }
}

@Composable
internal fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val theme = OratioTheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(OratioElevation.CardBorder, theme.colors.line, theme.shapes.medium)
            .background(theme.colors.paperRaised, theme.shapes.medium)
            .padding(theme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
    ) { content() }
}

/** "#RRGGBB" of an opaque colour. */
internal fun Color.hex(): String =
    "#" + (toArgb() and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')

/** "14.17:1" with two decimals. */
internal fun formatRatio(ratio: Double): String {
    val hundredths = (ratio * 100).roundToLong()
    return "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}:1"
}

/** "20.0" with one decimal. */
internal fun formatOneDecimal(value: Float): String {
    val tenths = (value * 10).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}
