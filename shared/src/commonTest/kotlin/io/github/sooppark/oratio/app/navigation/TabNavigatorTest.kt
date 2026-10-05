package io.github.sooppark.oratio.app.navigation

import androidx.navigation3.runtime.NavKey
import io.github.sooppark.oratio.core.designsystem.component.OratioIcon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TabNavigatorTest {
    private fun navigator(): TabNavigator =
        TabNavigator(TopLevelTab.entries.associateWith { mutableListOf<NavKey>(it.root) })

    @Test
    fun tabsAreTodayPrayTogetherMeWithTextLabels() {
        assertEquals(listOf("오늘", "기도", "함께", "나"), TopLevelTab.entries.map { it.label })
        assertEquals(listOf(OratioIcon.Today, OratioIcon.Pray, OratioIcon.Together, OratioIcon.Me), TopLevelTab.entries.map { it.icon })
        assertEquals(listOf(TodayKey, PrayKey, TogetherKey, MeKey), TopLevelTab.entries.map { it.root })
        assertEquals(TopLevelTab.TODAY, TopLevelTab.HOME)
        TopLevelTab.entries.forEach { assertEquals(it, TopLevelTab.ofRoot(it.root)) }
        assertNull(TopLevelTab.ofRoot(DesignCatalogKey))
    }

    @Test
    fun startsOnTodayWithEveryTabAtItsRoot() {
        val nav = navigator()
        assertEquals(TopLevelTab.TODAY, nav.selectedTab)
        assertEquals(listOf<NavKey>(TodayKey), nav.visibleKeys)
        TopLevelTab.entries.forEach { assertEquals(listOf<NavKey>(it.root), nav.stack(it)) }
    }

    @Test
    fun anotherTabIsShownOnTopOfToday() {
        val nav = navigator()
        nav.select(TopLevelTab.PRAY)
        assertEquals(TopLevelTab.PRAY, nav.selectedTab)
        assertEquals(listOf(TopLevelTab.TODAY, TopLevelTab.PRAY), nav.visibleTabs)
        assertEquals(listOf<NavKey>(TodayKey, PrayKey), nav.visibleKeys)
    }

    @Test
    fun pushOpensOnTheSelectedTabAndTabsKeepTheirStacks() {
        val nav = navigator()
        nav.select(TopLevelTab.ME)
        nav.push(DesignCatalogKey)
        assertEquals(listOf<NavKey>(TodayKey, MeKey, DesignCatalogKey), nav.visibleKeys)

        nav.select(TopLevelTab.TOGETHER)
        assertEquals(listOf<NavKey>(TodayKey, TogetherKey), nav.visibleKeys)
        nav.select(TopLevelTab.ME)
        assertEquals(listOf<NavKey>(TodayKey, MeKey, DesignCatalogKey), nav.visibleKeys)
        assertEquals(listOf<NavKey>(TogetherKey), nav.stack(TopLevelTab.TOGETHER))
    }

    @Test
    fun selectingTheSelectedTabAgainReturnsItToItsRootOnly() {
        val nav = navigator()
        nav.push(DesignCatalogKey) // on 오늘
        nav.select(TopLevelTab.ME)
        nav.push(LicensesKey)

        nav.select(TopLevelTab.ME)
        assertEquals(TopLevelTab.ME, nav.selectedTab)
        assertEquals(listOf<NavKey>(MeKey), nav.stack(TopLevelTab.ME))
        assertEquals(listOf<NavKey>(TodayKey, DesignCatalogKey), nav.stack(TopLevelTab.TODAY))

        nav.select(TopLevelTab.ME) // already at the root: nothing changes
        assertEquals(listOf<NavKey>(TodayKey, DesignCatalogKey, MeKey), nav.visibleKeys)

        nav.select(TopLevelTab.TODAY)
        nav.select(TopLevelTab.TODAY) // 오늘 too
        assertEquals(listOf<NavKey>(TodayKey), nav.visibleKeys)
    }

    @Test
    fun backPopsThenGoesToTodayThenLetsTheSystemHandleIt() {
        val nav = navigator()
        nav.select(TopLevelTab.ME)
        nav.push(LicensesKey)

        assertTrue(nav.back())
        assertEquals(listOf<NavKey>(TodayKey, MeKey), nav.visibleKeys)

        assertTrue(nav.back()) // at the 나 root: home through 오늘
        assertEquals(TopLevelTab.TODAY, nav.selectedTab)
        assertEquals(listOf<NavKey>(TodayKey), nav.visibleKeys)
        assertEquals(listOf<NavKey>(MeKey), nav.stack(TopLevelTab.ME))

        assertFalse(nav.back()) // at 오늘's root
        assertEquals(listOf<NavKey>(TodayKey), nav.visibleKeys)
    }

    @Test
    fun backFromAnotherTabRootKeepsTodaysDeeperStack() {
        val nav = navigator()
        nav.push(LicensesKey)
        nav.select(TopLevelTab.PRAY)
        assertEquals(listOf<NavKey>(TodayKey, LicensesKey, PrayKey), nav.visibleKeys)

        assertTrue(nav.back())
        assertEquals(listOf<NavKey>(TodayKey, LicensesKey), nav.visibleKeys)
        assertTrue(nav.back())
        assertEquals(listOf<NavKey>(TodayKey), nav.visibleKeys)
        assertFalse(nav.back())
    }

    @Test
    fun pushingATabRootSwitchesToThatTabKeepingItsStack() {
        val nav = navigator()
        nav.select(TopLevelTab.ME)
        nav.push(LicensesKey)
        nav.select(TopLevelTab.TODAY)

        nav.push(MeKey)
        assertEquals(TopLevelTab.ME, nav.selectedTab)
        assertEquals(listOf<NavKey>(TodayKey, MeKey, LicensesKey), nav.visibleKeys)
        assertEquals(listOf<NavKey>(TodayKey), nav.stack(TopLevelTab.TODAY))
    }

    @Test
    fun aKeyAppearsOncePerStack() {
        val nav = navigator()
        nav.select(TopLevelTab.ME)
        nav.push(DesignCatalogKey)
        nav.push(DesignCatalogKey) // double tap
        assertEquals(listOf<NavKey>(MeKey, DesignCatalogKey), nav.stack(TopLevelTab.ME))

        nav.push(LicensesKey)
        nav.push(DesignCatalogKey) // already below: go back to it
        assertEquals(listOf<NavKey>(MeKey, DesignCatalogKey), nav.stack(TopLevelTab.ME))
    }

    @Test
    fun everyTabNeedsAStackStartingAtItsRoot() {
        assertFailsWith<IllegalArgumentException> {
            TabNavigator(TopLevelTab.entries.filter { it != TopLevelTab.PRAY }.associateWith { mutableListOf<NavKey>(it.root) })
        }
        assertFailsWith<IllegalArgumentException> {
            TabNavigator(TopLevelTab.entries.associateWith { mutableListOf<NavKey>(if (it == TopLevelTab.ME) TodayKey else it.root) })
        }
    }
}
