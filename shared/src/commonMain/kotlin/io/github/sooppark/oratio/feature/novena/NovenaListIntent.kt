package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.app.navigation.NovenaFormMode
import kotlinx.datetime.LocalDate

/** 사용자가 54일·9일기도 목록에서 하는 일. */
internal sealed interface NovenaListIntent {
    /** [prayerDay]에 표시된 9일기도 [novenaId]의 안내에서 보충하기. */
    data class KeepMissedClicked(val novenaId: Long, val prayerDay: LocalDate) : NovenaListIntent

    /** [prayerDay]에 표시된 9일기도 [novenaId]의 안내에서 이어 가기. */
    data class ContinueMissedClicked(val novenaId: Long, val prayerDay: LocalDate) : NovenaListIntent

    /** 진행 중인 카드나 지난 줄의 열기. */
    data class NovenaClicked(val novenaId: Long) : NovenaListIntent

    /** 새 기도 시작하기 또는 진행 중인 기도 가져오기. */
    data class StartClicked(val mode: NovenaFormMode) : NovenaListIntent

    data object BackClicked : NovenaListIntent
}

/** 목록이 Route에 시키는 일회성 일: 연결된 화면을 연다. */
internal sealed interface NovenaListEffect {
    data class OpenDetail(val novenaId: Long) : NovenaListEffect

    data class OpenForm(val mode: NovenaFormMode) : NovenaListEffect

    data object NavigateBack : NovenaListEffect
}
