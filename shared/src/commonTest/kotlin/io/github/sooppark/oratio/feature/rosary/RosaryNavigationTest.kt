package io.github.sooppark.oratio.feature.rosary

import androidx.navigation3.runtime.NavKey
import io.github.sooppark.oratio.app.navigation.PrayKey
import io.github.sooppark.oratio.app.navigation.RosaryKey
import io.github.sooppark.oratio.app.navigation.RosaryPrayingKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.app.navigation.TopLevelTab
import io.github.sooppark.oratio.app.showsTabBar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 시작·이어 하기 기록이 끝나면 기도 화면을 연다(기도 탭에서만, 디자인 리뷰 N7). 기도 중에는
 * 탭 바를 숨긴다(docs/02 §8-3 임시 규칙 P15). TabNavigatorTest처럼 평범한 리스트를 쓴다.
 */
class RosaryNavigationTest {
    private fun navigator(): TabNavigator =
        TabNavigator(TopLevelTab.entries.associateWith { mutableListOf<NavKey>(it.root) })

    private fun TabNavigator.stacks(): Map<TopLevelTab, List<NavKey>> = TopLevelTab.entries.associateWith { stack(it).toList() }

    @Test
    fun theStartScreenOpensThePrayingScreenOnlyOnThePrayTab() {
        // given
        val nav = navigator()
        nav.select(TopLevelTab.PRAY)
        nav.push(RosaryKey())

        // when
        nav.openPraying()

        // then
        assertEquals(listOf<NavKey>(PrayKey, RosaryKey(), RosaryPrayingKey), nav.stack(TopLevelTab.PRAY))

        // given: 사용자가 나 탭으로 옮긴 뒤에 기록이 끝난다.
        val switched = navigator()
        switched.select(TopLevelTab.PRAY)
        switched.push(RosaryKey())
        switched.select(TopLevelTab.ME)
        val before = switched.stacks()

        // when
        switched.openPraying()

        // then: 어느 탭에서도 아무것도 열리지 않는다.
        assertEquals(before, switched.stacks())
        assertEquals(TopLevelTab.ME, switched.selectedTab)
    }

    @Test
    fun theCardOpensTheStartScreenWithThePrayingScreenOnTopOnlyOnThePrayTab() {
        // given
        val nav = navigator()
        nav.select(TopLevelTab.PRAY)

        // when
        nav.openRosaryAndPray()

        // then
        assertEquals(listOf<NavKey>(PrayKey, RosaryKey(), RosaryPrayingKey), nav.stack(TopLevelTab.PRAY))

        // when: 기도 화면에서 뒤로 가면 시작 화면으로 돌아온다.
        nav.back()

        // then
        assertEquals(listOf<NavKey>(PrayKey, RosaryKey()), nav.stack(TopLevelTab.PRAY))

        // given
        val switched = navigator()
        switched.select(TopLevelTab.PRAY)
        switched.select(TopLevelTab.TODAY)
        val before = switched.stacks()

        // when
        switched.openRosaryAndPray()

        // then
        assertEquals(before, switched.stacks())
        assertEquals(TopLevelTab.TODAY, switched.selectedTab)
    }

    @Test
    fun theTabBarIsHiddenOnlyWhileThePrayingScreenIsShown() {
        // given
        val nav = navigator()
        assertTrue(nav.showsTabBar)
        nav.select(TopLevelTab.PRAY)
        nav.push(RosaryKey())
        assertTrue(nav.showsTabBar) // 시작 화면은 탭 바를 유지한다

        // when
        nav.openPraying()

        // then
        assertFalse(nav.showsTabBar)

        // when
        nav.back()

        // then
        assertTrue(nav.showsTabBar)
    }
}
