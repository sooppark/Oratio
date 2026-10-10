package io.github.sooppark.oratio.core.data.time

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class) // 테스트 디스패처, advanceTimeBy, runCurrent
class TodayProviderTest {
    private val seoul = TimeZone.of("Asia/Seoul")
    private val newYork = TimeZone.of("America/New_York")
    private val losAngeles = TimeZone.of("America/Los_Angeles")
    private val three = LocalTime(3, 0)

    /** 벽시계는 [start] + 스케줄러의 가상 시간(+ 시계를 직접 바꾼 [jump])이다. 바쁜 반복이 생기면 실패한다. */
    private class SchedulerClock(private val scheduler: TestCoroutineScheduler, private val start: Instant) : Clock {
        var jump: Duration = Duration.ZERO
        var reads = 0
            private set

        override fun now(): Instant {
            reads++
            check(reads <= MAX_READS) { "clock read $reads times: the provider is spinning" }
            return start + scheduler.currentTime.milliseconds + jump
        }

        companion object {
            const val MAX_READS = 10_000
        }
    }

    private fun local(iso: String, zone: TimeZone): Instant = LocalDateTime.parse(iso).toInstant(zone)

    private fun snapshot(calendar: String, prayer: String, zone: TimeZone, boundary: LocalTime = three) =
        TodaySnapshot(LocalDate.parse(calendar), LocalDate.parse(prayer), zone, boundary)

