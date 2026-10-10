package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.app.navigation.NovenaFormMode
import kotlinx.datetime.LocalDate

/** What the user does on the 54일·9일기도 list. */
internal sealed interface NovenaListIntent {
    /** 보충하기 on the prompt of novena [novenaId] shown for [prayerDay]. */
    data class KeepMissedClicked(val novenaId: Long, val prayerDay: LocalDate) : NovenaListIntent

    /** 이어 가기 on the prompt of novena [novenaId] shown for [prayerDay]. */
    data class ContinueMissedClicked(val novenaId: Long, val prayerDay: LocalDate) : NovenaListIntent

    /** 열기 on an active card, or a past row. */
    data class NovenaClicked(val novenaId: Long) : NovenaListIntent

    /** 새 기도 시작하기 or 진행 중인 기도 가져오기. */
    data class StartClicked(val mode: NovenaFormMode) : NovenaListIntent

    data object BackClicked : NovenaListIntent
}

/** One-off things the list asks its Route to do: open the screens it links to. */
internal sealed interface NovenaListEffect {
    data class OpenDetail(val novenaId: Long) : NovenaListEffect

    data class OpenForm(val mode: NovenaFormMode) : NovenaListEffect

    data object NavigateBack : NovenaListEffect
}
