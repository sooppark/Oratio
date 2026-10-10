package io.github.sooppark.oratio.feature.me

import io.github.sooppark.oratio.app.displayName
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem

/** 나 화면이 보여 주는 것: 오늘 체크리스트에 보일 기도. 화면 모드·테마 색 등은 설정 화면([SettingsUiState])에 있다. */
internal data class MeUiState(
    /** 모든 체크리스트 항목을 [ChecklistItem] 순서로, 오늘에 보이는지와 함께. */
    val checklist: List<ChecklistToggle>,
)

internal data class ChecklistToggle(
    val item: ChecklistItem,
    val label: String,
    val description: String?,
    val enabled: Boolean,
)

internal fun meUiState(settings: AppSettings): MeUiState = MeUiState(
    checklist = ChecklistItem.entries.map { item ->
        ChecklistToggle(
            item = item,
            label = item.displayName,
            description = if (item == ChecklistItem.ANGELUS) "부활 시기에는 부활 삼종기도로 바뀌어요" else null,
            enabled = item in settings.enabledChecklist,
        )
    },
)

/** 오늘 체크리스트에서 [item]을 켜거나 끈 [this]. 다른 항목은 그대로 둔다. */
internal fun AppSettings.withChecklistItem(item: ChecklistItem, enabled: Boolean): AppSettings =
    copy(enabledChecklist = if (enabled) enabledChecklist + item else enabledChecklist - item)
