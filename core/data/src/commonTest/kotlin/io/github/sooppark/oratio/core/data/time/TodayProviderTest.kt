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

@OptIn(ExperimentalCoroutinesApi::class) // test dispatchers, advanceTimeBy, runCurrent
class TodayProviderTest {
    private val seoul = TimeZone.of("Asia/Seoul")
    private val newYork = TimeZone.of("America/New_York")
    private val losAngeles = TimeZone.of("America/Los_Angeles")
    private val three = LocalTime(3, 0)

    /** Wall clock = [start] + the scheduler's virtual time (+ [jump], a manual clock change). Fails on a busy loop. */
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

    @Test
    fun boundaryTurnsOnlyThePrayerDayExactlyOnTime() = runTest {
        val clock = SchedulerClock(testScheduler, local("2026-10-03T02:59:59", seoul))
        // A long recheck proves the turn comes from the computed transition, not from polling.
        val provider = TodayProvider(clock, { seoul }, flowOf(three), recheck = 6.hours)
        val emitted = collect(provider.today)

        assertEquals(listOf(snapshot("2026-10-03", "2026-10-02", seoul)), emitted)
        advance(999.milliseconds)
        assertEquals(1, emitted.size)
        advance(1.milliseconds)
        assertEquals(snapshot("2026-10-03", "2026-10-03", seoul), emitted.last())
        assertEquals(2, emitted.size)
    }

    @Test
    fun midnightTurnsOnlyTheCalendarDate() = runTest {
        val clock = SchedulerClock(testScheduler, local("2026-10-03T23:59:59", seoul))
        val provider = TodayProvider(clock, { seoul }, flowOf(three), recheck = 6.hours)
        val emitted = collect(provider.today)

        advance(999.milliseconds)
        assertEquals(listOf(snapshot("2026-10-03", "2026-10-03", seoul)), emitted)
        advance(1.milliseconds)
        assertEquals(snapshot("2026-10-04", "2026-10-03", seoul), emitted.last())
        advance(3.hours)
        assertEquals(snapshot("2026-10-04", "2026-10-04", seoul), emitted.last())
        assertEquals(3, emitted.size)
    }

    @Test
    fun nothingIsEmittedBetweenTransitions() = runTest {
        val clock = SchedulerClock(testScheduler, local("2026-10-03T03:00", seoul))
        val provider = TodayProvider(clock, { seoul }, flowOf(three))
        val emitted = collect(provider.today)

        advance(20.hours + 59.minutes + 59.seconds)
        assertEquals(1, emitted.size, "rechecks every minute must not repeat an equal snapshot")
        advance(1.seconds)
        assertEquals(listOf(snapshot("2026-10-03", "2026-10-03", seoul), snapshot("2026-10-04", "2026-10-03", seoul)), emitted)
    }

    @Test
    fun zoneChangeShowsWithinTheRecheckInterval() = runTest {
        var zone = seoul
        val clock = SchedulerClock(testScheduler, local("2026-10-03T10:00", seoul))
        val provider = TodayProvider(clock, { zone }, flowOf(three))
        val emitted = collect(provider.today)

        zone = losAngeles // 2026-10-02 18:00 there
        advance(59.seconds + 999.milliseconds)
        assertEquals(1, emitted.size)
        advance(1.milliseconds)
        assertEquals(snapshot("2026-10-02", "2026-10-02", losAngeles), emitted.last())
    }

    @Test
    fun manualClockChangeShowsWithinTheRecheckInterval() = runTest {
        val clock = SchedulerClock(testScheduler, local("2026-10-03T10:00", seoul))
        val provider = TodayProvider(clock, { seoul }, flowOf(three))
        val emitted = collect(provider.today)

        clock.jump = 2.days
        advance(1.minutes)
        assertEquals(snapshot("2026-10-05", "2026-10-05", seoul), emitted.last())
    }

    @Test
    fun refreshRereadsImmediately() = runTest {
        var zone = seoul
        val clock = SchedulerClock(testScheduler, local("2026-10-03T10:00", seoul))
        val provider = TodayProvider(clock, { zone }, flowOf(three))
        val emitted = collect(provider.today)

        provider.refresh()
        runCurrent()
        assertEquals(1, emitted.size, "a refresh without a change repeats nothing")

        zone = losAngeles
        provider.refresh()
        runCurrent()
        assertEquals(snapshot("2026-10-02", "2026-10-02", losAngeles), emitted.last())
        assertEquals(0L, testScheduler.currentTime)
    }

    @Test
    fun boundarySettingChangeEmitsAtOnce() = runTest {
        val boundary = MutableStateFlow(three)
        val clock = SchedulerClock(testScheduler, local("2026-10-03T04:00", seoul))
        val provider = TodayProvider(clock, { seoul }, boundary, recheck = 6.hours)
        val emitted = collect(provider.today)

        val five = LocalTime(5, 0)
        boundary.value = five
        runCurrent()
        assertEquals(snapshot("2026-10-03", "2026-10-02", seoul, five), emitted.last())
        advance(1.hours)
        assertEquals(snapshot("2026-10-03", "2026-10-03", seoul, five), emitted.last())
        assertEquals(3, emitted.size)
    }

