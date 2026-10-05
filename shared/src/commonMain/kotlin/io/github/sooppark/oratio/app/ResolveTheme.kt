package io.github.sooppark.oratio.app

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.ThemeMode
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.themeAccent

/** Everything [io.github.sooppark.oratio.core.designsystem.OratioTheme] needs, decided from settings and the day. */
internal data class ResolvedTheme(
    val accent: OratioAccent,
    val darkTheme: Boolean,
    val highContrast: Boolean,
    val prayerScale: Float,
)

/**
 * The app theme for [calendarDay] (the calendar date, not the prayer day: docs/03 §3-3).
 * Pure: the caller passes the system dark setting.
 */
internal fun resolveTheme(settings: AppSettings, calendarDay: LiturgicalDay, systemDark: Boolean): ResolvedTheme =
    ResolvedTheme(
        accent = themeAccent(calendarDay, settings.pinnedAccent?.toOratioAccent()),
        darkTheme = when (settings.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        },
        highContrast = settings.highContrast,
        prayerScale = settings.prayerScalePercent / 100f,
    )

/**
 * The resolved theme accent, for screens that need the accent itself rather than its colours
 * (the design catalog starts in it). Provided by App() next to OratioTheme.
 */
internal val LocalThemeAccent = staticCompositionLocalOf { OratioAccent.Green }

/** `core:data` stores its own enum so it stays free of the design system; this is the bridge. */
internal fun PinnedAccent.toOratioAccent(): OratioAccent = when (this) {
    PinnedAccent.GREEN -> OratioAccent.Green
    PinnedAccent.VIOLET -> OratioAccent.Violet
    PinnedAccent.ROSE -> OratioAccent.Rose
    PinnedAccent.GOLD -> OratioAccent.Gold
    PinnedAccent.RED -> OratioAccent.Red
}
