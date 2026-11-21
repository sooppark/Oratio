package com.soo.oratio.app

import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.data.settings.ThemeMode

/** [com.soo.oratio.core.designsystem.OratioTheme]이 필요로 하는 모든 것. 설정으로 정한다(강조색은 항상 Blue, 2026-10-11). */
internal data class ResolvedTheme(
    val darkTheme: Boolean,
    val highContrast: Boolean,
    val prayerScale: Float,
)

/** 앱 테마. 순수 함수: 시스템 다크 설정은 호출자가 넘긴다. */
internal fun resolveTheme(settings: AppSettings, systemDark: Boolean): ResolvedTheme =
    ResolvedTheme(
        darkTheme = when (settings.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        },
        highContrast = settings.highContrast,
        prayerScale = settings.prayerScalePercent / 100f,
    )
