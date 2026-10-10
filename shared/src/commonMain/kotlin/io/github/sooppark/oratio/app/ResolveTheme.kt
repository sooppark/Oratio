package io.github.sooppark.oratio.app

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.ThemeMode
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.themeAccent

/** [io.github.sooppark.oratio.core.designsystem.OratioTheme]이 필요로 하는 모든 것. 설정과 날짜로 정한다. */
internal data class ResolvedTheme(
    val accent: OratioAccent,
    val darkTheme: Boolean,
    val highContrast: Boolean,
    val prayerScale: Float,
)

/**
 * [calendarDay]의 앱 테마(기도일이 아니라 달력 날짜: docs/03 §3-3).
 * 순수 함수: 시스템 다크 설정은 호출자가 넘긴다.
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
 * 확정된 테마 강조색. 색상이 아니라 강조색 자체가 필요한 화면용이다
 * (디자인 카탈로그가 그 색으로 시작한다). App()가 OratioTheme 옆에서 제공한다.
 */
internal val LocalThemeAccent = staticCompositionLocalOf { OratioAccent.Green }

/** `core:data`는 디자인 시스템과 무관하도록 자체 enum을 저장한다. 이것이 둘을 잇는 다리이다. */
internal fun PinnedAccent.toOratioAccent(): OratioAccent = when (this) {
    PinnedAccent.GREEN -> OratioAccent.Green
    PinnedAccent.VIOLET -> OratioAccent.Violet
    PinnedAccent.ROSE -> OratioAccent.Rose
    PinnedAccent.GOLD -> OratioAccent.Gold
    PinnedAccent.RED -> OratioAccent.Red
}
