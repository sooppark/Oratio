package io.github.sooppark.oratio.feature.pray

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.mvi.CollectEffects
import io.github.sooppark.oratio.app.navigation.NovenaKey
import io.github.sooppark.oratio.app.navigation.PrayerDetailKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.core.designsystem.component.OratioSection
import io.github.sooppark.oratio.core.designsystem.component.PrayerListItem
import io.github.sooppark.oratio.feature.novena.NovenaHomeCard
import io.github.sooppark.oratio.feature.rosary.PreviewOldProgress
import io.github.sooppark.oratio.feature.rosary.RosaryHomeCard
import io.github.sooppark.oratio.feature.rosary.RosaryHomeRoute
import io.github.sooppark.oratio.feature.rosary.previewHomeState

/**
 * 기도 탭의 루트(docs/02 §7): 위쪽에 앱이 안내하며 바치는 기도(F2 묵주기도, F3 54일·9일기도) 카드,
 * 아래에 분류별 기도 목록. 목록 줄을 누르면 기도문 상세를 연다.
 *
 * 카드는 각 기능에 속한다(F2는 [RosaryHomeCard], F3는 [NovenaHomeCard]). 그래서 기능이 이 화면을 고치지 않고
 * 자기 패키지에서 카드를 키울 수 있다.
 */
@Composable
internal fun PrayHomeRoute(graph: AppGraph, navigator: TabNavigator) {
    val viewModel = viewModel { PrayHomeViewModel(graph.prayers) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PrayHomeEffect.OpenPrayer -> navigator.push(PrayerDetailKey(effect.id))
        }
    }
    PrayHomeScreen(
        state = state,
        onIntent = viewModel::onIntent,
        // F2 묵주기도
        rosaryCard = { RosaryHomeRoute(graph, navigator) },
        // F3 54일·9일기도
        novenaCard = { NovenaHomeCard(onOpen = { navigator.push(NovenaKey) }) },
    )
}

/** 기도 탭의 틀: 안내하며 바치는 기도 카드들, 그 아래 분류별 기도 목록. */
@Composable
internal fun PrayHomeScreen(
    state: PrayHomeUiState,
    onIntent: (PrayHomeIntent) -> Unit,
    rosaryCard: @Composable () -> Unit,
    novenaCard: @Composable () -> Unit,
) {
    OratioScrollingScreen(title = PrayCopy.HOME_TITLE) {
        OratioSection(title = PrayCopy.GUIDED_SECTION_TITLE, supporting = PrayCopy.GUIDED_SECTION_SUPPORTING) {
            rosaryCard()
            novenaCard()
        }
        state.groups.forEach { group ->
            OratioSection(title = group.title) {
                // 줄은 서로 붙여 두고 줄마다 구분선을 긋는다. 본문은 Column이다(VoiceOver, CMP-10735).
                Column {
                    group.rows.forEach { row ->
                        PrayerListItem(
                            title = row.title,
                            subtitle = row.subtitle,
                            onClick = { onIntent(PrayHomeIntent.PrayerClicked(row.id)) },
                        )
                    }
                }
            }
        }
    }
}

private val PreviewState = PrayHomeUiState(
    groups = listOf(
        PrayerListGroup(
            "기본 기도",
            listOf(
                PrayerListRow("sample-a", "자리표시 기도 하나", subtitle = null),
                PrayerListRow("sample-b", "자리표시 기도 둘", subtitle = PrayCopy.TEXT_PENDING_SUBTITLE),
            ),
        ),
        PrayerListGroup("때에 맞는 기도", listOf(PrayerListRow("sample-c", "자리표시 기도 셋", subtitle = PrayCopy.TEXT_PENDING_SUBTITLE))),
    ),
)

@Preview
@Composable
private fun PrayHomePreview() = OratioPreview {
    PrayHomeScreen(
        state = PreviewState,
        onIntent = {},
        rosaryCard = { RosaryHomeCard(previewHomeState(), onIntent = {}) },
        novenaCard = { NovenaHomeCard(onOpen = {}) },
    )
}

@Preview
@Composable
private fun PrayHomeResumeDarkPreview() = OratioPreview(darkTheme = true) {
    PrayHomeScreen(
        state = PreviewState,
        onIntent = {},
        rosaryCard = { RosaryHomeCard(previewHomeState(progress = PreviewOldProgress), onIntent = {}) },
        novenaCard = { NovenaHomeCard(onOpen = {}) },
    )
}

@Preview
@Composable
private fun PrayHomeLoadingPreview() = OratioPreview {
    PrayHomeScreen(
        state = PrayHomeUiState(),
        onIntent = {},
        rosaryCard = { RosaryHomeCard(previewHomeState(), onIntent = {}) },
        novenaCard = { NovenaHomeCard(onOpen = {}) },
    )
}
