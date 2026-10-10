package io.github.sooppark.oratio.feature.rosary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.mvi.CollectEffects
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.BeadCounter
import io.github.sooppark.oratio.core.designsystem.component.EmptyState
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioButtonVariant
import io.github.sooppark.oratio.core.designsystem.component.OratioIcon
import io.github.sooppark.oratio.core.designsystem.component.OratioIconImage
import io.github.sooppark.oratio.core.designsystem.component.OratioTopBar
import io.github.sooppark.oratio.platform.KeepScreenOnEffect
import io.github.sooppark.oratio.platform.rememberProgressAnnouncer

/**
 * F2 praying screen (`RosaryPrayingKey`). The display stays on while a rosary is being prayed
 * here and the app is in front; it is released on leaving, on completion and in the background.
 */
@Composable
internal fun RosaryPrayingRoute(graph: AppGraph, onBack: () -> Unit) {
    val viewModel = viewModel { RosaryPrayingViewModel(graph.today, graph.rosary, graph.prayerRecords, graph.haptics) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(RosaryPrayingIntent.ScreenResumed)
        onPauseOrDispose { viewModel.onIntent(RosaryPrayingIntent.ScreenPaused) }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RosaryPrayingEffect.NavigateBack -> onBack()
        }
    }
    if (state is RosaryPrayingUiState.Praying) KeepScreenOnEffect()
    RosaryPrayingScreen(state, viewModel::onIntent)
}

/**
 * Top bar → one controls row (한 알 되돌리기) → the [BeadCounter], which takes everything below.
 *
 * The counter keeps at least 60% of the window at every font size (docs/02 §8-3 결정): the band
 * above it is capped at 40% and scrolls if a very large font needs more. Accessibility order:
 * 뒤로, 묵주기도 (heading), 한 알 되돌리기, then the one "다음 알" button.
 */
@Composable
internal fun RosaryPrayingScreen(state: RosaryPrayingUiState, onIntent: (RosaryPrayingIntent) -> Unit) {
    val onBack = { onIntent(RosaryPrayingIntent.BackClicked) }
    val theme = OratioTheme
    // Android: every move and the completion are announced (TalkBack rate-limits and interrupts live regions).
    val announce = rememberProgressAnnouncer()
    BoxWithConstraints(Modifier.fillMaxSize().background(theme.colors.paper)) {
        val bandMax = maxHeight * BAND_FRACTION
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().heightIn(max = bandMax).verticalScroll(rememberScrollState())) {
                OratioTopBar(title = RosaryCopy.TITLE, onBack = onBack)
                if (state is RosaryPrayingUiState.Praying) {
                    Row(Modifier.padding(horizontal = theme.spacing.screenHorizontal).padding(bottom = theme.spacing.sm)) {
                        OratioButton(RosaryCopy.UNDO, { onIntent(RosaryPrayingIntent.UndoClicked) }, variant = OratioButtonVariant.Secondary, enabled = state.canUndo)
                    }
                }
            }
            when (state) {
                RosaryPrayingUiState.Loading -> Unit
                RosaryPrayingUiState.NoSession -> FillingColumn {
                    EmptyState(
                        title = RosaryCopy.NO_SESSION_TITLE,
                        message = RosaryCopy.NO_SESSION_MESSAGE,
                        action = { OratioButton(RosaryCopy.NO_SESSION_ACTION, onBack, variant = OratioButtonVariant.Secondary) },
                    )
                }
                is RosaryPrayingUiState.Praying -> {
                    Spacer(Modifier.fillMaxWidth().height(1.dp).background(theme.colors.line))
                    BeadCounter(
                        eyebrow = state.eyebrow,
                        title = state.title,
                        position = state.position,
                        prayersLabel = RosaryCopy.PRAYERS_LABEL,
                        prayers = state.prayers,
                        beads = state.beads,
                        stateDescription = state.spokenState,
                        onAdvance = { onIntent(RosaryPrayingIntent.AdvanceTapped) },
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        advanceLabel = state.advanceLabel,
                        advanceActionLabel = state.advanceActionLabel,
                        hint = state.hint,
                        announce = announce,
                        contentPadding = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom).asPaddingValues(),
                    )
                }
                is RosaryPrayingUiState.Completed -> FillingColumn { CompletedView(state, onDone = onBack, announce = announce) }
            }
        }
    }
}

/** The rest of the window, scrolling, content centred horizontally. */
@Composable
private fun ColumnScope.FillingColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/**
 * Announced when it appears: by [announce] where given (Android — the counter disappears, TalkBack
 * moves its focus to 뒤로 and that speech cut a live region's message off, docs/09 §8), otherwise as
 * a new live region (CMP iOS posts it as an announcement).
 */
@Composable
private fun CompletedView(state: RosaryPrayingUiState.Completed, onDone: () -> Unit, announce: ((String) -> Unit)?) {
    val theme = OratioTheme
    val centred = TextAlign.Center
    LaunchedEffect(state.message.spoken) { announce?.invoke(state.message.spoken) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = theme.spacing.screenHorizontal, vertical = theme.spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        OratioIconImage(OratioIcon.Check, contentDescription = null, tint = theme.colors.accent, size = 40.dp)
        OratioText(RosaryCopy.COMPLETED_TITLE, theme.typography.titleLarge.copy(textAlign = centred), Modifier.semantics { heading() })
        OratioText(state.mysteryLabel, theme.typography.bodyLarge.copy(textAlign = centred))
        OratioText(
            text = state.message.text,
            style = theme.typography.bodyLarge.copy(textAlign = centred),
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = state.message.spoken
                if (announce == null) liveRegion = LiveRegionMode.Polite
            },
        )
        OratioButton(RosaryCopy.DONE, onDone, Modifier.fillMaxWidth().padding(top = theme.spacing.md))
    }
}

private const val BAND_FRACTION = 0.4f

@Preview
@Composable
private fun RosaryPrayingStartPreview() = OratioPreview {
    RosaryPrayingScreen(previewPrayingState(stepIndex = 0), onIntent = {})
}

@Preview
@Composable
private fun RosaryPrayingMiddlePreview() = OratioPreview {
    RosaryPrayingScreen(previewPrayingState(stepIndex = 20), onIntent = {})
}

@Preview
@Composable
private fun RosaryPrayingMiddleDarkPreview() = OratioPreview(darkTheme = true) {
    RosaryPrayingScreen(previewPrayingState(stepIndex = 20), onIntent = {})
}

@Preview
@Composable
private fun RosaryPrayingCompletedPreview() = OratioPreview {
    RosaryPrayingScreen(previewCompletedState(), onIntent = {})
}

@Preview
@Composable
private fun RosaryPrayingNoSessionPreview() = OratioPreview {
    RosaryPrayingScreen(RosaryPrayingUiState.NoSession, onIntent = {})
}
