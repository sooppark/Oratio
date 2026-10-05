package io.github.sooppark.oratio.feature.novena

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.ScrollingScreen
import io.github.sooppark.oratio.app.navigation.NovenaDetailKey
import io.github.sooppark.oratio.app.navigation.NovenaFormKey
import io.github.sooppark.oratio.app.navigation.NovenaIntentionKey
import io.github.sooppark.oratio.app.navigation.NovenaKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.app.navigation.TopLevelTab
import io.github.sooppark.oratio.core.designsystem.component.EmptyState
import io.github.sooppark.oratio.feature.pray.PrayFeatureCard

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
    entry<NovenaDetailKey> { NovenaComingSoon(onBack = { navigator.back() }) }
    entry<NovenaIntentionKey> { key ->
        NovenaIntentionRoute(graph, key.novenaId, onBack = { navigator.back() }, onDone = { navigator.back() })
    }
}

/** F3's card on the 기도 home. */
@Composable
internal fun NovenaHomeCard(onOpen: () -> Unit) {
    PrayFeatureCard(
        title = "54일·9일기도",
        description = "시작한 날만 알려 주시면 오늘이 며칠째인지, 청원과 감사 중 어디인지, 오늘은 어떤 신비인지 세어 드려요.",
        actionLabel = "54일·9일기도 보기",
        onAction = onOpen,
    )
}

/** Until F3 lands. */
@Composable
private fun NovenaComingSoon(onBack: () -> Unit) {
    ScrollingScreen(title = "54일·9일기도", onBack = onBack) {
        EmptyState(
            title = "54일·9일기도를 준비하고 있어요",
            message = "시작한 날부터 하루하루를 세고, 빠진 날도 편하게 이어 갈 수 있게 만들고 있어요.",
        )
    }
}
