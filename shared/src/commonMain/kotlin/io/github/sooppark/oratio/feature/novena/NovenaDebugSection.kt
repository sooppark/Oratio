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
 * 디버그 빌드 전용: 앱의 날짜를 옮겨 일차, 03:00 전환, 기록이 없는 날 안내를 시계를 바꿀 수 없는 iOS 시뮬레이터에서
 * 확인할 수 있게 한다. 이동은 메모리에만 있다(재시작하면 실제 시간으로 돌아간다). 그사이 기록한 것은 실제이므로
 * 버려도 되는 기도를 쓴다.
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

/** [days]일 뒤의 같은 현지 시각. */
private fun DebugControls.shiftDays(days: Int) {
    val now = now()
    setLocalNow(LocalDateTime(now.date.plus(days, DateTimeUnit.DAY), now.time))
}

/** docs/02 §8-4 예: 이날 시작한 기도는 2026-08-25에 끝난다. */
private val DOCS_02_EXAMPLE = LocalDateTime(2026, 7, 3, 12, 0)
