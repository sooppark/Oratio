package io.github.sooppark.oratio.feature.me

import io.github.sooppark.oratio.app.ClockPreset
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.ThemeMode

/** 사용자가 나 화면에서 하는 일. 설정은 모두 바로 저장된다. */
internal sealed interface MeIntent {
    /** 오늘 체크리스트 항목을 켰거나 껐다. */
    data class ChecklistItemChanged(val item: ChecklistItem, val enabled: Boolean) : MeIntent

    data class ThemeModeSelected(val mode: ThemeMode) : MeIntent

    /** [accent]를 고정한다. null이면 자동(그날의 전례 색)으로 돌아간다. */
    data class PinnedAccentSelected(val accent: PinnedAccent?) : MeIntent

    data object OpenLicenses : MeIntent

    /** 개발자 섹션(디버그 빌드). */
    data object OpenDesignCatalog : MeIntent

    /** 개발자 섹션: 앱의 시계를 [preset]으로 옮긴다. */
    data class ClockPresetSelected(val preset: ClockPreset) : MeIntent

    /** 개발자 섹션: 실제 시각으로. */
    data object ClockReset : MeIntent
}

/** 나 화면이 Route에 시키는 일회성 일: 연결된 화면을 연다. */
internal sealed interface MeEffect {
    data object OpenLicenses : MeEffect

    data object OpenDesignCatalog : MeEffect
}
