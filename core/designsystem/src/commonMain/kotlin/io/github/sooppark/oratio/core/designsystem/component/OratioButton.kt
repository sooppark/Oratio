package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/** Visual weight of an [OratioButton] (docs/03 §6-7). */
enum class OratioButtonVariant {
    /** Accent fill + onAccent text: the main action of a screen. */
    Primary,

    /** inkSubtle outline + accent text: secondary actions. */
    Secondary,

    /** Accent text only: low-emphasis actions. */
    Text,
}

/**
 * Button (docs/03 §6-7): at least 48dp tall, Button role, label style text.
 *
 * Icons are decorative (the text says it all). Disabled buttons draw inkSubtle text and outline
 * (WCAG 1.4.3 exemption for inactive components, §2-4) and are announced as disabled.
 * Secondary and Text draw accent text: do not place them on paperSunken in light mode (Rose and
 * Gold fall below 4.5:1 there, §2-4).
 *
 * @param onClickLabel what the action does, when the text alone does not say it (e.g. that a
 *   button opens another app); screen readers read it as the action.
 */
@Composable
fun OratioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: OratioButtonVariant = OratioButtonVariant.Primary,
    leadingIcon: OratioIcon? = null,
    trailingIcon: OratioIcon? = null,
    enabled: Boolean = true,
    onClickLabel: String? = null,
) {
    val theme = OratioTheme
    val colors = theme.colors
    val shape = theme.shapes.medium
    val content = when {
        !enabled -> colors.inkSubtle
        variant == OratioButtonVariant.Primary -> colors.onAccent
        else -> colors.accent
    }
    val container = if (enabled && variant == OratioButtonVariant.Primary) colors.accent else Color.Transparent
    val outline = when {
        variant == OratioButtonVariant.Text -> Color.Transparent
        !enabled -> colors.inkSubtle
        variant == OratioButtonVariant.Primary -> colors.accent
        else -> colors.inkSubtle
    }
    Row(
        modifier = modifier
            .defaultMinSize(minWidth = theme.spacing.minTouchTarget, minHeight = theme.spacing.minTouchTarget)
            .clip(shape)
            .background(container, shape)
            .border(1.dp, outline, shape)
            .clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .padding(
                horizontal = if (variant == OratioButtonVariant.Text) theme.spacing.sm else theme.spacing.lg,
                vertical = theme.spacing.xs,
            ),
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingIcon?.let { OratioIconImage(it, contentDescription = null, tint = content, size = 18.dp) }
        OratioText(text, theme.typography.label.copy(textAlign = TextAlign.Center), color = content)
        trailingIcon?.let { OratioIconImage(it, contentDescription = null, tint = content, size = 18.dp) }
    }
}

@Preview
@Composable
private fun OratioButtonPreview() = OratioPreview {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioButton("묵주기도 시작", onClick = {})
        OratioButton("오늘의 기도 보기", onClick = {}, variant = OratioButtonVariant.Secondary)
        OratioButton("나중에", onClick = {}, variant = OratioButtonVariant.Text)
        OratioButton("준비 중", onClick = {}, enabled = false)
    }
}
