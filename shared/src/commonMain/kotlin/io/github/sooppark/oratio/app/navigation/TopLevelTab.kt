package io.github.sooppark.oratio.app.navigation

import io.github.sooppark.oratio.core.designsystem.component.OratioIcon

/**
  * 아래쪽 네 탭(docs/02 §7), 막대 순서대로. 탭마다 [root]에서 시작하는 자기 백 스택을
  * 가지며, 라벨은 항상 아이콘 옆에 보인다.
 */
internal enum class TopLevelTab(val label: String, val icon: OratioIcon, val root: AppKey) {
    TODAY("오늘", OratioIcon.Today, TodayKey),
    PRAY("기도", OratioIcon.Pray, PrayKey),
    TOGETHER("함께", OratioIcon.Together, TogetherKey),
    ME("나", OratioIcon.Me, MeKey),
    ;

    companion object {
        /** 다른 탭의 루트에서 뒤로 가면 가는 탭이자 앱이 시작하는 곳. */
        val HOME: TopLevelTab = TODAY

        /** 루트가 [key]인 탭. [key]가 탭 루트가 아니면 null이다. */
        fun ofRoot(key: AppKey): TopLevelTab? = entries.firstOrNull { it.root == key }
    }
}
