package io.github.sooppark.oratio.feature.rosary

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.navigation.RosaryKey
import io.github.sooppark.oratio.app.navigation.RosaryPrayingKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.app.navigation.TopLevelTab

/**
 * F2 묵주기도's destinations, registered by the app shell: the start screen (`RosaryKey`) and the
 * praying screen on top of it (`RosaryPrayingKey`). Back from praying returns to the start screen,
 * which shows the saved position.
 */
internal fun EntryProviderScope<NavKey>.rosaryEntries(graph: AppGraph, navigator: TabNavigator) {
    entry<RosaryKey> { key ->
        RosaryStartRoute(graph, key.mystery, onPray = { navigator.openPraying() }, onBack = { navigator.back() })
    }
    entry<RosaryPrayingKey> { RosaryPrayingRoute(graph, onBack = { navigator.back() }) }
}

/**
 * Opens the praying screen after a start or resume has been written. The write takes a moment: if
 * the user switched tabs meanwhile, nothing opens (the rosary lives on the 기도 tab only, and the
 * saved position waits on the start screen).
 */
internal fun TabNavigator.openPraying() {
    if (selectedTab == TopLevelTab.PRAY) push(RosaryPrayingKey)
}

/** The 기도 card's "이어서 바치기": the start screen with the praying screen on top, once the resume is written; only on the 기도 tab (as [openPraying]). */
internal fun TabNavigator.openRosaryAndPray() {
    if (selectedTab != TopLevelTab.PRAY) return
    push(RosaryKey())
    push(RosaryPrayingKey)
}
