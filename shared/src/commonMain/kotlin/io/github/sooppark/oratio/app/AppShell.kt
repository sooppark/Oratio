package io.github.sooppark.oratio.app

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import io.github.sooppark.oratio.app.navigation.DesignCatalogKey
import io.github.sooppark.oratio.app.navigation.LicensesKey
import io.github.sooppark.oratio.app.navigation.MeKey
import io.github.sooppark.oratio.app.navigation.PrayKey
import io.github.sooppark.oratio.app.navigation.RosaryPrayingKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.app.navigation.TodayKey
import io.github.sooppark.oratio.app.navigation.TogetherKey
import io.github.sooppark.oratio.app.navigation.TopLevelTab
import io.github.sooppark.oratio.app.navigation.rememberTabNavigator
import io.github.sooppark.oratio.app.navigation.rememberVisibleEntries
import io.github.sooppark.oratio.core.designsystem.OratioMotion
import io.github.sooppark.oratio.core.designsystem.component.OratioBottomBar
import io.github.sooppark.oratio.core.designsystem.component.OratioBottomBarItem
import io.github.sooppark.oratio.feature.me.DesignCatalogScreen
import io.github.sooppark.oratio.feature.me.LicensesScreen
import io.github.sooppark.oratio.feature.me.MeRoute
import io.github.sooppark.oratio.feature.novena.novenaEntries
import io.github.sooppark.oratio.feature.placeholder.TogetherPlaceholder
import io.github.sooppark.oratio.feature.pray.PrayHomeRoute
import io.github.sooppark.oratio.feature.rosary.rosaryEntries
import io.github.sooppark.oratio.feature.today.TodayRoute

/**
 * The 4-tab shell (docs/02 §7): the current screen above the [OratioBottomBar].
 *
 * Each tab keeps its own back stack, screen state and ViewModels ([TabNavigator]). Tapping the
 * selected tab again returns it to its root; back pops, from another tab's root goes to 오늘,
 * and at 오늘's root leaves the app (Android). Screens cross-fade in 200 ms, or switch at once
 * with [reduceMotion].
 *
 * Insets: the bar pads the navigation bar (home indicator on iOS), so the screens above get it
 * consumed; each screen pads the status bar itself (OratioTopBar does).
 *
 * The rosary praying screen has no tab bar ([showsTabBar]); that screen pads the navigation bar itself.
 */
@Composable
internal fun AppShell(graph: AppGraph, reduceMotion: Boolean, modifier: Modifier = Modifier) {
    val navigator = rememberTabNavigator()
    val entryProvider = remember(graph, navigator) { appEntryProvider(graph, navigator) }
    val entries = navigator.rememberVisibleEntries(entryProvider)
    val transition = remember(reduceMotion) { screenTransition(reduceMotion) }
    val tabItems = remember { TopLevelTab.entries.map { OratioBottomBarItem(it.label, it.icon) } }
    val showTabBar = navigator.showsTabBar

    Column(modifier.fillMaxSize()) {
        NavDisplay(
            entries = entries,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (showTabBar) Modifier.consumeWindowInsets(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)) else Modifier),
            transitionSpec = transition,
            popTransitionSpec = transition,
            predictivePopTransitionSpec = { transition() },
            // Called only while something is behind the current screen; at 오늘's root the system handles back.
            onBack = { navigator.back() },
        )
        if (showTabBar) {
            OratioBottomBar(
                items = tabItems,
                selectedIndex = navigator.selectedTab.ordinal,
                onSelect = { index -> navigator.select(TopLevelTab.entries[index]) },
            )
        }
    }
}

/**
 * Whether the current screen has the tab bar: every screen but the rosary praying screen, whose tap
 * area reaches the bottom edge — a no-look tap there must not switch tabs or tick the 오늘 checklist
 * (docs/02 §8-3 임시 규칙 P15).
 */
internal val TabNavigator.showsTabBar: Boolean
    get() = visibleKeys.lastOrNull() !is RosaryPrayingKey

/**
 * Screen for every [io.github.sooppark.oratio.app.navigation.AppKey].
 *
 * Screens with state take a ViewModel made by an explicit initializer, scoped to their entry:
 * `viewModel { SomeViewModel(graph.…) }` (iOS has no reflective factory). Navigation reaches
 * screens as callbacks into [navigator]. A feature with several destinations registers them in
 * its own package (`rosaryEntries`, `novenaEntries`).
 */
internal fun appEntryProvider(graph: AppGraph, navigator: TabNavigator): (NavKey) -> NavEntry<NavKey> = entryProvider {
    entry<TodayKey> { TodayRoute(graph, onOpenMe = { navigator.select(TopLevelTab.ME) }) }
    entry<PrayKey> { PrayHomeRoute(graph, navigator) }
    entry<TogetherKey> { TogetherPlaceholder(onOpenMe = { navigator.select(TopLevelTab.ME) }) }
    entry<MeKey> {
        MeRoute(
            graph = graph,
            onOpenLicenses = { navigator.push(LicensesKey) },
            onOpenDesignCatalog = { navigator.push(DesignCatalogKey) },
        )
    }
    entry<LicensesKey> { LicensesScreen(onBack = { navigator.back() }) }
    entry<DesignCatalogKey> { DesignCatalogScreen(onBack = { navigator.back() }) }

    // F2 묵주기도
    rosaryEntries(graph, navigator)

    // F3 54일·9일기도
    novenaEntries(graph, navigator)
}

/** Cross-fade of [OratioMotion.DURATION_MIN_MILLIS] for every navigation, or none with reduce motion. */
private fun screenTransition(reduceMotion: Boolean): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform =
    if (reduceMotion) {
        { EnterTransition.None togetherWith ExitTransition.None }
    } else {
        {
            fadeIn(tween(OratioMotion.DURATION_MIN_MILLIS)) togetherWith fadeOut(tween(OratioMotion.DURATION_MIN_MILLIS))
        }
    }
