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
 * Root of the 기도 tab (docs/02 §7): one card per prayer feature, each opening that feature.
 *
 * The cards belong to their features ([RosaryHomeCard] for F2 묵주기도, [NovenaHomeCard] for F3
 * 54일·9일기도), so a feature grows its card (오늘의 신비, 이어하기, 진행 중인 기도) in its own
 * package without editing this screen.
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

/** The 기도 tab's frame: the feature cards in order, each given by its feature. */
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
