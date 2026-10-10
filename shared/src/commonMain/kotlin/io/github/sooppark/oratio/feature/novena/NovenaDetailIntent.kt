package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import kotlinx.datetime.LocalDate

/**
  * 사용자가 9일기도 상세 화면에서 하는 일. 담긴 기도일은 모두 화면에 보이는 것이며
  * "지금"이 아니다. 02:59의 체크는 03:00 이후에 닿아도 어제의 날에 속한다(design-review D-6).
 */
internal sealed interface NovenaDetailIntent {
    /** 오늘 카드의 체크 줄. */
    data class DayChecked(val day: Int, val done: Boolean, val prayerDay: LocalDate) : NovenaDetailIntent

    /** 날짜 패널이나 격자 동작: [action]이 말하는 대로 [day]를 기록하거나(그날 날짜로, 보충) 지운다. */
    data class DayActionChosen(val day: Int, val action: DayAction, val prayerDay: LocalDate) : NovenaDetailIntent

    /** 보충하기. */
    data class KeepMissedClicked(val prayerDay: LocalDate) : NovenaDetailIntent

    /** 이어 가기. */
    data class ContinueMissedClicked(val prayerDay: LocalDate) : NovenaDetailIntent

    /** 날에서 연 묵주기도는 그 날을 표시하지 않는다(design-review D-5). 화면이 이를 알려 준다. */
    data class OpenRosaryClicked(val mystery: RosaryMystery) : NovenaDetailIntent

    data object EditIntentionClicked : NovenaDetailIntent

    /** 보관하기, 화면 안 확인 뒤에. */
    data object ArchiveConfirmed : NovenaDetailIntent

    /** 삭제하기, 화면 안 확인 뒤에. */
    data object DeleteConfirmed : NovenaDetailIntent

    data object BackClicked : NovenaDetailIntent
}

/** 상세 화면이 Route에 시키는 일회성 일. */
internal sealed interface NovenaDetailEffect {
    data class OpenRosary(val mystery: RosaryMystery) : NovenaDetailEffect

    data object OpenIntentionEditor : NovenaDetailEffect

    /** 9일기도가 없어졌다(여기서 삭제했거나 처음부터 없었다): 떠난다. */
    data object Gone : NovenaDetailEffect

    data object NavigateBack : NovenaDetailEffect
}
