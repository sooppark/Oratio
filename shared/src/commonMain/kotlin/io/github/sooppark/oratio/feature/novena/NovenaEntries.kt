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

/** F3 54일·9일기도의 목적지이며 앱 셸이 등록한다. 모두 기도 탭에 있다. */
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
                // 쓰기는 비동기이다. 그사이 사용자가 탭을 바꿨다면 그대로 둔다(폼이 기도 탭에 보일 때
                // 다시 호출한다).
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
            // 날에서 연 묵주기도는 그 날을 표시하지 않는다(design-review D-5). 화면이 그렇게 안내한다.
            onOpenRosary = { mystery -> navigator.push(RosaryKey(mystery)) },
            onEditIntention = { navigator.push(NovenaIntentionKey(key.novenaId)) },
            onGone = {
                // 삭제되었거나(또는 원래 없었다면) 떠난다. 단 이 화면이 기도 탭의 맨 위일 때만.
                if (navigator.selectedTab == TopLevelTab.PRAY && navigator.stack(TopLevelTab.PRAY).lastOrNull() == key) navigator.back()
            },
        )
    }
    entry<NovenaIntentionKey> { key ->
        NovenaIntentionRoute(graph, key.novenaId, onBack = { navigator.back() }, onDone = { navigator.back() })
    }
}

/** F3의 기도 홈 카드. */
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
