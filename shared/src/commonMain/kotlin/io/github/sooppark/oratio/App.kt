package io.github.sooppark.oratio

import androidx.compose.runtime.Composable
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
    DesignCatalog(initialAccent = accent)
}
