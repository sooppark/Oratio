package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import kotlinx.datetime.LocalDate

/**
 * What the user does on a novena's detail screen. Every prayer day carried is the one shown on
 * screen, not "now": a tick at 02:59 belongs to yesterday's day even if it lands after 03:00 (design-review D-6).
 */
internal sealed interface NovenaDetailIntent {
    /** The today card's check row. */
    data class DayChecked(val day: Int, val done: Boolean, val prayerDay: LocalDate) : NovenaDetailIntent

    /** A day panel or grid action: records [day] as [action] says (on its date, make-up) or clears it. */
    data class DayActionChosen(val day: Int, val action: DayAction, val prayerDay: LocalDate) : NovenaDetailIntent

    /** 보충하기. */
    data class KeepMissedClicked(val prayerDay: LocalDate) : NovenaDetailIntent

    /** 이어 가기. */
    data class ContinueMissedClicked(val prayerDay: LocalDate) : NovenaDetailIntent

    /** A rosary opened from a day does not mark that day (design-review D-5); the screen says so. */
    data class OpenRosaryClicked(val mystery: RosaryMystery) : NovenaDetailIntent

    data object EditIntentionClicked : NovenaDetailIntent

    /** 보관하기, after the inline confirmation. */
    data object ArchiveConfirmed : NovenaDetailIntent

    /** 삭제하기, after the inline confirmation. */
    data object DeleteConfirmed : NovenaDetailIntent

    data object BackClicked : NovenaDetailIntent
}

/** One-off things the detail screen asks its Route to do. */
internal sealed interface NovenaDetailEffect {
    data class OpenRosary(val mystery: RosaryMystery) : NovenaDetailEffect

    data object OpenIntentionEditor : NovenaDetailEffect

    /** The novena is gone (deleted here, or it never existed): leave. */
    data object Gone : NovenaDetailEffect

    data object NavigateBack : NovenaDetailEffect
}
