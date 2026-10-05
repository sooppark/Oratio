package io.github.sooppark.oratio.core.data.rosary

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * The rosary in progress and the rosary preferences, on the device only. One instance per process
 * (the app graph owns it). F5 알림 reads [progress] for its reminder copy; nothing here schedules.
 */
interface RosaryRepository {
    /** The rosary in progress, or null when there is none (or the stored values are incomplete or unknown). Then every change. */
    val progress: Flow<RosaryProgress?>

    val preferences: Flow<RosaryPreferences>

    /** Replaces the rosary in progress (one atomic write of mystery, section, bead and day). */
    suspend fun save(progress: RosaryProgress)

    /** Moves the rosary in progress to [prayerDay] without touching its position; nothing when none is in progress. */
    suspend fun redate(prayerDay: LocalDate)

    /** Forgets the rosary in progress; keeps [preferences]. */
    suspend fun clear()

    suspend fun setHapticsEnabled(enabled: Boolean)
}
