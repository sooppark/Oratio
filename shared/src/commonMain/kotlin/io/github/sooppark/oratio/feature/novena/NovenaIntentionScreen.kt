package io.github.sooppark.oratio.feature.novena

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.mvi.CollectEffects
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioButtonVariant
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen

@Composable
internal fun NovenaIntentionRoute(graph: AppGraph, novenaId: Long, onBack: () -> Unit, onDone: () -> Unit) {
    val viewModel = viewModel { NovenaIntentionViewModel(graph.novenas, novenaId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            NovenaIntentionEffect.Saved -> onDone()
            NovenaIntentionEffect.NavigateBack -> onBack()
        }
    }
    NovenaIntentionScreen(state.initialText, viewModel::onIntent)
}

/** 지향 메모 (design §5-5): the whole memo, stored on this device only. */
@Composable
internal fun NovenaIntentionScreen(initialText: String?, onIntent: (NovenaIntentionIntent) -> Unit) {
    val theme = OratioTheme
    OratioScrollingScreen(title = NovenaCopy.INTENTION_TITLE, onBack = { onIntent(NovenaIntentionIntent.BackClicked) }) {
        if (initialText == null) return@OratioScrollingScreen
        // Created once the stored text is known, then kept (saveable) while the user edits.
        val field: TextFieldState = rememberTextFieldState(initialText)
        IntentionField(field, minLines = 5)
        OratioText(NovenaCopy.INTENTION_PRIVACY, theme.typography.bodyMedium, color = theme.colors.inkMuted)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
            OratioButton(NovenaCopy.SAVE, onClick = { onIntent(NovenaIntentionIntent.SaveClicked(field.text.toString())) }, modifier = Modifier.fillMaxWidth())
            if (initialText.isNotEmpty()) {
                OratioButton(NovenaCopy.CLEAR_MEMO, onClick = { onIntent(NovenaIntentionIntent.SaveClicked(null)) }, modifier = Modifier.fillMaxWidth(), variant = OratioButtonVariant.Text)
            }
        }
    }
}

@Preview
@Composable
private fun NovenaIntentionFilledPreview() = OratioPreview {
    NovenaIntentionScreen(initialText = "직접 쓴 자리표시 지향 메모예요.", onIntent = {})
}

@Preview
@Composable
private fun NovenaIntentionEmptyDarkPreview() = OratioPreview(darkTheme = true) {
    NovenaIntentionScreen(initialText = "", onIntent = {})
}
