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

// 묵주기도 ViewModel 테스트가 함께 쓰는 가짜 객체. 쓰기는 순서가 있는 하나의 이벤트 기록에 남기므로,
// 테스트가 저장소를 가로질러 무엇을 어떤 순서로 썼는지 확인할 수 있다.

internal val Seoul: TimeZone = TimeZone.of("Asia/Seoul")

/** 벽시계 = 서울 현지 시각 [start] + 스케줄러의 가상 시간. */
@OptIn(ExperimentalCoroutinesApi::class) // TestCoroutineScheduler.currentTime
private class SchedulerClock(private val scheduler: TestCoroutineScheduler, private val start: Instant) : Clock {
    override fun now(): Instant = start + scheduler.currentTime.milliseconds
}

/** 서울 현지 시각 [local]에 앱이 보는 하루. 경계는 03:00이다. */
internal fun snapshotAt(local: String): TodaySnapshot {
    val dateTime = LocalDateTime.parse(local)
    val boundary = LocalTime(3, 0)
    return TodaySnapshot(dateTime.date, PrayerDay.of(dateTime, boundary), Seoul, boundary)
}

/** 서울 현지 시각 [start]에서 시작하는 가상 시간 기반 TodayProvider. 경계는 03:00이다. */
internal fun TestScope.todayProviderAt(start: String): TodayProvider =
    TodayProvider(SchedulerClock(testScheduler, LocalDateTime.parse(start).toInstant(Seoul)), { Seoul }, flowOf(LocalTime(3, 0)))

/**
 * 테스트가 직접 취소할 수 있는 ViewModel 스코프(화면이 닫히는 경우). 테스트가 끝나면 함께 끝난다.
 * 앱의 `Dispatchers.Main.immediate`처럼 Unconfined라서 동작 직후 state가 바로 따라온다. 이 스코프의 작업은
 * 백그라운드로 취급되므로, 가상 시간은 `advanceUntilIdle`이 아니라 `advanceTimeBy`로 흘려보낸다.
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

    /** 다음 쓰기들이 걸리는 시간. 호출 순서대로 쓰기 하나에 하나씩 쓰며(가상 시간), 비면 즉시 끝난다. */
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

/** Room 테이블처럼 (기도일, 항목) 행을 보관한다. */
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
