package io.github.sooppark.oratio.feature.today

import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.platform.LinkTarget
import io.github.sooppark.oratio.platform.OfficialLink
import kotlinx.datetime.LocalDate

/**
  * 사용자가 오늘 화면과 그 안의 진행 중인 54일·9일기도 섹션에서 하는 일(섹션도 이 인텐트를
  * 받는다. 별도 화면이 아니라 이 화면의 일부이다). 쓰기를 하는 인텐트는 모두
  * "지금"이 아니라 화면에 보이는 목록의 기도일을 담는다. 03:00 직후의 탭도
  * 사용자가 보던 목록에 속한다.
 */
internal sealed interface TodayIntent {
    /** [prayerDay]에서 체크리스트 줄을 체크하거나 해제했다. */
    data class CheckChanged(val prayerDay: LocalDate, val item: ChecklistItem, val done: Boolean) : TodayIntent

    /** 바로가기나 실패 카드의 웹에서 열기 / 스토어에서 받기를 눌렀다. */
    data class OpenOfficial(val link: OfficialLink, val target: LinkTarget = LinkTarget.AUTO) : TodayIntent

    /** 실패 카드의 닫기. */
    data object DismissLinkFailure : TodayIntent

    /** 빈 체크리스트의 기도 고르기. */
    data object OpenMe : TodayIntent

    /** [prayerDay]에서 9일기도 줄을 체크하거나 해제했다. 묵주기도는 체크하지 않는다(잠정 P13). */
    data class NovenaPrayedChanged(val prayerDay: LocalDate, val novenaId: Long, val day: Int, val done: Boolean) : TodayIntent

    /** [prayerDay]에 표시된 기록이 없는 날 안내의 이어 가기. */
    data class ContinueNovena(val novenaId: Long, val prayerDay: LocalDate) : TodayIntent

    /** [prayerDay]에 표시된 기록이 없는 날 안내의 보충하기. */
    data class KeepNovena(val novenaId: Long, val prayerDay: LocalDate) : TodayIntent
}

/** 오늘 화면이 Route에 시키는 일회성 일. */
internal sealed interface TodayEffect {
    /** 나 탭으로 이동한다. */
    data object OpenMe : TodayEffect
}
