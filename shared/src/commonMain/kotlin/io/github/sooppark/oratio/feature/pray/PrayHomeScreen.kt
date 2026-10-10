package io.github.sooppark.oratio.feature.pray

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.app.navigation.NovenaKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioCard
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

/**
 * The common shape of a 기도 home card: the feature's name (a heading, so screen readers can jump
 * between cards), one line about it, optional [status] such as progress, and one action button.
 */
@Composable
internal fun PrayFeatureCard(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    status: @Composable ColumnScope.() -> Unit = {},
) {
    val theme = OratioTheme
    OratioCard(modifier.fillMaxWidth()) {
        OratioText(title, theme.typography.titleMedium, Modifier.semantics { heading() })
        OratioText(description, theme.typography.bodyMedium, color = theme.colors.inkMuted)
        status()
        OratioButton(text = actionLabel, onClick = onAction, modifier = Modifier.fillMaxWidth())
    }
}
