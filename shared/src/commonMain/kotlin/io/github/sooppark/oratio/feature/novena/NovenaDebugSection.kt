package io.github.sooppark.oratio.feature.novena

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.sooppark.oratio.app.DebugControls
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioButtonVariant
import io.github.sooppark.oratio.core.designsystem.component.OratioSectionHeader
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus

/**
 * Debug builds only: moves the app's date so day numbers, the 03:00 turn and the 기록이 없는 날
 * prompt can be checked on the iOS simulator, whose clock cannot be changed. The shift lives in
 * memory (a restart returns to the real time); records written meanwhile are real — use throwaway
 * novenas.
 */
@Composable
internal fun NovenaDebugSection(debug: DebugControls, prayerDay: LocalDate) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
        OratioSectionHeader("개발자", supporting = "앱 기도일 ${NovenaCopy.shortDate(prayerDay)}")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        ) {
            DebugButton("앱 날짜 하루 넘기기") { debug.shiftDays(1) }
            DebugButton("앱 날짜 사흘 넘기기") { debug.shiftDays(3) }
            DebugButton("앱 날짜를 2026-07-03로") { debug.setLocalNow(DOCS_02_EXAMPLE) }
            DebugButton("실제 시각으로") { debug.resetClock() }
        }
    }
}

@Composable
private fun DebugButton(label: String, onClick: () -> Unit) {
    OratioButton(label, onClick = onClick, variant = OratioButtonVariant.Secondary)
}

/** The same local time [days] days later. */
private fun DebugControls.shiftDays(days: Int) {
    val now = now()
    setLocalNow(LocalDateTime(now.date.plus(days, DateTimeUnit.DAY), now.time))
}

/** docs/02 §8-4 example: a novena started on this day ends on 2026-08-25. */
private val DOCS_02_EXAMPLE = LocalDateTime(2026, 7, 3, 12, 0)
