package io.github.sooppark.oratio.feature.rosary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioButtonVariant
import io.github.sooppark.oratio.core.designsystem.component.OratioCard
import io.github.sooppark.oratio.core.designsystem.component.OratioChip
import io.github.sooppark.oratio.core.designsystem.component.OratioIcon
import io.github.sooppark.oratio.core.designsystem.component.OratioIconImage
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.core.designsystem.component.OratioSectionHeader
import io.github.sooppark.oratio.core.designsystem.component.OratioToggle

/**
 * F2 묵주기도 start screen, the destination of `RosaryKey(mystery)`. [onPray] opens the praying
 * screen; it is called only after the start or resume has been written.
 */
@Composable
internal fun RosaryStartRoute(graph: AppGraph, mystery: RosaryMystery?, onPray: () -> Unit, onBack: () -> Unit) {
    val viewModel = viewModel {
        RosaryStartViewModel(graph.today, graph.rosary, graph.prayerRecords, graph.haptics, requested = mystery)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    RosaryStartScreen(
        state = state,
        actions = RosaryStartActions(
            onResume = { viewModel.resume(onPray) },
            onChoose = viewModel::choose,
            onStart = { viewModel.start(onPray) },
            onCancelNewStart = viewModel::cancelNewStart,
            onHapticsChange = viewModel::setHapticsEnabled,
            onBack = onBack,
        ),
    )
}

internal class RosaryStartActions(
    val onResume: () -> Unit,
    val onChoose: (RosaryMystery) -> Unit,
    val onStart: () -> Unit,
    val onCancelNewStart: () -> Unit,
    val onHapticsChange: (Boolean) -> Unit,
    val onBack: () -> Unit,
)

/**
 * Resume card (when a rosary is in progress) → "prayed today" card → the set chips and the start
 * button → the vibration switch → the order guide. Scrolls; every part wraps at large fonts (the
 * chips are full-width rows, not pills in a line).
 *
 * @param state null while loading (a few milliseconds): only the bar is drawn.
 */
@Composable
internal fun RosaryStartScreen(state: RosaryStartUiState?, actions: RosaryStartActions) {
    OratioScrollingScreen(title = RosaryCopy.TITLE, onBack = actions.onBack, verticalSpacing = OratioTheme.spacing.lg) {
        if (state == null) return@OratioScrollingScreen
        state.resume?.let { ResumeCardView(it, actions.onResume) }
        state.prayedTitle?.let { PrayedCard(it) }
        SetSection(state, actions)
        OratioToggle(
            label = RosaryCopy.HAPTICS_LABEL,
            checked = state.hapticsEnabled && state.hapticsAvailable,
            onCheckedChange = actions.onHapticsChange,
            description = state.hapticsDescription,
            enabled = state.hapticsAvailable,
        )
        OrderGuide(state.orderLines)
    }
}

@Composable
private fun ResumeCardView(card: ResumeCard, onResume: () -> Unit) {
    val theme = OratioTheme
    OratioCard(Modifier.fillMaxWidth()) {
        OratioText(RosaryCopy.RESUME_TITLE, theme.typography.titleMedium, Modifier.semantics { heading() })
        OratioText(card.position, theme.typography.bodyLarge)
        card.dayNote?.let { note ->
            OratioText(
                text = note.text,
                style = theme.typography.bodyMedium,
                modifier = Modifier.clearAndSetSemantics { contentDescription = note.spoken },
                color = theme.colors.inkMuted,
            )
        }
        OratioButton(RosaryCopy.RESUME_ACTION, onResume, Modifier.fillMaxWidth())
    }
}

@Composable
private fun PrayedCard(title: String) {
    val theme = OratioTheme
    OratioCard(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        OratioIconImage(OratioIcon.Check, contentDescription = null, tint = theme.colors.accent)
        OratioText(title, theme.typography.titleMedium)
        OratioText(RosaryCopy.PRAYED_AGAIN, theme.typography.bodyMedium, color = theme.colors.inkMuted)
    }
}

@Composable
private fun SetSection(state: RosaryStartUiState, actions: RosaryStartActions) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        OratioSectionHeader(state.setTitle, supporting = state.setSupporting)
        state.boundaryNote?.let { OratioText(it, theme.typography.bodyMedium, color = theme.colors.inkMuted) }
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
            state.choices.forEach { choice ->
                OratioChip(choice.label, choice.selected, onClick = { actions.onChoose(choice.mystery) }, modifier = Modifier.fillMaxWidth())
            }
        }
        val confirmation = state.confirmation
        if (confirmation == null) {
            OratioButton(
                text = state.startLabel,
                onClick = actions.onStart,
                modifier = Modifier.fillMaxWidth(),
                variant = if (state.progress == null) OratioButtonVariant.Primary else OratioButtonVariant.Secondary,
            )
        } else {
            // Inline confirmation instead of a dialog (no focus jump on iOS, CMP-9333); announced when it appears.
            OratioText(confirmation, theme.typography.bodyLarge, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            OratioButton(RosaryCopy.CONFIRM_YES, actions.onStart, Modifier.fillMaxWidth())
            OratioButton(RosaryCopy.CONFIRM_NO, actions.onCancelNewStart, Modifier.fillMaxWidth(), variant = OratioButtonVariant.Secondary)
        }
        OratioText(RosaryCopy.START_CAPTION, theme.typography.bodyMedium, color = theme.colors.inkMuted)
    }
}

@Composable
private fun OrderGuide(lines: List<Phrase>) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
        OratioSectionHeader(RosaryCopy.ORDER_TITLE, supporting = RosaryCopy.ORDER_NOTE)
        lines.forEach { line ->
            OratioText(line.text, theme.typography.bodyLarge, Modifier.clearAndSetSemantics { contentDescription = line.spoken })
        }
    }
}

@Preview
@Composable
private fun RosaryStartDaySetPreview() = OratioPreview {
    RosaryStartScreen(previewStartState(), PreviewStartActions)
}

@Preview
@Composable
private fun RosaryStartResumePreview() = OratioPreview {
    RosaryStartScreen(previewStartState(progress = PreviewOldProgress), PreviewStartActions)
}

@Preview
@Composable
private fun RosaryStartConfirmPreview() = OratioPreview {
    RosaryStartScreen(previewStartState(progress = PreviewProgress, confirming = true), PreviewStartActions)
}

@Preview
@Composable
private fun RosaryStartPrayedDarkPreview() = OratioPreview(darkTheme = true) {
    RosaryStartScreen(previewStartState(prayedToday = true), PreviewStartActions)
}

@Preview
@Composable
private fun RosaryStartLoadingPreview() = OratioPreview {
    RosaryStartScreen(null, PreviewStartActions)
}