    private fun TestScope.collect(flow: Flow<TodaySnapshot>): MutableList<TodaySnapshot> {
        val emitted = mutableListOf<TodaySnapshot>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect { emitted += it } }
        return emitted
    }

    private fun TestScope.advance(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    /** 경계 시각에는 기도일만 정확히 그 시각에 바뀐다. */
    @Test
    fun boundaryTurnsOnlyThePrayerDayExactlyOnTime() = runTest {
        // given: 재확인 간격을 길게 해서, 바뀜이 폴링이 아니라 계산한 전환 시각에서 나옴을 보인다.
        val clock = SchedulerClock(testScheduler, local("2026-10-03T02:59:59", seoul))
        val provider = TodayProvider(clock, { seoul }, flowOf(three), recheck = 6.hours)
        val emitted = collect(provider.today)

        // then
        assertEquals(listOf(snapshot("2026-10-03", "2026-10-02", seoul)), emitted)

        // when
        advance(999.milliseconds)

        // then
        assertEquals(1, emitted.size)

        // when
        advance(1.milliseconds)

        // then
        assertEquals(snapshot("2026-10-03", "2026-10-03", seoul), emitted.last())
        assertEquals(2, emitted.size)
    }

    /** 자정에는 달력 날짜만 바뀐다. */
    @Test
    fun midnightTurnsOnlyTheCalendarDate() = runTest {
        // given
        val clock = SchedulerClock(testScheduler, local("2026-10-03T23:59:59", seoul))
        val provider = TodayProvider(clock, { seoul }, flowOf(three), recheck = 6.hours)
        val emitted = collect(provider.today)

        // when
        advance(999.milliseconds)

        // then
        assertEquals(listOf(snapshot("2026-10-03", "2026-10-03", seoul)), emitted)

        // when
        advance(1.milliseconds)

        // then
        assertEquals(snapshot("2026-10-04", "2026-10-03", seoul), emitted.last())

        // when
        advance(3.hours)

        // then
        assertEquals(snapshot("2026-10-04", "2026-10-04", seoul), emitted.last())
        assertEquals(3, emitted.size)
    }

    /** 전환 사이에는 같은 값을 다시 내보내지 않는다. */
    @Test
    fun nothingIsEmittedBetweenTransitions() = runTest {
        // given
        val clock = SchedulerClock(testScheduler, local("2026-10-03T03:00", seoul))
        val provider = TodayProvider(clock, { seoul }, flowOf(three))
        val emitted = collect(provider.today)

        // when
        advance(20.hours + 59.minutes + 59.seconds)

        // then
        assertEquals(1, emitted.size, "rechecks every minute must not repeat an equal snapshot")

        // when
        advance(1.seconds)

        // then
        assertEquals(listOf(snapshot("2026-10-03", "2026-10-03", seoul), snapshot("2026-10-04", "2026-10-03", seoul)), emitted)
    }

    /** 시간대가 바뀌면 재확인 간격 안에 반영된다. */
    @Test
    fun zoneChangeShowsWithinTheRecheckInterval() = runTest {
        // given
        var zone = seoul
        val clock = SchedulerClock(testScheduler, local("2026-10-03T10:00", seoul))
        val provider = TodayProvider(clock, { zone }, flowOf(three))
        val emitted = collect(provider.today)

        // when
        zone = losAngeles // 그곳은 2026-10-02 18:00이다
        advance(59.seconds + 999.milliseconds)

        // then
        assertEquals(1, emitted.size)

        // when
        advance(1.milliseconds)

        // then
        assertEquals(snapshot("2026-10-02", "2026-10-02", losAngeles), emitted.last())
    }

    /** 시계를 직접 바꾸면 재확인 간격 안에 반영된다. */
    @Test
    fun manualClockChangeShowsWithinTheRecheckInterval() = runTest {
        // given
        val clock = SchedulerClock(testScheduler, local("2026-10-03T10:00", seoul))
        val provider = TodayProvider(clock, { seoul }, flowOf(three))
        val emitted = collect(provider.today)

        // when
        clock.jump = 2.days
        advance(1.minutes)

        // then
        assertEquals(snapshot("2026-10-05", "2026-10-05", seoul), emitted.last())
    }

    /** refresh는 즉시 다시 읽고, 바뀐 것이 없으면 아무것도 내보내지 않는다. */
    @Test
    fun refreshRereadsImmediately() = runTest {
        // given
        var zone = seoul
        val clock = SchedulerClock(testScheduler, local("2026-10-03T10:00", seoul))
        val provider = TodayProvider(clock, { zone }, flowOf(three))
        val emitted = collect(provider.today)

        // when
        provider.refresh()
        runCurrent()

        // then
        assertEquals(1, emitted.size, "a refresh without a change repeats nothing")

        // when
        zone = losAngeles
        provider.refresh()
        runCurrent()

        // then
        assertEquals(snapshot("2026-10-02", "2026-10-02", losAngeles), emitted.last())
        assertEquals(0L, testScheduler.currentTime)
    }

    /** 경계 설정을 바꾸면 곧바로 반영된다. */
    @Test
    fun boundarySettingChangeEmitsAtOnce() = runTest {
        // given
        val boundary = MutableStateFlow(three)
        val clock = SchedulerClock(testScheduler, local("2026-10-03T04:00", seoul))
        val provider = TodayProvider(clock, { seoul }, boundary, recheck = 6.hours)
        val emitted = collect(provider.today)
        val five = LocalTime(5, 0)

        // when
        boundary.value = five
        runCurrent()

        // then
        assertEquals(snapshot("2026-10-03", "2026-10-02", seoul, five), emitted.last())

        // when
        advance(1.hours)

        // then
        assertEquals(snapshot("2026-10-03", "2026-10-03", seoul, five), emitted.last())
        assertEquals(3, emitted.size)
    }

    /** 봄에 시계를 앞당길 때 경계가 건너뛰는 시각이면, 시계가 점프하는 때에 바뀐다. */
    @Test
    fun springForwardGapAtTheBoundaryTurnsWhenTheClockJumps() = runTest {
        // given: 뉴욕 2026-03-08은 02:00 EST에서 03:00 EDT(07:00Z)로 건너뛴다. 02:30 경계는 그날 생기지 않는다.
        val boundary = LocalTime(2, 30)
        val start = local("2026-03-08T01:59", newYork)
        val clock = SchedulerClock(testScheduler, start)
        val provider = TodayProvider(clock, { newYork }, flowOf(boundary), recheck = 6.hours)

        // when & then
        assertEquals(Instant.parse("2026-03-08T07:00:00Z"), provider.nextTransition(start, newYork, boundary))

        // when
        val emitted = collect(provider.today)

        // then
        assertEquals(snapshot("2026-03-08", "2026-03-07", newYork, boundary), emitted.single())

        // when
        advance(59.seconds + 999.milliseconds)

        // then
        assertEquals(1, emitted.size)

        // when
        advance(1.milliseconds)

        // then
        assertEquals(snapshot("2026-03-08", "2026-03-08", newYork, boundary), emitted.last())

        // when
        advance(1.days)

        // then
        assertEquals(
            listOf(
                snapshot("2026-03-09", "2026-03-08", newYork, boundary), // EDT 자정
                snapshot("2026-03-09", "2026-03-09", newYork, boundary), // EDT 02:30
            ),
            emitted.drop(2),
        )
        assertTrue(clock.reads < 40, "no busy loop around the gap: ${clock.reads} clock reads")
    }

    /** 가을에 시계를 되돌려 같은 시각이 반복되어도 같은 값을 다시 내보내지 않는다. */
    @Test
    fun repeatedHourAtFallBackRepeatsNothing() = runTest {
        // given: 뉴욕 2026-11-01은 02:00 EDT에서 01:00 EST(06:00Z)로 돌아가며, 01:00–01:59가 두 번 있다.
        val start = local("2026-11-01T00:30", newYork)
        val clock = SchedulerClock(testScheduler, start)
        val provider = TodayProvider(clock, { newYork }, flowOf(three), recheck = 6.hours)

        // when & then
        assertEquals(Instant.parse("2026-11-01T06:00:00Z"), provider.nextTransition(start, newYork, three))
        assertEquals(
            Instant.parse("2026-11-01T08:00:00Z"), // EST 03:00
            provider.nextTransition(Instant.parse("2026-11-01T06:00:00Z"), newYork, three),
        )

        // when
        val emitted = collect(provider.today)
        advance(3.hours + 29.minutes + 59.seconds) // 07:59:59Z, 곧 EST 02:59:59까지

        // then
        assertEquals(listOf(snapshot("2026-11-01", "2026-10-31", newYork)), emitted)

        // when
        advance(1.seconds)

        // then
        assertEquals(snapshot("2026-11-01", "2026-11-01", newYork), emitted.last())
        assertEquals(2, emitted.size)
    }

    /** 다음 전환은 자정과 경계 중 이른 쪽이다. */
    @Test
    fun nextTransitionIsTheEarlierOfMidnightAndBoundary() {
        // given
        val provider = TodayProvider(Clock.System, { seoul }, flowOf(three))
        fun next(iso: String, boundary: LocalTime = three) = provider.nextTransition(local(iso, seoul), seoul, boundary)

        // when & then
        assertEquals(local("2026-10-03T03:00", seoul), next("2026-10-03T02:59:59"))
        assertEquals(local("2026-10-04T00:00", seoul), next("2026-10-03T03:00"))
        assertEquals(local("2026-10-04T00:00", seoul), next("2026-10-03T23:59:59.999"))
        assertEquals(local("2026-10-04T03:00", seoul), next("2026-10-04T00:00"))
        assertEquals(local("2026-10-04T00:00", seoul), next("2026-10-03T12:00", LocalTime(0, 0)))
        assertEquals(local("2027-01-01T00:00", seoul), next("2026-12-31T05:00"))
    }

    /** 수집을 취소하면 타이머가 멈춘다. */
    @Test
    fun cancellingTheCollectorStopsTheTimer() = runTest {
        // given
        val clock = SchedulerClock(testScheduler, local("2026-10-03T10:00", seoul))
        val provider = TodayProvider(clock, { seoul }, flowOf(three))
        val emitted = mutableListOf<TodaySnapshot>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { provider.today.collect { emitted += it } }

        // when
        advance(5.minutes)
        job.cancel()
        val readsAtCancel = clock.reads
        advance(2.days)

        // then
        assertEquals(readsAtCancel, clock.reads)
        assertEquals(1, emitted.size)
    }

    /** snapshotNow는 시계를 한 번만 읽는다. */
    @Test
    fun snapshotNowReadsTheClockOnce() = runTest {
        // given
        val clock = SchedulerClock(testScheduler, local("2026-10-03T01:00", seoul))
        val provider = TodayProvider(clock, { seoul }, flowOf(three))

        // when & then
        assertEquals(snapshot("2026-10-03", "2026-10-02", seoul), provider.snapshotNow(three))
        assertEquals(1, clock.reads)
    }
}
