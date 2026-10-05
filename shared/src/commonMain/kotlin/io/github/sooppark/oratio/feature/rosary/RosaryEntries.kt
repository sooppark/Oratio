package io.github.sooppark.oratio.feature.rosary

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.sooppark.oratio.app.ScrollingScreen
import io.github.sooppark.oratio.app.navigation.RosaryKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.core.designsystem.component.EmptyState
import io.github.sooppark.oratio.feature.pray.PrayFeatureCard

/** F2 묵주기도's destinations, registered by the app shell. */
internal fun EntryProviderScope<NavKey>.rosaryEntries(navigator: TabNavigator) {
    entry<RosaryKey> { RosaryComingSoon(onBack = { navigator.back() }) }
}

/** F2's card on the 기도 home. */
@Composable
internal fun RosaryHomeCard(onOpen: () -> Unit) {
    PrayFeatureCard(
        title = "묵주기도",
        description = "화면 어디든 눌러 한 알씩 넘기고, 진동으로 단이 바뀐 것을 알 수 있어요.",
        actionLabel = "묵주기도 시작",
        onAction = onOpen,
    )
}

/** Until F2 lands. */
@Composable
private fun RosaryComingSoon(onBack: () -> Unit) {
    ScrollingScreen(title = "묵주기도", onBack = onBack) {
        EmptyState(
            title = "묵주기도를 준비하고 있어요",
            message = "요일에 맞는 신비를 골라 두고, 화면을 보지 않아도 한 단씩 이어 갈 수 있게 만들고 있어요.",
        )
    }
}
