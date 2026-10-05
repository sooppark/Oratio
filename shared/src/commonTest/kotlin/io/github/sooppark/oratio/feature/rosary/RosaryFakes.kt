package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.rosary.RosaryPreferences
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.rosary.RosaryRepository
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.time.PrayerDay
import io.github.sooppark.oratio.core.data.time.TodayProvider
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import io.github.sooppark.oratio.platform.HapticAvailability
import io.github.sooppark.oratio.platform.HapticPattern
import io.github.sooppark.oratio.platform.Haptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

// Fakes shared by the rosary ViewModel tests. Writes go to one ordered event log, so a test can
// check what was written and in which order across repositories.

internal val Seoul: TimeZone = TimeZone.of("Asia/Seoul")

/** Wall clock = the Seoul local time [start] + the scheduler's virtual time. */
@OptIn(ExperimentalCoroutinesApi::class) // TestCoroutineScheduler.currentTime
private class SchedulerClock(private val scheduler: TestCoroutineScheduler, private val start: Instant) : Clock {
    override fun now(): Instant = start + scheduler.currentTime.milliseconds
}

/** The day as the app sees it at the Seoul local time [local], boundary 03:00. */
internal fun snapshotAt(local: String): TodaySnapshot {
    val dateTime = LocalDateTime.parse(local)
    val boundary = LocalTime(3, 0)
    return TodaySnapshot(dateTime.date, PrayerDay.of(dateTime, boundary), Seoul, boundary)
}

/** A TodayProvider on virtual time, starting at the Seoul local time [start], boundary 03:00. */
internal fun TestScope.todayProviderAt(start: String): TodayProvider =
    TodayProvider(SchedulerClock(testScheduler, LocalDateTime.parse(start).toInstant(Seoul)), { Seoul }, flowOf(LocalTime(3, 0)))

/**
 * A ViewModel scope that the test can cancel on its own (the screen closing); it ends with the test.
 * Unconfined, like the app's `Dispatchers.Main.immediate`: state follows an action at once. Its work
 * counts as background, so advance virtual time with `advanceTimeBy`, not `advanceUntilIdle`.
 */
@OptIn(ExperimentalCoroutinesApi::class) // UnconfinedTestDispatcher
internal fun TestScope.viewModelScope(): Pair<CoroutineScope, Job> {
    val job = Job(backgroundScope.coroutineContext.job)
    return CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler) + job) to job
}

internal class FakeRosary(
    initial: RosaryProgress? = null,
    hapticsEnabled: Boolean = true,
    private val events: MutableList<String> = mutableListOf(),
) : RosaryRepository {
    val stored = MutableStateFlow(initial)
    val prefs = MutableStateFlow(RosaryPreferences(hapticsEnabled))

    /** How long the next writes take, one per write in call order (virtual time); instant once empty. */
    val writeTimes = ArrayDeque<Duration>()

    override val progress: Flow<RosaryProgress?> = stored
    override val preferences: Flow<RosaryPreferences> = prefs

    override suspend fun save(progress: RosaryProgress) {
        delay(writeTimes.removeFirstOrNull() ?: Duration.ZERO)
        events += "save ${progress.mystery.storageId} ${progress.section}:${progress.bead} ${progress.prayerDay}"
        stored.value = progress
    }

    override suspend fun redate(prayerDay: LocalDate) {
        delay(writeTimes.removeFirstOrNull() ?: Duration.ZERO)
        events += "redate $prayerDay"
        stored.update { it?.copy(prayerDay = prayerDay) }
    }

    override suspend fun clear() {
        delay(writeTimes.removeFirstOrNull() ?: Duration.ZERO)
        events += "clear"
        stored.value = null
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        prefs.value = RosaryPreferences(enabled)
    }
}

/** (prayer day, item) rows like the Room table. */
internal class FakeRecords(private val events: MutableList<String> = mutableListOf()) : PrayerRecordRepository {
    val stored = MutableStateFlow<Set<Pair<LocalDate, ChecklistItem>>>(emptySet())

    override fun completedOn(prayerDay: LocalDate): Flow<Set<ChecklistItem>> =
        stored.map { rows -> rows.filter { it.first == prayerDay }.map { it.second }.toSet() }.distinctUntilChanged()

    override suspend fun setCompleted(prayerDay: LocalDate, item: ChecklistItem, done: Boolean) {
        events += "record $prayerDay ${item.storageId} $done"
        stored.update { if (done) it + (prayerDay to item) else it - (prayerDay to item) }
    }
}

internal class FakeHaptics(var available: HapticAvailability = HapticAvailability.AVAILABLE) : Haptics {
    val played = mutableListOf<HapticPattern>()
    var prepared = 0

    override fun play(pattern: HapticPattern) {
        played += pattern
    }

    override fun prepare() {
        prepared++
    }

    override fun availability(): HapticAvailability = available
}
