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
 * 4탭 셸의 내비게이션 규칙. Compose UI 없이 단위 테스트할 수 있도록 평범한 리스트로 구현한다.
 *
 * 탭마다 뿌리([TopLevelTab.root])에서 시작하고 비는 일이 없는 백스택을 하나씩 가진다.
 * 화면에는 [TopLevelTab.HOME](오늘) 스택 위에 선택한 탭의 스택이 올라간다
 * ([visibleKeys]). 그래서 다른 탭의 뿌리에서 뒤로 가면 오늘을 거쳐 홈으로 간다(Navigation 3의
 * "multiple back stacks" 방식).
 *
 * - [select]: 각 탭의 스택을 유지한 채 탭을 바꾼다. 현재 탭을 다시 선택하면 그 탭의 뿌리로 돌아간다.
 * - [push]: 선택한 탭에 화면을 연다(탭 뿌리 키이면 그 탭으로 전환한다).
 * - [back]: 선택한 탭을 한 단계 뒤로 보낸다. 탭의 뿌리에서는 오늘로 가고, 오늘의 뿌리에서는
 *   false를 돌려 시스템이 처리하게 한다(Android는 앱을 떠난다).
 *
 * 키는 스택마다 한 번만 나타난다. 이미 스택에 있는 키를 push하면 그 키로 돌아간다. 같은 뿌리가
 * 아닌 키를 오늘과 다른 탭에 함께 push하지 않는다(두 스택이 같은 키로 화면에 함께 놓이게 된다).
 *
 * @param stacks 탭마다 하나씩인 변경 가능한 백스택(앱은 Navigation 3 `NavBackStack`을 넘긴다).
 * @param selectedTab 관찰 가능한 선택값(앱은 저장 가능한 Compose 상태를 넘긴다).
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

    /** [tab]의 백스택. 뿌리가 먼저다. */
    fun stack(tab: TopLevelTab): List<NavKey> = stacks.getValue(tab)

    /** 스택이 화면에 올라간 탭. 아래부터 오늘, 그다음 다른 탭이면 선택한 탭이다. */
    val visibleTabs: List<TopLevelTab>
        get() = if (selectedTab == TopLevelTab.HOME) listOf(TopLevelTab.HOME) else listOf(TopLevelTab.HOME, selectedTab)

    /** 화면이 보여 줄 키. 아래부터이며 마지막 키가 현재 화면이다. */
    val visibleKeys: List<NavKey>
        get() = visibleTabs.flatMap { stack(it) }

    /** [tab]으로 전환한다. 이미 선택한 탭이면 그 탭의 뿌리로 돌린다. */
    fun select(tab: TopLevelTab) {
        if (tab == selectedTab) popToRoot(tab) else selectedTab = tab
    }

    /** 선택한 탭에 [key]를 연다. [key]가 탭의 뿌리이면 그 탭으로 전환한다. */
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

    /** 한 단계 뒤로 간다. 오늘의 뿌리에서만 false를 돌리며, 이때는 시스템이 뒤로 가기를 처리한다. */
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
 * 앱의 [TabNavigator]. 리컴포지션, 구성 변경, (Android의) 프로세스 종료를 거쳐도 유지한다.
 * 탭마다 스택은 [appSavedStateConfiguration]으로 저장하는 Navigation 3 백스택이고,
 * 선택한 탭은 이름으로 저장한다.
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
 * 화면에 보일 엔트리. 모든 탭의 스택을 매 컴포지션마다 장식해, 다른 탭을 보여 주는 동안에도
 * 각 탭이 화면의 저장 상태(스크롤, `rememberSaveable`)와 ViewModel을 유지한다.
 * 그리고 [TabNavigator.visibleTabs]의 스택을 이어 붙인다.
 *
 * ViewModel은 엔트리에 묶인다. 처음 보일 때 만들고 엔트리가 pop되면 지운다. 탭마다 장식자가
 * 따로 있어서 같은 키가 두 탭에 있어도 상태를 공유하지 않는다.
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
