package io.github.sooppark.oratio.feature.rosary

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.navigation.RosaryKey
import io.github.sooppark.oratio.app.navigation.RosaryPrayingKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.app.navigation.TopLevelTab

/**
 * F2 묵주기도의 목적지. 앱 셸이 등록한다. 시작 화면(`RosaryKey`)과 그 위의 기도 화면(`RosaryPrayingKey`)이다.
 * 기도 화면에서 뒤로 가면 저장된 위치를 보여 주는 시작 화면으로 돌아간다.
 */
internal fun EntryProviderScope<NavKey>.rosaryEntries(graph: AppGraph, navigator: TabNavigator) {
    entry<RosaryKey> { key ->
        RosaryStartRoute(graph, key.mystery, onPray = { navigator.openPraying() }, onBack = { navigator.back() })
    }
    entry<RosaryPrayingKey> { RosaryPrayingRoute(graph, onBack = { navigator.back() }) }
}

/**
 * 시작이나 이어 하기를 쓴 뒤 기도 화면을 연다. 쓰는 데 시간이 걸리므로 그사이 사용자가 탭을 바꿨다면
 * 아무것도 열지 않는다(묵주기도는 기도 탭에만 있고, 저장된 위치는 시작 화면에서 기다린다).
 */
internal fun TabNavigator.openPraying() {
    if (selectedTab == TopLevelTab.PRAY) push(RosaryPrayingKey)
}

/** 기도 카드의 "이어서 바치기": 이어 하기를 쓴 뒤 시작 화면 위에 기도 화면을 연다. 기도 탭에서만 동작한다([openPraying]과 같다). */
internal fun TabNavigator.openRosaryAndPray() {
    if (selectedTab != TopLevelTab.PRAY) return
    push(RosaryKey())
    push(RosaryPrayingKey)
}
