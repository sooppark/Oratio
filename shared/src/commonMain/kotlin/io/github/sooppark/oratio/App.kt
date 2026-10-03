package io.github.sooppark.oratio

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.SystemBarsEffect
import io.github.sooppark.oratio.app.resolveTheme
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.designsystem.DesignCatalog
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.oratioColors
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar

/**
 * Shared UI root hosted by MainActivity (Android) and MainViewController (iOS).
 *
 * Reads the saved settings, keeps "today" current through [AppGraph]'s TodayProvider (midnight,
 * the prayer-day boundary, time zone changes, returning to the app), resolves the theme from both
 * and applies it to the system bars. Until the settings are read (a few milliseconds) only the
 * paper colour of the system theme is drawn, so a saved dark theme never flashes light.
 *
 * Content for now: the design catalog (a verification harness) in the resolved accent.
 */
@Composable
fun App(graph: AppGraph) {
    val systemDark = isSystemInDarkTheme()
    val settings by remember(graph) { graph.settings.settings }.collectAsStateWithLifecycle(initialValue = null)
    val loaded = settings
    if (loaded == null) {
        Box(Modifier.fillMaxSize().background(oratioColors(OratioAccent.Green, systemDark).paper))
    } else {
        ThemedApp(graph, loaded, systemDark)
    }
}

@Composable
private fun ThemedApp(graph: AppGraph, settings: AppSettings, systemDark: Boolean) {
    val initialToday = remember(graph) { graph.today.snapshotNow(settings.prayerDayBoundary) }
    val today by remember(graph) { graph.today.today }.collectAsStateWithLifecycle(initialValue = initialToday)
    // Timers do not run while an Android device sleeps; re-read the clock whenever the app comes back.
    LifecycleResumeEffect(graph) {
        graph.today.refresh()
        onPauseOrDispose { }
    }

    val calendarDay = remember(today.calendarDate) { LiturgicalCalendar.dayOf(today.calendarDate) }
    val theme = resolveTheme(settings, calendarDay, systemDark)
    SystemBarsEffect(settings.themeMode, theme.darkTheme)

    OratioTheme(
        accent = theme.accent,
        darkTheme = theme.darkTheme,
        highContrast = theme.highContrast,
        prayerScale = theme.prayerScale,
    ) {
        Box(Modifier.fillMaxSize().background(OratioTheme.colors.paper)) {
            // The catalog keeps its own theme state, started from the system setting: keyed on the
            // resolved dark flag so it restarts in the theme the bars now use (docs/06 §3-9).
            key(theme.darkTheme) {
                DesignCatalog(initialAccent = theme.accent)
            }
        }
    }
}
