package io.github.sooppark.oratio.feature.me

import io.github.sooppark.oratio.core.data.settings.ChecklistItem

/** 사용자가 나 화면에서 하는 일. 체크리스트는 바로 저장된다. */
internal sealed interface MeIntent {
    /** 오늘 체크리스트 항목을 켰거나 껐다. */
    data class ChecklistItemChanged(val item: ChecklistItem, val enabled: Boolean) : MeIntent

    /** 오른쪽 위 설정 버튼. */
    data object OpenSettings : MeIntent
}

/** 나 화면이 Route에 시키는 일회성 일: 설정 화면을 연다. */
internal sealed interface MeEffect {
    data object OpenSettings : MeEffect
}
