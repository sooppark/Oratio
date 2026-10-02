package io.github.sooppark.oratio

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import io.github.sooppark.oratio.core.designsystem.DesignCatalog
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/**
 * Shared UI root hosted by MainActivity (Android) and MainViewController (iOS).
 *
 * Skeleton: the design catalog (a verification harness, not a product screen) opened in today's
 * liturgical accent. This is the one place that reads the clock; [LiturgicalCalendar] and
 * [themeAccent] stay pure. The date is read once per launch.
 */
@Composable
fun App() {
    val accent = remember {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        themeAccent(LiturgicalCalendar.dayOf(today))
    }
    // The system bar icons follow the system dark setting (MainActivity; the iOS default status bar),
    // and the catalog starts in that setting but keeps its toggles in saved state. Keyed on the
    // setting, the catalog starts in the new setting's theme when it changes, so its paper never
    // keeps the old theme under icons that switched. Saved state is kept per key: on Android the
    // Activity recreation carries the other setting's state along, so switching back restores it
    // (in-catalog dark toggle included); on iOS each switch starts fresh (docs/06 §3-9).
    key(isSystemInDarkTheme()) {
        DesignCatalog(initialAccent = accent)
    }
}
