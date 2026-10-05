package io.github.sooppark.oratio.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

/**
 * Navigation rules of the 4-tab shell, on plain lists so they are unit-tested without Compose UI.
 *
 * Every tab owns a back stack that starts at its root ([TopLevelTab.root]) and is never empty.
 * On screen is the [TopLevelTab.HOME] (오늘) stack with the selected tab's stack on top of it
 * ([visibleKeys]), so back from another tab's root leads home through 오늘 (the Navigation 3
 * "multiple back stacks" recipe).
 *
 * - [select]: switches tabs, keeping each tab's stack; selecting the current tab again returns
 *   it to its root.
 * - [push]: opens a screen on the selected tab (a tab root key switches to that tab instead).
 * - [back]: pops the selected tab; at a tab root goes to 오늘; at 오늘's root returns false so
 *   the system handles it (Android leaves the app).
 *
 * A key appears at most once per stack: pushing a key that is already in the stack goes back to
 * it. Do not push the same non-root key on 오늘 and on another tab (both stacks would be on
 * screen with the same key).
 *
 * @param stacks one mutable back stack per tab (the app passes Navigation 3 `NavBackStack`s).
 * @param selectedTab observable selection (the app passes saveable Compose state).
 */
@Stable
internal class TabNavigator(
    private val stacks: Map<TopLevelTab, MutableList<NavKey>>,
    selectedTab: MutableState<TopLevelTab> = mutableStateOf(TopLevelTab.HOME),
) {
    init {
        TopLevelTab.entries.forEach { tab ->
            val stack = requireNotNull(stacks[tab]) { "no back stack for $tab" }
            require(stack.firstOrNull() == tab.root) { "the $tab stack must start at ${tab.root}: $stack" }
        }
    }

    var selectedTab: TopLevelTab by selectedTab
        private set

    /** The back stack of [tab], root first. */
    fun stack(tab: TopLevelTab): List<NavKey> = stacks.getValue(tab)

    /** Tabs whose stacks are on screen, bottom first: 오늘, then the selected tab if it is another. */
    val visibleTabs: List<TopLevelTab>
        get() = if (selectedTab == TopLevelTab.HOME) listOf(TopLevelTab.HOME) else listOf(TopLevelTab.HOME, selectedTab)

    /** What the display shows, bottom first; the last key is the current screen. */
    val visibleKeys: List<NavKey>
        get() = visibleTabs.flatMap { stack(it) }

    /** Switches to [tab]; when [tab] is already selected, returns it to its root. */
    fun select(tab: TopLevelTab) {
        if (tab == selectedTab) popToRoot(tab) else selectedTab = tab
    }

    /** Opens [key] on the selected tab, or switches to the tab whose root [key] is. */
    fun push(key: AppKey) {
        val tab = TopLevelTab.ofRoot(key)
        if (tab != null) {
            selectedTab = tab
            return
        }
        val stack = stacks.getValue(selectedTab)
        val existing = stack.indexOf(key)
        if (existing >= 0) {
            while (stack.lastIndex > existing) stack.removeAt(stack.lastIndex)
        } else {
            stack.add(key)
        }
    }

    /** Goes back one step. Returns false only at 오늘's root, where the system should handle back. */
    fun back(): Boolean {
        val stack = stacks.getValue(selectedTab)
        return when {
            stack.size > 1 -> {
                stack.removeAt(stack.lastIndex)
                true
            }
            selectedTab != TopLevelTab.HOME -> {
                selectedTab = TopLevelTab.HOME
                true
            }
            else -> false
        }
    }

    private fun popToRoot(tab: TopLevelTab) {
        val stack = stacks.getValue(tab)
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
    }
}

/**
 * The app's [TabNavigator], kept across recomposition, configuration changes and (Android)
 * process death: each tab's stack is a Navigation 3 back stack saved with
 * [appSavedStateConfiguration], the selected tab is saved by name.
 */
@Composable
internal fun rememberTabNavigator(): TabNavigator {
    val stacks = TopLevelTab.entries.associateWith { tab -> rememberNavBackStack(appSavedStateConfiguration, tab.root) }
    val selectedTab = rememberSaveable(saver = SelectedTabSaver) { mutableStateOf(TopLevelTab.HOME) }
    return remember(stacks, selectedTab) { TabNavigator(stacks, selectedTab) }
}

private val SelectedTabSaver: Saver<MutableState<TopLevelTab>, String> = Saver(
    save = { it.value.name },
    restore = { name -> mutableStateOf(TopLevelTab.entries.firstOrNull { it.name == name } ?: TopLevelTab.HOME) },
)

/**
 * The entries to display: every tab's stack is decorated on every composition — so each tab
 * keeps its screens' saved state (scroll, `rememberSaveable`) and ViewModels while another tab
 * is shown — and the [TabNavigator.visibleTabs] stacks are concatenated.
 *
 * ViewModels are scoped to their entry: created on first display, cleared when the entry is
 * popped. Each tab has its own decorators, so the same key in two tabs would not share state.
 */
@Composable
internal fun TabNavigator.rememberVisibleEntries(entryProvider: (NavKey) -> NavEntry<NavKey>): List<NavEntry<NavKey>> {
    val entriesByTab = TopLevelTab.entries.associateWith { tab ->
        rememberDecoratedNavEntries(
            backStack = stack(tab),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider,
        )
    }
    return visibleTabs.flatMap { entriesByTab.getValue(it) }
}
