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
import io.github.sooppark.oratio.app.mvi.CollectEffects
import io.github.sooppark.oratio.app.mvi.DiscardPendingEffectsOnLeave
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
 * F2 묵주기도 시작 화면. `RosaryKey(mystery)`의 목적지이다. [onPray]는 기도 화면을 연다.
 * 시작이나 이어 하기를 쓴 뒤에만 호출한다.
 */
@Composable
internal fun RosaryStartRoute(graph: AppGraph, mystery: RosaryMystery?, onPray: () -> Unit, onBack: () -> Unit) {
    val viewModel = viewModel {
        RosaryStartViewModel(graph.today, graph.rosary, graph.prayerRecords, graph.haptics, requested = mystery)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(RosaryStartIntent.ScreenResumed)
        onPauseOrDispose { }
    }
    // [onPray]는 사용자가 기도 탭에 머무는 동안에만 기도 화면을 연다(openPraying). 탭을 바꾼 뒤 도착한
    // 효과는 버리며, 저장된 위치는 이 화면에서 기다린다.
    DiscardPendingEffectsOnLeave(viewModel)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RosaryStartEffect.OpenPraying -> onPray()
            RosaryStartEffect.NavigateBack -> onBack()
        }
    }
    RosaryStartScreen(state, viewModel::onIntent)
}

/**
 * 이어 하기 카드(진행 중인 묵주기도가 있을 때) → "오늘 바쳤어요" 카드 → 묶음 칩과 시작 버튼 →
 * 진동 스위치 → 순서 안내. 스크롤하며, 큰 글자에서는 모든 부분이 줄바꿈한다(칩은 한 줄에 늘어놓은
 * 알약이 아니라 너비를 다 쓰는 행이다).
 *
 * @param state 불러오는 동안(몇 밀리초)은 null이며 바만 그린다.
 */
@Composable
internal fun RosaryStartScreen(state: RosaryStartUiState?, onIntent: (RosaryStartIntent) -> Unit) {
    OratioScrollingScreen(title = RosaryCopy.TITLE, onBack = { onIntent(RosaryStartIntent.BackClicked) }, verticalSpacing = OratioTheme.spacing.lg) {
        if (state == null) return@OratioScrollingScreen
        state.resume?.let { ResumeCardView(it) { onIntent(RosaryStartIntent.ResumeClicked) } }
        state.prayedTitle?.let { PrayedCard(it) }
        SetSection(state, onIntent)
        OratioToggle(
            label = RosaryCopy.HAPTICS_LABEL,
            checked = state.hapticsEnabled && state.hapticsAvailable,
            onCheckedChange = { onIntent(RosaryStartIntent.HapticsChanged(it)) },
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
private fun SetSection(state: RosaryStartUiState, onIntent: (RosaryStartIntent) -> Unit) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        OratioSectionHeader(state.setTitle, supporting = state.setSupporting)
        state.boundaryNote?.let { OratioText(it, theme.typography.bodyMedium, color = theme.colors.inkMuted) }
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
            state.choices.forEach { choice ->
                OratioChip(choice.label, choice.selected, onClick = { onIntent(RosaryStartIntent.MysteryChosen(choice.mystery)) }, modifier = Modifier.fillMaxWidth())
            }
        }
        val confirmation = state.confirmation
        if (confirmation == null) {
            OratioButton(
                text = state.startLabel,
                onClick = { onIntent(RosaryStartIntent.StartClicked) },
                modifier = Modifier.fillMaxWidth(),
                variant = if (state.progress == null) OratioButtonVariant.Primary else OratioButtonVariant.Secondary,
            )
        } else {
            // 대화상자 대신 인라인 확인(iOS에서 포커스가 튀지 않는다, CMP-9333). 나타날 때 안내한다.
            OratioText(confirmation, theme.typography.bodyLarge, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            OratioButton(RosaryCopy.CONFIRM_YES, { onIntent(RosaryStartIntent.StartClicked) }, Modifier.fillMaxWidth())
            OratioButton(
                RosaryCopy.CONFIRM_NO,
                { onIntent(RosaryStartIntent.NewStartCancelled) },
                Modifier.fillMaxWidth(),
                variant = OratioButtonVariant.Secondary,
            )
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
    RosaryStartScreen(previewStartState(), onIntent = {})
}

@Preview
@Composable
private fun RosaryStartResumePreview() = OratioPreview {
    RosaryStartScreen(previewStartState(progress = PreviewOldProgress), onIntent = {})
}

@Preview
@Composable
private fun RosaryStartConfirmPreview() = OratioPreview {
    RosaryStartScreen(previewStartState(progress = PreviewProgress, confirming = true), onIntent = {})
}

@Preview
@Composable
private fun RosaryStartPrayedDarkPreview() = OratioPreview(darkTheme = true) {
    RosaryStartScreen(previewStartState(prayedToday = true), onIntent = {})
}

@Preview
@Composable
private fun RosaryStartLoadingPreview() = OratioPreview {
    RosaryStartScreen(null, onIntent = {})
}
