package io.github.sooppark.oratio.feature.novena

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.sooppark.oratio.core.data.novena.NovenaRules
import io.github.sooppark.oratio.core.designsystem.component.OratioTextArea

/**
 * The intention memo (지향 메모): several lines, at most [NovenaRules.INTENTION_MAX_CHARS]
 * characters, a placeholder while empty. Kept on the device only.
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
