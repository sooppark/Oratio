package io.github.sooppark.oratio.feature.novena

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.then
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.data.novena.NovenaRules
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

// The app's first text inputs (F3). Plain foundation fields in the design system's look. Each has
// an explicit label in semantics: iOS VoiceOver may not read a Compose text field otherwise
// (CMP-10207). Korean IME behaviour is a device check (review S3).

/** Digits only (numbers are never composed by an IME). */
private val DigitsOnly = InputTransformation {
    if (!asCharSequence().all { it.isDigit() }) revertAllChanges()
}

/**
 * A 1–2 digit number with the numeric keyboard, at least 48dp tall. [label] is what screen readers say for it.
 * The keyboard's Done key (Android) clears focus; the iOS number pad has none, so a tap beside the
 * field does it there (OratioScrollingScreen).
 */
@Composable
internal fun NumberField(state: TextFieldState, label: String, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    val focusManager = LocalFocusManager.current
    BasicTextField(
        state = state,
        modifier = modifier.width(72.dp).semantics { contentDescription = label },
        inputTransformation = DigitsOnly.then(InputTransformation.maxLength(2)),
        textStyle = theme.typography.bodyLarge.copy(color = theme.colors.ink, textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        onKeyboardAction = KeyboardActionHandler { focusManager.clearFocus() },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(theme.colors.accent),
        decorator = { field -> FieldFrame { field() } },
    )
}

/**
 * The intention memo (지향 메모): several lines, at most [NovenaRules.INTENTION_MAX_CHARS]
 * characters, a placeholder while empty. Kept on the device only.
 */
@Composable
internal fun IntentionField(state: TextFieldState, minLines: Int, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = NovenaCopy.INTENTION_FIELD },
        inputTransformation = InputTransformation.maxLength(NovenaRules.INTENTION_MAX_CHARS),
        textStyle = theme.typography.bodyLarge.copy(color = theme.colors.ink),
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = minLines),
        cursorBrush = SolidColor(theme.colors.accent),
        decorator = { field ->
            FieldFrame {
                if (state.text.isEmpty()) {
                    OratioText(NovenaCopy.INTENTION_PLACEHOLDER, theme.typography.bodyLarge, color = theme.colors.inkMuted)
                }
                field()
            }
        },
    )
}

/** inkSubtle outline (an interactive boundary, 3:1) on paperRaised, 48dp minimum. */
@Composable
private fun FieldFrame(content: @Composable () -> Unit) {
    val theme = OratioTheme
    val shape = theme.shapes.small
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = theme.spacing.minTouchTarget)
            .background(theme.colors.paperRaised, shape)
            .border(1.dp, theme.colors.inkSubtle, shape)
            .padding(horizontal = theme.spacing.sm, vertical = theme.spacing.xs),
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}
