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
 * Opening the praying screen once the start or resume is written (only on the 기도 tab, design
 * review N7), and the tab bar hidden while praying (docs/02 §8-3 임시 규칙 P15). Plain lists, as
 * TabNavigatorTest.
 */
class RosaryNavigationTest {
    private fun navigator(): TabNavigator =
        TabNavigator(TopLevelTab.entries.associateWith { mutableListOf<NavKey>(it.root) })

    private fun TabNavigator.stacks(): Map<TopLevelTab, List<NavKey>> = TopLevelTab.entries.associateWith { stack(it).toList() }

    @Test
    fun theStartScreenOpensThePrayingScreenOnlyOnThePrayTab() {
        val nav = navigator()
        nav.select(TopLevelTab.PRAY)
        nav.push(RosaryKey())
        nav.openPraying()
        assertEquals(listOf<NavKey>(PrayKey, RosaryKey(), RosaryPrayingKey), nav.stack(TopLevelTab.PRAY))

        // The write finished after the user had switched to 나: nothing opens, on any tab.
        val switched = navigator()
        switched.select(TopLevelTab.PRAY)
        switched.push(RosaryKey())
        switched.select(TopLevelTab.ME)
        val before = switched.stacks()
        switched.openPraying()
        assertEquals(before, switched.stacks())
        assertEquals(TopLevelTab.ME, switched.selectedTab)
    }

    @Test
    fun theCardOpensTheStartScreenWithThePrayingScreenOnTopOnlyOnThePrayTab() {
        val nav = navigator()
        nav.select(TopLevelTab.PRAY)
        nav.openRosaryAndPray()
        assertEquals(listOf<NavKey>(PrayKey, RosaryKey(), RosaryPrayingKey), nav.stack(TopLevelTab.PRAY))
        // Back from praying lands on the start screen.
        nav.back()
        assertEquals(listOf<NavKey>(PrayKey, RosaryKey()), nav.stack(TopLevelTab.PRAY))

        val switched = navigator()
        switched.select(TopLevelTab.PRAY)
        switched.select(TopLevelTab.TODAY)
        val before = switched.stacks()
        switched.openRosaryAndPray()
        assertEquals(before, switched.stacks())
        assertEquals(TopLevelTab.TODAY, switched.selectedTab)
    }

    @Test
    fun theTabBarIsHiddenOnlyWhileThePrayingScreenIsShown() {
        val nav = navigator()
        assertTrue(nav.showsTabBar)
        nav.select(TopLevelTab.PRAY)
        nav.push(RosaryKey())
        assertTrue(nav.showsTabBar) // the start screen keeps it

        nav.openPraying()
        assertFalse(nav.showsTabBar)

        nav.back()
        assertTrue(nav.showsTabBar)
    }
}
