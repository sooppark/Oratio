package io.github.sooppark.oratio.feature.me

import io.github.sooppark.oratio.app.ClockPreset
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.ThemeMode

/** What the user does on the 나 screen. Every setting is stored at once. */
internal sealed interface MeIntent {
    /** An 오늘 checklist item was turned on or off. */
    data class ChecklistItemChanged(val item: ChecklistItem, val enabled: Boolean) : MeIntent

    data class ThemeModeSelected(val mode: ThemeMode) : MeIntent

    /** Pins [accent]; null returns to 자동 (the day's liturgical colour). */
    data class PinnedAccentSelected(val accent: PinnedAccent?) : MeIntent

    data object OpenLicenses : MeIntent

    /** 개발자 section (debug builds). */
    data object OpenDesignCatalog : MeIntent

    /** 개발자 section: moves the app's clock to [preset]. */
    data class ClockPresetSelected(val preset: ClockPreset) : MeIntent

    /** 개발자 section: 실제 시각으로. */
    data object ClockReset : MeIntent
}

/** One-off things the 나 screen asks its Route to do: open the screens it links to. */
internal sealed interface MeEffect {
    data object OpenLicenses : MeEffect

    data object OpenDesignCatalog : MeEffect
}
