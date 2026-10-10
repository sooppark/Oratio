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
 * F2 기도 화면(`RosaryPrayingKey`). 묵주기도를 바치는 동안 앱이 앞에 있으면 화면을 켜 둔다.
 * 떠날 때, 완료했을 때, 백그라운드로 갈 때 해제한다.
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
 * 상단 바 → 컨트롤 줄 하나(한 알 되돌리기) → 그 아래 전부를 차지하는 [BeadCounter].
 *
 * 카운터는 모든 글자 크기에서 창의 60% 이상을 유지한다(docs/02 §8-3 결정). 그 위 영역은 40%로 제한하고,
 * 아주 큰 글자가 더 필요하면 스크롤한다. 접근성 순서: 뒤로, 묵주기도(제목), 한 알 되돌리기, 그리고 "다음 알" 버튼 하나.
 */
@Composable
internal fun RosaryPrayingScreen(state: RosaryPrayingUiState, onIntent: (RosaryPrayingIntent) -> Unit) {
    val onBack = { onIntent(RosaryPrayingIntent.BackClicked) }
    val theme = OratioTheme
    // Android: 모든 이동과 완료를 안내한다(TalkBack이 live region을 속도 제한하고 끊는다).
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

/** 창의 나머지 영역. 스크롤하며 내용은 가로 가운데 정렬한다. */
@Composable
private fun ColumnScope.FillingColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/**
 * 나타날 때 안내한다. 주어졌으면 [announce]로(Android — 카운터가 사라지면 TalkBack이 포커스를 뒤로로 옮기고
 * 그 음성이 live region의 메시지를 끊는다, docs/09 §8), 아니면 새 live region으로(CMP iOS는 이를 안내로 보낸다).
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
