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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

// Plain foundation text fields in the design system's look (docs/03 §6-17). Each has an explicit
// label in semantics: iOS VoiceOver may not read a Compose text field otherwise (CMP-10207).
// Korean IME behaviour is a device check.

/** Digits only (numbers are never composed by an IME). */
private val DigitsOnly = InputTransformation {
    if (!asCharSequence().all { it.isDigit() }) revertAllChanges()
}

/**
 * A number of at most [maxDigits] digits with the numeric keyboard, at least 48dp tall. [label] is
 * what screen readers say for it. The keyboard's Done key (Android) clears focus; the iOS number
 * pad has none, so a tap beside the field does it there ([OratioScrollingScreen]).
 */
@Composable
fun OratioNumberField(state: TextFieldState, label: String, modifier: Modifier = Modifier, maxDigits: Int = 2) {
    val theme = OratioTheme
    val focusManager = LocalFocusManager.current
    BasicTextField(
        state = state,
        modifier = modifier.width(72.dp).semantics { contentDescription = label },
        inputTransformation = DigitsOnly.then(InputTransformation.maxLength(maxDigits)),
        textStyle = theme.typography.bodyLarge.copy(color = theme.colors.ink, textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        onKeyboardAction = KeyboardActionHandler { focusManager.clearFocus() },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(theme.colors.accent),
        decorator = { field -> FieldFrame { field() } },
    )
}

/**
 * A free-text area of several lines (at least [minLines]), at most [maxChars] characters, with a
 * [placeholder] while empty. [label] is what screen readers say for it.
 */
@Composable
fun OratioTextArea(
    state: TextFieldState,
    label: String,
    placeholder: String,
    maxChars: Int,
    minLines: Int,
    modifier: Modifier = Modifier,
) {
    val theme = OratioTheme
    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
        inputTransformation = InputTransformation.maxLength(maxChars),
        textStyle = theme.typography.bodyLarge.copy(color = theme.colors.ink),
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = minLines),
        cursorBrush = SolidColor(theme.colors.accent),
        decorator = { field ->
            FieldFrame {
                if (state.text.isEmpty()) {
                    OratioText(placeholder, theme.typography.bodyLarge, color = theme.colors.inkMuted)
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

@Preview
@Composable
private fun OratioNumberFieldPreview() = OratioPreview {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OratioText("월", OratioTheme.typography.bodyLarge)
        OratioNumberField(rememberTextFieldState("7"), label = "월")
        OratioText("일", OratioTheme.typography.bodyLarge)
        OratioNumberField(rememberTextFieldState(), label = "일")
    }
}

@Preview
@Composable
private fun OratioTextAreaPreview() = OratioPreview(darkTheme = true) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioTextArea(rememberTextFieldState(), label = "메모", placeholder = "적고 싶은 말을 적어 보세요", maxChars = 200, minLines = 3)
        OratioTextArea(rememberTextFieldState("직접 쓴 자리표시 메모예요."), label = "메모", placeholder = "", maxChars = 200, minLines = 3)
    }
}
