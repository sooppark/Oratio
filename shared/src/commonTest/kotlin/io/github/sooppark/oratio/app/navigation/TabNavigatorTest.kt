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
        // when & then
        assertEquals(listOf("오늘", "기도", "함께", "나"), TopLevelTab.entries.map { it.label })
        assertEquals(listOf(OratioIcon.Today, OratioIcon.Pray, OratioIcon.Together, OratioIcon.Me), TopLevelTab.entries.map { it.icon })
        assertEquals(listOf(TodayKey, PrayKey, TogetherKey, MeKey), TopLevelTab.entries.map { it.root })
        assertEquals(TopLevelTab.TODAY, TopLevelTab.HOME)
        TopLevelTab.entries.forEach { assertEquals(it, TopLevelTab.ofRoot(it.root)) }
        assertNull(TopLevelTab.ofRoot(DesignCatalogKey))
    }

    @Test
    fun startsOnTodayWithEveryTabAtItsRoot() {
        // when
        val nav = navigator()

        // then
        assertEquals(TopLevelTab.TODAY, nav.selectedTab)
        assertEquals(listOf<NavKey>(TodayKey), nav.visibleKeys)
        TopLevelTab.entries.forEach { assertEquals(listOf<NavKey>(it.root), nav.stack(it)) }
    }

    @Test
    fun anotherTabIsShownOnTopOfToday() {
        // given
        val nav = navigator()

        // when
        nav.select(TopLevelTab.PRAY)

        // then
        assertEquals(TopLevelTab.PRAY, nav.selectedTab)
        assertEquals(listOf(TopLevelTab.TODAY, TopLevelTab.PRAY), nav.visibleTabs)
        assertEquals(listOf<NavKey>(TodayKey, PrayKey), nav.visibleKeys)
    }

    @Test
    fun pushOpensOnTheSelectedTabAndTabsKeepTheirStacks() {
        // given
        val nav = navigator()

        // when
        nav.select(TopLevelTab.ME)
        nav.push(DesignCatalogKey)

        // then
        assertEquals(listOf<NavKey>(TodayKey, MeKey, DesignCatalogKey), nav.visibleKeys)

        // when
        nav.select(TopLevelTab.TOGETHER)

        // then
        assertEquals(listOf<NavKey>(TodayKey, TogetherKey), nav.visibleKeys)

        // when
        nav.select(TopLevelTab.ME)

        // then
        assertEquals(listOf<NavKey>(TodayKey, MeKey, DesignCatalogKey), nav.visibleKeys)
        assertEquals(listOf<NavKey>(TogetherKey), nav.stack(TopLevelTab.TOGETHER))
    }

    @Test
    fun selectingTheSelectedTabAgainReturnsItToItsRootOnly() {
        // given
        val nav = navigator()
        nav.push(DesignCatalogKey) // 오늘 탭에서
        nav.select(TopLevelTab.ME)
        nav.push(LicensesKey)

        // when
        nav.select(TopLevelTab.ME)

        // then
        assertEquals(TopLevelTab.ME, nav.selectedTab)
        assertEquals(listOf<NavKey>(MeKey), nav.stack(TopLevelTab.ME))
        assertEquals(listOf<NavKey>(TodayKey, DesignCatalogKey), nav.stack(TopLevelTab.TODAY))

        // when
        nav.select(TopLevelTab.ME) // 이미 루트이므로 바뀌는 것이 없다

        // then
        assertEquals(listOf<NavKey>(TodayKey, DesignCatalogKey, MeKey), nav.visibleKeys)

        // when
        nav.select(TopLevelTab.TODAY)
        nav.select(TopLevelTab.TODAY) // 오늘 탭도 마찬가지다

        // then
        assertEquals(listOf<NavKey>(TodayKey), nav.visibleKeys)
    }

    @Test
    fun backPopsThenGoesToTodayThenLetsTheSystemHandleIt() {
        // given
        val nav = navigator()
        nav.select(TopLevelTab.ME)
        nav.push(LicensesKey)

        // when & then
        assertTrue(nav.back())

        // then
        assertEquals(listOf<NavKey>(TodayKey, MeKey), nav.visibleKeys)

        // when & then
        assertTrue(nav.back()) // 나 탭의 루트에서는 오늘 탭으로 돌아간다

        // then
        assertEquals(TopLevelTab.TODAY, nav.selectedTab)
        assertEquals(listOf<NavKey>(TodayKey), nav.visibleKeys)
        assertEquals(listOf<NavKey>(MeKey), nav.stack(TopLevelTab.ME))

        // when & then
        assertFalse(nav.back()) // 오늘 탭의 루트다

        // then
        assertEquals(listOf<NavKey>(TodayKey), nav.visibleKeys)
    }

    @Test
    fun backFromAnotherTabRootKeepsTodaysDeeperStack() {
        // given
        val nav = navigator()
        nav.push(LicensesKey)
        nav.select(TopLevelTab.PRAY)
        assertEquals(listOf<NavKey>(TodayKey, LicensesKey, PrayKey), nav.visibleKeys)

        // when & then
        assertTrue(nav.back())

        // then
        assertEquals(listOf<NavKey>(TodayKey, LicensesKey), nav.visibleKeys)

        // when & then
        assertTrue(nav.back())

        // then
        assertEquals(listOf<NavKey>(TodayKey), nav.visibleKeys)

        // when & then
        assertFalse(nav.back())
    }

    @Test
    fun pushingATabRootSwitchesToThatTabKeepingItsStack() {
        // given
        val nav = navigator()
        nav.select(TopLevelTab.ME)
        nav.push(LicensesKey)
        nav.select(TopLevelTab.TODAY)

        // when
        nav.push(MeKey)

        // then
        assertEquals(TopLevelTab.ME, nav.selectedTab)
        assertEquals(listOf<NavKey>(TodayKey, MeKey, LicensesKey), nav.visibleKeys)
        assertEquals(listOf<NavKey>(TodayKey), nav.stack(TopLevelTab.TODAY))
    }

    @Test
    fun aKeyAppearsOncePerStack() {
        // given
        val nav = navigator()
        nav.select(TopLevelTab.ME)

        // when
        nav.push(DesignCatalogKey)
        nav.push(DesignCatalogKey) // 두 번 누름

        // then
        assertEquals(listOf<NavKey>(MeKey, DesignCatalogKey), nav.stack(TopLevelTab.ME))

        // when
        nav.push(LicensesKey)
        nav.push(DesignCatalogKey) // 이미 아래에 있으므로 그 자리로 돌아간다

        // then
        assertEquals(listOf<NavKey>(MeKey, DesignCatalogKey), nav.stack(TopLevelTab.ME))
    }

    @Test
    fun everyTabNeedsAStackStartingAtItsRoot() {
        // when & then
        assertFailsWith<IllegalArgumentException> {
            TabNavigator(TopLevelTab.entries.filter { it != TopLevelTab.PRAY }.associateWith { mutableListOf<NavKey>(it.root) })
        }

        // when & then
        assertFailsWith<IllegalArgumentException> {
            TabNavigator(TopLevelTab.entries.associateWith { mutableListOf<NavKey>(if (it == TopLevelTab.ME) TodayKey else it.root) })
        }
    }
}
