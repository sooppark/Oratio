package io.github.sooppark.oratio.feature.rosary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.mvi.CollectEffects
import io.github.sooppark.oratio.app.mvi.DiscardPendingEffectsOnLeave
import io.github.sooppark.oratio.app.navigation.RosaryKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioFeatureCard
import io.github.sooppark.oratio.core.designsystem.component.OratioIcon
import io.github.sooppark.oratio.core.designsystem.component.OratioIconImage

/**
  * 기도 홈의 F2 카드를 ViewModel에 연결한 것: 그날의 신비, 진행 중인 묵주기도
  * (이어서 바치기는 시작 화면을 뒤에 두고 곧바로 기도 화면으로 간다), 또는
  * 오늘 이미 바친 묵주기도.
 */
@Composable
internal fun RosaryHomeRoute(graph: AppGraph, navigator: TabNavigator) {
    val viewModel = viewModel { RosaryHomeViewModel(graph.today, graph.rosary, graph.prayerRecords) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // 기도 화면은 사용자가 기도 탭에 머무는 동안에만 열린다(openRosaryAndPray 참고). 탭을
    // 바꾼 뒤 도착한 효과는 버리며, 사용자가 돌아왔을 때 재생하지 않는다.
    DiscardPendingEffectsOnLeave(viewModel)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RosaryHomeEffect.OpenStart -> navigator.push(RosaryKey())
            RosaryHomeEffect.OpenPraying -> navigator.openRosaryAndPray()
        }
    }
    RosaryHomeCard(state, viewModel::onIntent)
}

/**
  * [state]에 대한 카드(불러오는 동안에는 null: 시작 라벨만 있고 상태는 없다). 기도 홈의 일부이지만
  * 이 기능이 소유하므로 자신의 [RosaryHomeIntent]를 보낸다.
 */
@Composable
internal fun RosaryHomeCard(state: RosaryHomeUiState?, onIntent: (RosaryHomeIntent) -> Unit) {
    OratioFeatureCard(
        title = RosaryCopy.TITLE,
        description = RosaryCopy.HOME_DESCRIPTION,
        actionLabel = state?.actionLabel ?: RosaryCopy.HOME_START,
        onAction = { onIntent(RosaryHomeIntent.ActionClicked) },
        status = { state?.let { RosaryHomeStatus(it) } },
    )
}

@Composable
private fun RosaryHomeStatus(state: RosaryHomeUiState) {
    val theme = OratioTheme
    state.lines.forEachIndexed { index, line ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.prayed && index == 0) OratioIconImage(OratioIcon.Check, contentDescription = null, tint = theme.colors.accent, size = 20.dp)
            OratioText(
                text = line.text,
                style = if (index == 0) theme.typography.bodyLarge else theme.typography.bodyMedium,
                modifier = Modifier.clearAndSetSemantics { contentDescription = line.spoken },
                color = if (index == 0) theme.colors.ink else theme.colors.inkMuted,
            )
        }
    }
}

@Preview
@Composable
private fun RosaryHomeCardStartPreview() = OratioPreview {
    RosaryHomeCard(previewHomeState(), onIntent = {})
}

@Preview
@Composable
private fun RosaryHomeCardResumePreview() = OratioPreview {
    RosaryHomeCard(previewHomeState(progress = PreviewOldProgress), onIntent = {})
}

@Preview
@Composable
private fun RosaryHomeCardPrayedDarkPreview() = OratioPreview(darkTheme = true) {
    RosaryHomeCard(previewHomeState(prayedToday = true), onIntent = {})
}
