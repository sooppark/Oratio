package io.github.sooppark.oratio.feature.pray

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.mvi.CollectEffects
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.EmptyState
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.core.designsystem.component.PrayerText
import io.github.sooppark.oratio.core.designsystem.component.PrayerTextBlock
import io.github.sooppark.oratio.core.designsystem.component.PrayerTextBlockType

@Composable
internal fun PrayerDetailRoute(graph: AppGraph, prayerId: String, onBack: () -> Unit) {
    val viewModel = viewModel(key = "prayer-detail-$prayerId") { PrayerDetailViewModel(graph.prayers, prayerId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PrayerDetailEffect.NavigateBack -> onBack()
        }
    }
    PrayerDetailScreen(state, viewModel::onIntent)
}

/**
 * 기도 상세(docs/02 §7): 제목이 있는 위 막대와 뒤로 가기, 그 아래 기도문 전체. 본문이 앱에 없으면
 * 이름·분류와 안내를 보여 준다. 복사·공유는 없다. 스크린 리더를 위해 `Column`이다(CMP-10735).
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
                OratioText(state.categoryLabel, theme.typography.caption, color = theme.colors.inkMuted)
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

private val PreviewTextState = PrayerDetailUiState.Text(
    title = "자리표시 기도",
    categoryLabel = "기본 기도",
    blocks = listOf(
        PrayerTextBlock(PrayerTextBlockType.Rubric, "자리표시 지시문입니다."),
        PrayerTextBlock(PrayerTextBlockType.Versicle, "자리표시 선창 문장입니다."),
        PrayerTextBlock(PrayerTextBlockType.Response, "자리표시 응답 문장입니다."),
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
