package io.github.sooppark.oratio.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.component.OratioSectionHeader
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// Building blocks of DesignCatalog only. Product components live in the `component` package (docs/03 §6).
// All text goes through OratioText, so Korean breaks only between words (docs/03 §4-4).

@Composable
internal fun SectionTitle(title: String) {
    OratioSectionHeader(title, Modifier.padding(top = OratioTheme.spacing.md))
}

@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    OratioText(text, theme.typography.caption, modifier, color = theme.colors.inkMuted)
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
        OratioText(
            text = label,
            style = theme.typography.bodyLarge,
            modifier = Modifier.weight(1f).clearAndSetSemantics {},
        )
        StepButton(symbol = "−", description = "$label 줄이기", enabled = canDecrease, onClick = onDecrease)
        OratioText(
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
            // clickable merges descendants into the button node; the description is its only label.
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        // The symbol is visual only; the button is announced by [description] alone (docs/06 §6-7).
        OratioText(symbol, theme.typography.titleLarge, Modifier.clearAndSetSemantics {}, color = content)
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
        OratioText("$text ${formatRatio(contrastRatio(content, surface))}", theme.typography.label, color = content)
    }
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
