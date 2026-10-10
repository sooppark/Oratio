package io.github.sooppark.oratio.app

import io.github.sooppark.oratio.core.data.settings.ChecklistItem

/**
 * 체크리스트 항목의 평범한 한국어 이름이며 나 설정 목록이 그대로 보여 준다. 오늘 체크리스트는 시기별 변형을
 * 대신 보여 줄 수 있다(부활 시기의 삼종기도 → 부활 삼종기도). 저장된 id는 바뀌지 않는다.
 */
internal val ChecklistItem.displayName: String
    get() = when (this) {
        ChecklistItem.ANGELUS -> "삼종기도"
        ChecklistItem.MORNING -> "아침기도"
        ChecklistItem.EVENING -> "저녁기도"
        ChecklistItem.ROSARY -> "묵주기도"
        ChecklistItem.EXAMEN -> "성찰"
    }