    @Test
    fun springForwardGapAtTheBoundaryTurnsWhenTheClockJumps() = runTest {
        // New York 2026-03-08: 02:00 EST → 03:00 EDT (07:00Z). A 02:30 boundary never occurs that day.
        val boundary = LocalTime(2, 30)
        val start = local("2026-03-08T01:59", newYork)
        val clock = SchedulerClock(testScheduler, start)
        val provider = TodayProvider(clock, { newYork }, flowOf(boundary), recheck = 6.hours)

        assertEquals(Instant.parse("2026-03-08T07:00:00Z"), provider.nextTransition(start, newYork, boundary))

        val emitted = collect(provider.today)
        assertEquals(snapshot("2026-03-08", "2026-03-07", newYork, boundary), emitted.single())
        advance(59.seconds + 999.milliseconds)
        assertEquals(1, emitted.size)
        advance(1.milliseconds)
        assertEquals(snapshot("2026-03-08", "2026-03-08", newYork, boundary), emitted.last())

        advance(1.days)
        assertEquals(
            listOf(
                snapshot("2026-03-09", "2026-03-08", newYork, boundary), // midnight EDT
                snapshot("2026-03-09", "2026-03-09", newYork, boundary), // 02:30 EDT
            ),
            emitted.drop(2),
        )
        assertTrue(clock.reads < 40, "no busy loop around the gap: ${clock.reads} clock reads")
    }

    @Test
    fun repeatedHourAtFallBackRepeatsNothing() = runTest {
        // New York 2026-11-01: 02:00 EDT → 01:00 EST (06:00Z); 01:00–01:59 happens twice.
        val start = local("2026-11-01T00:30", newYork)
        val clock = SchedulerClock(testScheduler, start)
        val provider = TodayProvider(clock, { newYork }, flowOf(three), recheck = 6.hours)

        assertEquals(Instant.parse("2026-11-01T06:00:00Z"), provider.nextTransition(start, newYork, three))
        assertEquals(
            Instant.parse("2026-11-01T08:00:00Z"), // 03:00 EST
            provider.nextTransition(Instant.parse("2026-11-01T06:00:00Z"), newYork, three),
        )

        val emitted = collect(provider.today)
        advance(3.hours + 29.minutes + 59.seconds) // to 07:59:59Z = 02:59:59 EST
        assertEquals(listOf(snapshot("2026-11-01", "2026-10-31", newYork)), emitted)
        advance(1.seconds)
        assertEquals(snapshot("2026-11-01", "2026-11-01", newYork), emitted.last())
        assertEquals(2, emitted.size)
    }

    @Test
    fun nextTransitionIsTheEarlierOfMidnightAndBoundary() {
        val provider = TodayProvider(Clock.System, { seoul }, flowOf(three))
        fun next(iso: String, boundary: LocalTime = three) = provider.nextTransition(local(iso, seoul), seoul, boundary)

        assertEquals(local("2026-10-03T03:00", seoul), next("2026-10-03T02:59:59"))
        assertEquals(local("2026-10-04T00:00", seoul), next("2026-10-03T03:00"))
        assertEquals(local("2026-10-04T00:00", seoul), next("2026-10-03T23:59:59.999"))
        assertEquals(local("2026-10-04T03:00", seoul), next("2026-10-04T00:00"))
        assertEquals(local("2026-10-04T00:00", seoul), next("2026-10-03T12:00", LocalTime(0, 0)))
        assertEquals(local("2027-01-01T00:00", seoul), next("2026-12-31T05:00"))
    }

    @Test
    fun cancellingTheCollectorStopsTheTimer() = runTest {
        val clock = SchedulerClock(testScheduler, local("2026-10-03T10:00", seoul))
        val provider = TodayProvider(clock, { seoul }, flowOf(three))
        val emitted = mutableListOf<TodaySnapshot>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { provider.today.collect { emitted += it } }

        advance(5.minutes)
        job.cancel()
        val readsAtCancel = clock.reads
        advance(2.days)

        assertEquals(readsAtCancel, clock.reads)
        assertEquals(1, emitted.size)
    }

    @Test
    fun snapshotNowReadsTheClockOnce() = runTest {
        val clock = SchedulerClock(testScheduler, local("2026-10-03T01:00", seoul))
        val provider = TodayProvider(clock, { seoul }, flowOf(three))

        assertEquals(snapshot("2026-10-03", "2026-10-02", seoul), provider.snapshotNow(three))
        assertEquals(1, clock.reads)
    }
}
