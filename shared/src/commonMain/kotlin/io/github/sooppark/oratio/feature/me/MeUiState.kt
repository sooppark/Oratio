package io.github.sooppark.oratio.feature.me

import io.github.sooppark.oratio.app.ClockPreset
import io.github.sooppark.oratio.app.displayName
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.ThemeMode
import io.github.sooppark.oratio.core.data.time.PrayerDay
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.time.Duration

/** What the 나 screen shows: the settings it edits, already labelled. */
internal data class MeUiState(
    /** Every checklist item, in [ChecklistItem] order, with whether 오늘 shows it. */
    val checklist: List<ChecklistToggle>,
    val themeMode: ThemeMode,
    /** null = 자동 (the day's liturgical colour). */
    val pinnedAccent: PinnedAccent?,
    /** The 개발자 section; null in release builds. */
    val developer: DeveloperUiState? = null,
)

/** What the 개발자 section shows (debug builds): the clock presets and the app's clock, updated every second. */
internal data class DeveloperUiState(
    val clockPresets: List<ClockPreset>,
    val clock: DebugClockStatus,
)

internal data class ChecklistToggle(
    val item: ChecklistItem,
    val label: String,
    val description: String?,
    val enabled: Boolean,
)

internal fun meUiState(settings: AppSettings, developer: DeveloperUiState? = null): MeUiState = MeUiState(
    checklist = ChecklistItem.entries.map { item ->
        ChecklistToggle(
            item = item,
            label = item.displayName,
            description = if (item == ChecklistItem.ANGELUS) "부활 시기에는 부활 삼종기도로 바뀌어요" else null,
            enabled = item in settings.enabledChecklist,
        )
    },
    themeMode = settings.themeMode,
    pinnedAccent = settings.pinnedAccent,
    developer = developer,
)

/** [this] with [item] turned on or off in the 오늘 checklist; the other items are kept. */
internal fun AppSettings.withChecklistItem(item: ChecklistItem, enabled: Boolean): AppSettings =
    copy(enabledChecklist = if (enabled) enabledChecklist + item else enabledChecklist - item)

/** Chip label of a theme mode. */
internal val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "시스템 설정"
        ThemeMode.LIGHT -> "라이트"
        ThemeMode.DARK -> "다크"
    }

/** Chip label of a pinned accent: the colour named in words, never by the swatch alone. */
internal val PinnedAccent.label: String
    get() = when (this) {
        PinnedAccent.GREEN -> "녹색"
        PinnedAccent.VIOLET -> "자색"
        PinnedAccent.ROSE -> "장미색"
        PinnedAccent.GOLD -> "금색"
        PinnedAccent.RED -> "홍색"
    }

/** Chip label for "no pinned accent". */
internal const val AUTO_ACCENT_LABEL: String = "자동"

/** Status of the debug clock for the 개발자 section. */
internal data class DebugClockStatus(
    /** "앱 시각 2026-04-05 02:59:41 · 기도일 2026-04-04". */
    val summary: String,
    /** Whether the app's clock is shifted from the real time. */
    val shifted: Boolean,
) {
    val note: String
        get() = if (shifted) "시계를 옮긴 상태예요. 앱을 다시 켜면 실제 시각으로 돌아가요." else "실제 시각이에요."
}

internal fun debugClockStatus(now: LocalDateTime, boundary: LocalTime, offset: Duration): DebugClockStatus {
    val time = "${now.date} ${now.hour.twoDigits()}:${now.minute.twoDigits()}:${now.second.twoDigits()}"
    return DebugClockStatus(
        summary = "앱 시각 $time · 기도일 ${PrayerDay.of(now, boundary)}",
        shifted = offset != Duration.ZERO,
    )
}

private fun Int.twoDigits(): String = toString().padStart(2, '0')
