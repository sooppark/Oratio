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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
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
import io.github.sooppark.oratio.app.navigation.SettingsKey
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
import io.github.sooppark.oratio.feature.me.LicensesRoute
import io.github.sooppark.oratio.feature.me.MeRoute
import io.github.sooppark.oratio.feature.me.SettingsRoute
import io.github.sooppark.oratio.feature.novena.novenaEntries
import io.github.sooppark.oratio.feature.pray.prayerEntries
import io.github.sooppark.oratio.feature.placeholder.TogetherPlaceholder
import io.github.sooppark.oratio.feature.pray.PrayHomeRoute
import io.github.sooppark.oratio.feature.rosary.rosaryEntries
import io.github.sooppark.oratio.feature.today.TodayRoute

/**
 * 4개 탭 셸(docs/02 §7): [OratioBottomBar] 위에 현재 화면.
 *
 * 탭마다 자기 백 스택, 화면 상태, ViewModel을 유지한다([TabNavigator]). 선택된 탭을 다시 누르면 그 탭의
 * 루트로 돌아가고, 뒤로 가기는 한 단계 빠지며, 다른 탭의 루트에서는 오늘로 가고,
 * 오늘의 루트에서는 앱을 나간다(Android). 화면은 200 ms 동안 교차 페이드하고,
 * [reduceMotion]이면 즉시 바뀐다.
 *
 * 인셋: 바가 내비게이션 바(iOS는 홈 인디케이터)를 패딩하므로 그 위의 화면에서는 이미 소비된 상태이고,
 * 각 화면은 상태 표시줄을 스스로 패딩한다(OratioTopBar가 그렇게 한다).
 *
 * 묵주기도 진행 화면에는 탭 바가 없다([showsTabBar]). 그 화면이 내비게이션 바를 스스로 패딩한다.
 */
@Composable
internal fun AppShell(graph: AppGraph, reduceMotion: Boolean, modifier: Modifier = Modifier) {
    val navigator = rememberTabNavigator()
    val entryProvider = remember(graph, navigator) { appEntryProvider(graph, navigator) }
    val entries = navigator.rememberVisibleEntries(entryProvider)
    val transition = remember(reduceMotion) { screenTransition(reduceMotion) }
    val tabItems = remember { TopLevelTab.entries.map { OratioBottomBarItem(it.label, it.icon) } }
    val showTabBar = navigator.showsTabBar
    // 탭 바의 실제 높이(내비게이션 바 여백 포함). 화면의 imePadding이 키보드 높이에서 이만큼을 빼도록
    // 소비한 인셋으로 넘긴다. 글자 배율에 따라 달라지므로 재서 쓴다.
    val density = LocalDensity.current
    var tabBarHeight by remember { mutableStateOf(0.dp) }

    Column(modifier.fillMaxSize()) {
        NavDisplay(
            entries = entries,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (showTabBar) {
                        Modifier
                            .consumeWindowInsets(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                            .consumeWindowInsets(PaddingValues(bottom = tabBarHeight))
                    } else {
                        Modifier
                    },
                ),
            transitionSpec = transition,
            popTransitionSpec = transition,
            predictivePopTransitionSpec = { transition() },
            // 현재 화면 뒤에 무언가 있을 때만 호출된다. 오늘의 루트에서는 시스템이 뒤로 가기를 처리한다.
            onBack = { navigator.back() },
        )
        if (showTabBar) {
            OratioBottomBar(
                items = tabItems,
                selectedIndex = navigator.selectedTab.ordinal,
                onSelect = { index -> navigator.select(TopLevelTab.entries[index]) },
                modifier = Modifier.onSizeChanged { tabBarHeight = with(density) { it.height.toDp() } },
            )
        }
    }
}

/**
 * 현재 화면에 탭 바가 있는지: 묵주기도 진행 화면을 뺀 모든 화면이 있다. 그 화면은 탭 영역이
 * 아래쪽 가장자리까지 닿아, 보지 않고 누른 탭이 탭을 바꾸거나 오늘 체크리스트를 체크하면 안 된다
 * (docs/02 §8-3 임시 규칙 P15).
 */
internal val TabNavigator.showsTabBar: Boolean
    get() = visibleKeys.lastOrNull() !is RosaryPrayingKey

/**
 * 모든 [io.github.sooppark.oratio.app.navigation.AppKey]에 대한 화면.
 *
 * 상태가 있는 화면은 명시적 초기화 식으로 만든 ViewModel을 받고, 그 엔트리에 범위가 묶인다:
 * `viewModel { SomeViewModel(graph.…) }`(iOS에는 리플렉션 팩토리가 없다). 내비게이션은
 * [navigator]로 들어가는 콜백으로 화면에 전달된다. 목적지가 여럿인 기능은 자기 패키지에서
 * 등록한다(`rosaryEntries`, `novenaEntries`).
 */
internal fun appEntryProvider(graph: AppGraph, navigator: TabNavigator): (NavKey) -> NavEntry<NavKey> = entryProvider {
    entry<TodayKey> { TodayRoute(graph, onOpenMe = { navigator.select(TopLevelTab.ME) }) }
    entry<PrayKey> { PrayHomeRoute(graph, navigator) }
    entry<TogetherKey> { TogetherPlaceholder(onOpenMe = { navigator.select(TopLevelTab.ME) }) }
    entry<MeKey> { MeRoute(graph, onOpenSettings = { navigator.push(SettingsKey) }) }
    entry<SettingsKey> {
        SettingsRoute(
            graph = graph,
            onBack = { navigator.back() },
            onOpenLicenses = { navigator.push(LicensesKey) },
            onOpenDesignCatalog = { navigator.push(DesignCatalogKey) },
        )
    }
    entry<LicensesKey> { LicensesRoute(onBack = { navigator.back() }) }
    entry<DesignCatalogKey> { DesignCatalogScreen(onBack = { navigator.back() }) }

    // 기도 탭의 기도문 상세
    prayerEntries(graph, navigator)

    // F2 묵주기도
    rosaryEntries(graph, navigator)

    // F3 54일·9일기도
    novenaEntries(graph, navigator)
}

/** 모든 내비게이션에 [OratioMotion.DURATION_MIN_MILLIS] 교차 페이드, 동작 줄이기에서는 없음. */
private fun screenTransition(reduceMotion: Boolean): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform =
    if (reduceMotion) {
        { EnterTransition.None togetherWith ExitTransition.None }
    } else {
        {
            fadeIn(tween(OratioMotion.DURATION_MIN_MILLIS)) togetherWith fadeOut(tween(OratioMotion.DURATION_MIN_MILLIS))
        }
    }
