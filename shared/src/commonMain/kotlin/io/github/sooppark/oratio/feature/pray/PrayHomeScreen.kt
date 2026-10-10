package io.github.sooppark.oratio.feature.pray

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.navigation.NovenaKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.feature.novena.NovenaHomeCard
import io.github.sooppark.oratio.feature.rosary.PreviewOldProgress
import io.github.sooppark.oratio.feature.rosary.RosaryHomeCard
import io.github.sooppark.oratio.feature.rosary.RosaryHomeRoute
import io.github.sooppark.oratio.feature.rosary.previewHomeState

/**
 * 기도 탭의 루트(docs/02 §7): 기도 기능마다 카드 하나, 각 카드가 그 기능을 연다.
 *
 * 카드는 각 기능에 속한다(F2 묵주기도는 [RosaryHomeCard], F3 54일·9일기도는 [NovenaHomeCard]).
 * 그래서 기능이 이 화면을 고치지 않고 자기 패키지에서 카드(오늘의 신비, 이어하기, 진행 중인 기도)를
 * 키울 수 있다.
 */
@Composable
internal fun PrayHomeRoute(graph: AppGraph, navigator: TabNavigator) {
    PrayHomeScreen(
        // F2 묵주기도
        rosaryCard = { RosaryHomeRoute(graph, navigator) },
        // F3 54일·9일기도
        novenaCard = { NovenaHomeCard(onOpen = { navigator.push(NovenaKey) }) },
    )
}

/** 기도 탭의 틀: 기능 카드를 순서대로, 각 카드는 그 기능이 제공한다. */
@Composable
internal fun PrayHomeScreen(rosaryCard: @Composable () -> Unit, novenaCard: @Composable () -> Unit) {
    OratioScrollingScreen(title = "기도") {
        rosaryCard()
        novenaCard()
    }
}

@Preview
@Composable
private fun PrayHomePreview() = OratioPreview {
    PrayHomeScreen(
        rosaryCard = { RosaryHomeCard(previewHomeState(), onIntent = {}) },
        novenaCard = { NovenaHomeCard(onOpen = {}) },
    )
}

@Preview
@Composable
private fun PrayHomeResumeDarkPreview() = OratioPreview(darkTheme = true) {
    PrayHomeScreen(
        rosaryCard = { RosaryHomeCard(previewHomeState(progress = PreviewOldProgress), onIntent = {}) },
        novenaCard = { NovenaHomeCard(onOpen = {}) },
    )
}
