package com.soo.oratio.feature.pray

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soo.oratio.app.AppGraph
import com.soo.oratio.app.mvi.CollectEffects
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme
import com.soo.oratio.core.designsystem.component.EmptyState
import com.soo.oratio.core.designsystem.component.OratioButton
import com.soo.oratio.core.designsystem.component.OratioButtonVariant
import com.soo.oratio.core.designsystem.component.OratioScrollingScreen
import com.soo.oratio.core.designsystem.component.PrayerText
import com.soo.oratio.core.designsystem.component.PrayerTextBlock
import com.soo.oratio.core.designsystem.component.PrayerTextBlockType
import com.soo.oratio.platform.KeepScreenOnEffect

@Composable
internal fun PrayerDetailRoute(graph: AppGraph, prayerId: String, onBack: () -> Unit) {
    val viewModel = viewModel(key = "prayer-detail-$prayerId") { PrayerDetailViewModel(graph.prayers, graph.settings, prayerId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PrayerDetailEffect.NavigateBack -> onBack()
        }
    }
    PrayerDetailScreen(state, viewModel::onIntent)
}

/**
 * 기도 상세(docs/02 §7): 제목이 있는 위 막대와 뒤로 가기, 그 아래 분류와 글자 작게·크게, 기도문 전체. 본문이
 * 앱에 없으면 이름·분류와 안내를 보여 준다. 본문을 보는 동안은 화면이 꺼지지 않는다(기도 중 잠금 해제를 막는다).
 * 복사·공유는 없다. 스크린 리더를 위해 `Column`이다(CMP-10735).
 */
@Composable
internal fun PrayerDetailScreen(state: PrayerDetailUiState, onIntent: (PrayerDetailIntent) -> Unit) {
    val theme = OratioTheme
    val title = when (state) {
        is PrayerDetailUiState.Text -> state.title
        is PrayerDetailUiState.Unavailable -> state.title
        PrayerDetailUiState.Loading, PrayerDetailUiState.NotFound -> ""
    }
    OratioScrollingScreen(title = title, onBack = { onIntent(PrayerDetailIntent.BackClicked) }) {
        when (state) {
            PrayerDetailUiState.Loading -> Unit
            is PrayerDetailUiState.Text -> {
                KeepScreenOnEffect()
                TextHeader(state, onIntent)
                PrayerText(state.blocks)
            }
            is PrayerDetailUiState.Unavailable -> {
                OratioText(state.categoryLabel, theme.typography.caption, color = theme.colors.inkMuted)
                EmptyState(PrayCopy.DETAIL_UNAVAILABLE_TITLE, PrayCopy.DETAIL_UNAVAILABLE_MESSAGE)
            }
            PrayerDetailUiState.NotFound -> EmptyState(PrayCopy.DETAIL_NOT_FOUND_TITLE, PrayCopy.DETAIL_NOT_FOUND_MESSAGE)
        }
    }
}

/** 분류와 글자 작게·크게. 큰 글자에서는 버튼이 다음 줄로 내려간다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TextHeader(state: PrayerDetailUiState.Text, onIntent: (PrayerDetailIntent) -> Unit) {
    val theme = OratioTheme
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        OratioText(state.categoryLabel, theme.typography.caption, color = theme.colors.inkMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            OratioButton(
                PrayCopy.DETAIL_TEXT_SMALLER,
                onClick = { onIntent(PrayerDetailIntent.TextSmallerClicked) },
                variant = OratioButtonVariant.Secondary,
                enabled = state.canShrink,
            )
            OratioText(PrayCopy.detailScale(state.scalePercent), theme.typography.label, color = theme.colors.inkMuted)
            OratioButton(
                PrayCopy.DETAIL_TEXT_LARGER,
                onClick = { onIntent(PrayerDetailIntent.TextLargerClicked) },
                variant = OratioButtonVariant.Secondary,
                enabled = state.canGrow,
            )
        }
    }
}

private val PreviewTextState = PrayerDetailUiState.Text(
    title = "자리표시 기도",
    categoryLabel = "기본 기도",
    blocks = listOf(
        PrayerTextBlock(PrayerTextBlockType.Rubric, "자리표시 지시문입니다."),
        PrayerTextBlock(PrayerTextBlockType.Versicle, "자리표시 선창 문장입니다."),
        PrayerTextBlock(PrayerTextBlockType.Response, "자리표시 응답 문장입니다."),
        PrayerTextBlock(PrayerTextBlockType.Leader, "자리표시 주송 문장입니다."),
        PrayerTextBlock(PrayerTextBlockType.Together, "아멘."),
        PrayerTextBlock(PrayerTextBlockType.Body, "이 문장은 레이아웃을 확인하려고 직접 쓴 자리표시 본문입니다. 줄이 바뀌는 모습을 보려고 조금 길게 이어 놓았어요."),
    ),
)

@Preview
@Composable
private fun PrayerDetailTextPreview() = OratioPreview { PrayerDetailScreen(PreviewTextState, onIntent = {}) }

@Preview
@Composable
private fun PrayerDetailTextDarkPreview() = OratioPreview(darkTheme = true) { PrayerDetailScreen(PreviewTextState, onIntent = {}) }

@Preview(fontScale = 2f)
@Composable
private fun PrayerDetailTextLargePreview() = OratioPreview { PrayerDetailScreen(PreviewTextState, onIntent = {}) }

@Preview
@Composable
private fun PrayerDetailTextMaxScalePreview() = OratioPreview(prayerScale = 2f) {
    PrayerDetailScreen(PreviewTextState.copy(scalePercent = 200), onIntent = {})
}

@Preview
@Composable
private fun PrayerDetailUnavailablePreview() = OratioPreview {
    PrayerDetailScreen(PrayerDetailUiState.Unavailable("자리표시 기도", "때에 맞는 기도"), onIntent = {})
}

@Preview
@Composable
private fun PrayerDetailNotFoundPreview() = OratioPreview(darkTheme = true) {
    PrayerDetailScreen(PrayerDetailUiState.NotFound, onIntent = {})
}

@Preview
@Composable
private fun PrayerDetailLoadingPreview() = OratioPreview { PrayerDetailScreen(PrayerDetailUiState.Loading, onIntent = {}) }
