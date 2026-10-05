package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import kotlinx.datetime.LocalDate

// Which day a rosary belongs to (docs/02 §8-3 결정). Every write takes the prayer day of the screen
// the user acted on; anything started before the boundary (03:00) belongs to the previous prayer day.

/**
 * The set prayed on the snapshot's prayer day (RVM 38): at 01:00 on Saturday it is still Friday's
 * prayer, so Friday's set — the same day the rosary will be recorded on.
 */
internal fun defaultMystery(snapshot: TodaySnapshot): RosaryMystery = RosaryMystery.forWeekday(snapshot.prayerDay.dayOfWeek)

/** The user's pick on the start screen, else the set asked for (F3 opens a novena day's set), else the day's set. */
internal fun chosenMystery(userChoice: RosaryMystery?, requested: RosaryMystery?, snapshot: TodaySnapshot): RosaryMystery =
    userChoice ?: requested ?: defaultMystery(snapshot)

/** A new rosary of [mystery] at the cross, recorded on the prayer day it is started on. */
internal fun newProgress(mystery: RosaryMystery, snapshot: TodaySnapshot): RosaryProgress =
    RosaryProgress(mystery, RosarySection.OPENING, bead = 0, prayerDay = snapshot.prayerDay)

/**
 * The day a rosary from another prayer day moves to when it is resumed (or its praying screen is
 * opened again): [snapshot]'s prayer day, so a rosary continued on a new day is that day's prayer.
 * Any other day moves, an earlier one too (the clock or time zone was set back): the record goes on
 * the day on screen. Null when it already belongs to [snapshot]'s prayer day.
 */
internal fun redatedDay(progress: RosaryProgress, snapshot: TodaySnapshot): LocalDate? =
    snapshot.prayerDay.takeIf { it != progress.prayerDay }
