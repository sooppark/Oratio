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

/** 나 화면이 보여 주는 것: 편집하는 설정, 이미 라벨이 붙어 있다. */
internal data class MeUiState(
    /** 모든 체크리스트 항목을 [ChecklistItem] 순서로, 오늘에 보이는지와 함께. */
    val checklist: List<ChecklistToggle>,
    val themeMode: ThemeMode,
    /** null = 자동(그날의 전례 색). */
    val pinnedAccent: PinnedAccent?,
    /** 개발자 섹션. 릴리스 빌드에서는 null이다. */
    val developer: DeveloperUiState? = null,
)

/** 개발자 섹션이 보여 주는 것(디버그 빌드): 시각 프리셋과 앱의 시계(매초 갱신). */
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

/** 오늘 체크리스트에서 [item]을 켜거나 끈 [this]. 다른 항목은 그대로 둔다. */
internal fun AppSettings.withChecklistItem(item: ChecklistItem, enabled: Boolean): AppSettings =
    copy(enabledChecklist = if (enabled) enabledChecklist + item else enabledChecklist - item)

/** 테마 모드의 칩 라벨. */
internal val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "시스템 설정"
        ThemeMode.LIGHT -> "라이트"
        ThemeMode.DARK -> "다크"
    }

/** 고정한 강조색의 칩 라벨: 색을 견본만이 아니라 말로 이름 붙인다. */
internal val PinnedAccent.label: String
    get() = when (this) {
        PinnedAccent.GREEN -> "녹색"
        PinnedAccent.VIOLET -> "자색"
        PinnedAccent.ROSE -> "장미색"
        PinnedAccent.GOLD -> "금색"
        PinnedAccent.RED -> "홍색"
    }

/** "고정한 강조색 없음"의 칩 라벨. */
internal const val AUTO_ACCENT_LABEL: String = "자동"

/** 개발자 섹션의 디버그 시계 상태. */
internal data class DebugClockStatus(
    /** "앱 시각 2026-04-05 02:59:41 · 기도일 2026-04-04". */
    val summary: String,
    /** 앱의 시계가 실제 시각에서 옮겨져 있는지. */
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
