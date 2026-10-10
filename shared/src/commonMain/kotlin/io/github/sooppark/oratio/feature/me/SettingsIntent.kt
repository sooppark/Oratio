package io.github.sooppark.oratio.feature.me

import io.github.sooppark.oratio.app.ClockPreset
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.ThemeMode

/** 사용자가 설정 화면에서 하는 일. 설정은 모두 바로 저장된다. */
internal sealed interface SettingsIntent {
    data class ThemeModeSelected(val mode: ThemeMode) : SettingsIntent

    /** [accent]를 고정한다. null이면 자동(그날의 전례 색)으로 돌아간다. */
    data class PinnedAccentSelected(val accent: PinnedAccent?) : SettingsIntent

    data object OpenLicenses : SettingsIntent

    /** 개발자 섹션(디버그 빌드). */
    data object OpenDesignCatalog : SettingsIntent

    /** 개발자 섹션: 앱의 시계를 [preset]으로 옮긴다. */
    data class ClockPresetSelected(val preset: ClockPreset) : SettingsIntent

    /** 개발자 섹션: 실제 시각으로. */
    data object ClockReset : SettingsIntent
}

/** 설정 화면이 Route에 시키는 일회성 일: 연결된 화면을 연다. */
internal sealed interface SettingsEffect {
    data object OpenLicenses : SettingsEffect

    data object OpenDesignCatalog : SettingsEffect
}
