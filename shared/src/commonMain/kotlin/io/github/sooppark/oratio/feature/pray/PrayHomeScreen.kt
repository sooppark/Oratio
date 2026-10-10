package io.github.sooppark.oratio.feature.pray

import androidx.compose.runtime.Composable
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.app.navigation.NovenaKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.feature.novena.NovenaHomeCard
import io.github.sooppark.oratio.feature.rosary.RosaryHomeCard

/**
 * Root of the 기도 tab (docs/02 §7): one card per prayer feature, each opening that feature.
 *
 * The cards belong to their features ([RosaryHomeCard] for F2 묵주기도, [NovenaHomeCard] for F3
 * 54일·9일기도), so a feature grows its card (오늘의 신비, 이어하기, 진행 중인 기도) in its own
 * package without editing this screen.
 */
@Composable
internal fun PrayHomeRoute(graph: AppGraph, navigator: TabNavigator) {
    OratioScrollingScreen(title = "기도") {
        // F2 묵주기도
        RosaryHomeCard(graph, navigator)

        // F3 54일·9일기도
        NovenaHomeCard(onOpen = { navigator.push(NovenaKey) })
    }
}
