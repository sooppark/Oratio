package io.github.sooppark.oratio.core.data.rosary

import kotlinx.datetime.LocalDate

/**
 * Where the one unfinished rosary stopped (docs/02 §8-3: saved on every tap, resumed after a kill,
 * a call or a reboot). What a section and a bead mean belongs to the rosary feature, which clamps
 * them to its bundled order, so a later order edit keeps the user in the same decade.
 *
 * @property section 0 = 시작, 1..5 = 단, 6 = 마침.
 * @property bead position within [section], from 0: the bead being prayed now (not yet tapped).
 * @property prayerDay the prayer day this rosary will be recorded on: the day it was started,
 *   explicitly resumed or reopened (docs/02 §8-3 결정).
 */
data class RosaryProgress(
    val mystery: RosaryMystery,
    val section: Int,
    val bead: Int,
    val prayerDay: LocalDate,
)

/**
 * The user's rosary choices. Stored in the rosary file, so a corrupt rosary file resets them too
 * (accepted for P0; they move to the app settings with F6 읽기·접근성).
 */
data class RosaryPreferences(val hapticsEnabled: Boolean = true)
