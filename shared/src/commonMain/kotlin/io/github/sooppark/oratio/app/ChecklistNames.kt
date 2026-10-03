package io.github.sooppark.oratio.app

import io.github.sooppark.oratio.core.data.settings.ChecklistItem

/**
 * The plain Korean name of a checklist item, as the 나 settings list shows it. The 오늘
 * checklist may show a seasonal variant instead (부활 시기의 삼종기도 → 부활 삼종기도); the stored
 * id never changes.
 */
internal val ChecklistItem.displayName: String
    get() = when (this) {
        ChecklistItem.ANGELUS -> "삼종기도"
        ChecklistItem.MORNING -> "아침기도"
        ChecklistItem.EVENING -> "저녁기도"
        ChecklistItem.ROSARY -> "묵주기도"
        ChecklistItem.EXAMEN -> "성찰"
    }
