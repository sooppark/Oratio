package io.github.sooppark.oratio.core.data.settings

import kotlinx.datetime.LocalTime

/** App-wide light/dark choice. [SYSTEM] follows the device setting. */
enum class ThemeMode(internal val storageId: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
}

/**
 * Accent the user pinned instead of the day's liturgical colour. This module's own enum:
 * `shared` maps it to the design system's accent, so `core:data` stays free of Compose.
 */
enum class PinnedAccent(internal val storageId: String) {
    GREEN("green"),
    VIOLET("violet"),
    ROSE("rose"),
    GOLD("gold"),
    RED("red"),
}

/** Daily checklist items (F1). [storageId] is what records and settings store; never the ordinal. */
enum class ChecklistItem(val storageId: String) {
    ANGELUS("angelus"),
    MORNING("morning"),
    EVENING("evening"),
    ROSARY("rosary"),
    EXAMEN("examen"),
    ;

    companion object {
        /** The item stored under [storageId], or null for an id this version does not know. */
        fun fromStorageId(storageId: String): ChecklistItem? = entries.firstOrNull { it.storageId == storageId }
    }
}

/**
 * User settings (docs/04 §6-2). Every value is valid by construction of [SettingsRepository]:
 * it stores and emits only [normalized] settings.
 *
 * @property prayerScalePercent in-app prayer text scale, [PRAYER_SCALE_RANGE] in steps of [PRAYER_SCALE_STEP].
 * @property prayerDayBoundary local time at which the prayer day starts (docs/04 §6-2), within
 *   [BOUNDARY_EARLIEST]..[BOUNDARY_LATEST].
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pinnedAccent: PinnedAccent? = null,
    val highContrast: Boolean = false,
    val prayerScalePercent: Int = DEFAULT_PRAYER_SCALE_PERCENT,
    val prayerDayBoundary: LocalTime = DEFAULT_PRAYER_DAY_BOUNDARY,
    val enabledChecklist: Set<ChecklistItem> = DEFAULT_CHECKLIST,
) {
    /** Clamps out-of-range values: scale snapped to the nearest step, boundary into its window. */
    fun normalized(): AppSettings = copy(
        prayerScalePercent = normalizePrayerScale(prayerScalePercent),
        prayerDayBoundary = normalizeBoundary(prayerDayBoundary),
    )

    companion object {
        const val DEFAULT_PRAYER_SCALE_PERCENT: Int = 100
        const val PRAYER_SCALE_STEP: Int = 10
        val PRAYER_SCALE_RANGE: IntRange = 90..200

        val DEFAULT_PRAYER_DAY_BOUNDARY: LocalTime = LocalTime(3, 0)
        val BOUNDARY_EARLIEST: LocalTime = LocalTime(0, 0)
        val BOUNDARY_LATEST: LocalTime = LocalTime(5, 0)

        /** On by default: 삼종기도 and 묵주기도 (product decision, plan §1). */
        val DEFAULT_CHECKLIST: Set<ChecklistItem> = setOf(ChecklistItem.ANGELUS, ChecklistItem.ROSARY)

        internal fun normalizePrayerScale(percent: Int): Int {
            val clamped = percent.coerceIn(PRAYER_SCALE_RANGE)
            val steps = (clamped - PRAYER_SCALE_RANGE.first + PRAYER_SCALE_STEP / 2) / PRAYER_SCALE_STEP
            return (PRAYER_SCALE_RANGE.first + steps * PRAYER_SCALE_STEP).coerceAtMost(PRAYER_SCALE_RANGE.last)
        }

        internal fun normalizeBoundary(boundary: LocalTime): LocalTime {
            // Minute precision: seconds would make the boundary unreadable in the UI.
            val minutes = (boundary.hour * 60 + boundary.minute)
                .coerceIn(BOUNDARY_EARLIEST.minutesOfDay(), BOUNDARY_LATEST.minutesOfDay())
            return LocalTime(minutes / 60, minutes % 60)
        }

        private fun LocalTime.minutesOfDay(): Int = hour * 60 + minute
    }
}
