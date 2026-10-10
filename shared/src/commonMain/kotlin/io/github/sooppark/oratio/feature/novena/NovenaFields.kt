package io.github.sooppark.oratio.feature.novena

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.sooppark.oratio.core.data.novena.NovenaRules
import io.github.sooppark.oratio.core.designsystem.component.OratioTextArea

/**
 * 지향 메모: 여러 줄, 최대 [NovenaRules.INTENTION_MAX_CHARS]자,
 * 비어 있을 때는 자리 표시 글. 기기에만 보관한다.
 */
@Composable
internal fun IntentionField(state: TextFieldState, minLines: Int, modifier: Modifier = Modifier) {
    OratioTextArea(
        state = state,
        label = NovenaCopy.INTENTION_FIELD,
        placeholder = NovenaCopy.INTENTION_PLACEHOLDER,
        maxChars = NovenaRules.INTENTION_MAX_CHARS,
        minLines = minLines,
        modifier = modifier,
    )
}
