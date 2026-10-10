package io.github.sooppark.oratio.feature.novena

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.navigation.NovenaDetailKey
import io.github.sooppark.oratio.app.navigation.NovenaFormKey
import io.github.sooppark.oratio.app.navigation.NovenaIntentionKey
import io.github.sooppark.oratio.app.navigation.NovenaKey
import io.github.sooppark.oratio.app.navigation.RosaryKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.app.navigation.TopLevelTab
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.component.OratioFeatureCard

/** F3 54일·9일기도's destinations, registered by the app shell. All live on the 기도 tab. */
internal fun EntryProviderScope<NavKey>.novenaEntries(graph: AppGraph, navigator: TabNavigator) {
    entry<NovenaKey> {
        NovenaListRoute(
            graph = graph,
            onBack = { navigator.back() },
            onOpen = { id -> navigator.push(NovenaDetailKey(id)) },
            onStart = { mode -> navigator.push(NovenaFormKey(mode)) },
        )
    }
    entry<NovenaFormKey> { key ->
        NovenaFormRoute(
            graph = graph,
            mode = key.mode,
            onBack = { navigator.back() },
            onCreated = { id ->
                // The write is asynchronous: if the user switched tabs meanwhile, stay put (the form
                // calls again when it is shown on the 기도 tab).
                if (navigator.selectedTab == TopLevelTab.PRAY) {
                    navigator.back()
                    navigator.push(NovenaDetailKey(id))
                }
            },
        )
    }
    entry<NovenaDetailKey> { key ->
        NovenaDetailRoute(
            graph = graph,
            novenaId = key.novenaId,
            onBack = { navigator.back() },
            // A rosary opened from a day does not mark that day (design-review D-5); the screen says so.
            onOpenRosary = { mystery -> navigator.push(RosaryKey(mystery)) },
            onEditIntention = { navigator.push(NovenaIntentionKey(key.novenaId)) },
            onGone = {
                // Deleted (or never existed): leave, but only if this screen is the one on top of the 기도 tab.
                if (navigator.selectedTab == TopLevelTab.PRAY && navigator.stack(TopLevelTab.PRAY).lastOrNull() == key) navigator.back()
            },
        )
    }
    entry<NovenaIntentionKey> { key ->
        NovenaIntentionRoute(graph, key.novenaId, onBack = { navigator.back() }, onDone = { navigator.back() })
    }
}

/** F3's card on the 기도 home. */
@Composable
internal fun NovenaHomeCard(onOpen: () -> Unit) {
    OratioFeatureCard(
        title = "54일·9일기도",
        description = "시작한 날만 알려 주시면 오늘이 며칠째인지, 청원과 감사 중 어디인지, 오늘은 어떤 신비인지 세어 드려요.",
        actionLabel = "54일·9일기도 보기",
        onAction = onOpen,
    )
}

@Preview
@Composable
private fun NovenaHomeCardPreview() = OratioPreview { NovenaHomeCard(onOpen = {}) }

@Preview
@Composable
private fun NovenaHomeCardDarkPreview() = OratioPreview(darkTheme = true) { NovenaHomeCard(onOpen = {}) }
