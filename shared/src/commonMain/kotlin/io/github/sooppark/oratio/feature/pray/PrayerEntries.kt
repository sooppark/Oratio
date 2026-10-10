package io.github.sooppark.oratio.feature.pray

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.navigation.PrayerDetailKey
import io.github.sooppark.oratio.app.navigation.TabNavigator

/** 기도 탭의 기도문 목적지(기도 상세). 앱 셸이 등록한다. 탭의 루트(`PrayKey`)는 셸이 직접 등록한다. */
internal fun EntryProviderScope<NavKey>.prayerEntries(graph: AppGraph, navigator: TabNavigator) {
    entry<PrayerDetailKey> { key ->
        PrayerDetailRoute(graph, key.prayerId, onBack = { navigator.back() })
    }
}
