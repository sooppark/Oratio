package io.github.sooppark.oratio.app.navigation

import io.github.sooppark.oratio.core.designsystem.component.OratioIcon

/**
 * The four bottom tabs (docs/02 §7), in bar order. Each tab keeps its own back stack that
 * starts at [root]; the label is always shown next to the icon.
 */
internal enum class TopLevelTab(val label: String, val icon: OratioIcon, val root: AppKey) {
    TODAY("오늘", OratioIcon.Today, TodayKey),
    PRAY("기도", OratioIcon.Pray, PrayKey),
    TOGETHER("함께", OratioIcon.Together, TogetherKey),
    ME("나", OratioIcon.Me, MeKey),
    ;

    companion object {
        /** The tab back leads to from another tab's root, and where the app starts. */
        val HOME: TopLevelTab = TODAY

        /** The tab whose root is [key], or null when [key] is not a tab root. */
        fun ofRoot(key: AppKey): TopLevelTab? = entries.firstOrNull { it.root == key }
    }
}
