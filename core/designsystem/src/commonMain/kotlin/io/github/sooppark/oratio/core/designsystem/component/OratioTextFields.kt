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

// 디자인 시스템 모양의 평범한 foundation 입력란(docs/03 §6-17). 모두 시맨틱스에 명시적인
// 라벨을 둔다. 그러지 않으면 iOS VoiceOver가 Compose 입력란을 읽지 못할 수 있다(CMP-10207).
// 한국어 IME 동작은 기기에서 확인해야 한다.

/** 숫자만(숫자는 IME로 조합하지 않는다). */
private val DigitsOnly = InputTransformation {
    if (!asCharSequence().all { it.isDigit() }) revertAllChanges()
}

/**
 * 숫자 키보드로 입력하는 최대 [maxDigits]자리 숫자이며 높이는 48dp 이상이다. [label]은
 * 스크린 리더가 읽는 말이다. 키보드의 완료 키(Android)는 초점을 지우고, iOS 숫자
 * 패드에는 그 키가 없어 입력란 옆을 탭하면 지워진다([OratioScrollingScreen]).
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
 * 여러 줄(최소 [minLines])의 자유 입력 영역이며 최대 [maxChars]자이고, 비어 있는 동안에는
 * [placeholder]를 보여 준다. [label]은 스크린 리더가 읽는 말이다.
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

/** paperRaised 위의 inkSubtle 윤곽(상호작용 경계, 3:1), 최소 48dp. */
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
