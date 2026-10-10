package io.github.sooppark.oratio.feature.today

import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.platform.LinkTarget
import io.github.sooppark.oratio.platform.OfficialLink
import kotlinx.datetime.LocalDate

/**
 * What the user does on the 오늘 screen, and in its 진행 중인 54일·9일기도 section (which takes
 * these intents too: it is part of this screen, not a screen of its own). Every intent that writes
 * carries the prayer day of the list on screen, not "now": a tap just after 03:00 still belongs to
 * the list the user was looking at.
 */
internal sealed interface TodayIntent {
    /** A checklist row was ticked or unticked on [prayerDay]. */
    data class CheckChanged(val prayerDay: LocalDate, val item: ChecklistItem, val done: Boolean) : TodayIntent

    /** A shortcut or the failure card's 웹에서 열기 / 스토어에서 받기 was pressed. */
    data class OpenOfficial(val link: OfficialLink, val target: LinkTarget = LinkTarget.AUTO) : TodayIntent

    /** The failure card's 닫기. */
    data object DismissLinkFailure : TodayIntent

    /** 기도 고르기 on the empty checklist. */
    data object OpenMe : TodayIntent

    /** A novena row was ticked or unticked on [prayerDay]; it never ticks 묵주기도 (provisional P13). */
    data class NovenaPrayedChanged(val prayerDay: LocalDate, val novenaId: Long, val day: Int, val done: Boolean) : TodayIntent

    /** 이어 가기 on the 기록이 없는 날 prompt shown for [prayerDay]. */
    data class ContinueNovena(val novenaId: Long, val prayerDay: LocalDate) : TodayIntent

    /** 보충하기 on the 기록이 없는 날 prompt shown for [prayerDay]. */
    data class KeepNovena(val novenaId: Long, val prayerDay: LocalDate) : TodayIntent
}

/** One-off things the 오늘 screen asks its Route to do. */
internal sealed interface TodayEffect {
    /** Go to the 나 tab. */
    data object OpenMe : TodayEffect
}
