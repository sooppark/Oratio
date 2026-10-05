package io.github.sooppark.oratio.core.data.time

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.offsetAt
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * "Today" as the app shows it.
 *
 * @property calendarDate local date: drives the liturgical header, the theme and the 매일미사 link.
 * @property prayerDay the day prayers are recorded to ([PrayerDay]); the day before [calendarDate]
 *   between midnight and [boundary].
 */
data class TodaySnapshot(
    val calendarDate: LocalDate,
    val prayerDay: LocalDate,
    val zone: TimeZone,
    val boundary: LocalTime,
)

/**
 * Publishes [TodaySnapshot] and keeps it current while collected, without an app restart.
 *
 * - Wakes exactly when the local date or the prayer day changes (midnight, the boundary, or a
 *   daylight-saving jump across either), and at least every [recheck] so a manual clock or time
 *   zone change shows within that time. [zone] is read again on every wake.
 * - [refresh] re-reads at once (call it when the app returns to the foreground: timers do not run
 *   while an Android device sleeps).
 * - A new [boundary] value restarts the schedule. Equal snapshots are not repeated.
 * - Cold: each collector runs its own timer, only while it collects.
 */
class TodayProvider(
    private val clock: Clock,
    private val zone: () -> TimeZone = { TimeZone.currentSystemDefault() },
    boundary: Flow<LocalTime>,
    private val recheck: Duration = 1.minutes,
) {
    init {
        require(recheck.isPositive()) { "recheck must be positive: $recheck" }
    }

    private val refreshRequests = MutableStateFlow(0L)

    @OptIn(ExperimentalCoroutinesApi::class)
    val today: Flow<TodaySnapshot> = boundary
        .distinctUntilChanged()
        .flatMapLatest { ticks(it) }
        .distinctUntilChanged()

    /** The snapshot for this instant, e.g. as the initial value before [today] emits. */
    fun snapshotNow(boundary: LocalTime): TodaySnapshot = snapshot(clock.now(), zone(), boundary)

    /** Re-reads the clock and time zone now in every active collector. */
    fun refresh() {
        refreshRequests.update { it + 1 }
    }

    private fun ticks(boundary: LocalTime): Flow<TodaySnapshot> = flow {
        while (true) {
            val seenRequests = refreshRequests.value
            val now = clock.now()
            val zone = zone()
            emit(snapshot(now, zone, boundary))
            val wait = (nextTransition(now, zone, boundary) - clock.now()).coerceAtMost(recheck)
            if (wait.isPositive()) {
                withTimeoutOrNull(wait) { refreshRequests.first { it != seenRequests } }
            }
        }
    }

    private fun snapshot(now: Instant, zone: TimeZone, boundary: LocalTime): TodaySnapshot {
        val local = now.toLocalDateTime(zone)
        return TodaySnapshot(local.date, PrayerDay.of(local, boundary), zone, boundary)
    }

    /**
     * The first instant after [now] at which the snapshot may change: the next local midnight or
     * [boundary], or — if the zone's UTC offset changes before either — that offset change, after
     * which the schedule is computed again. Always later than [now].
     *
     * Within one offset, local time moves linearly with the instant, so both candidates are exact.
     * This also handles a boundary inside a daylight-saving gap (e.g. 02:30 in New York on the
     * spring-forward day): the prayer day turns when the clock jumps to 03:00, at the offset change.
     */
    internal fun nextTransition(now: Instant, zone: TimeZone, boundary: LocalTime): Instant {
        val offset = zone.offsetAt(now)
        val local = now.toLocalDateTime(zone)
        val tomorrow = local.date.plus(1, DateTimeUnit.DAY)
        val nextMidnight = LocalDateTime(tomorrow, MIDNIGHT)
        val nextBoundary = LocalDateTime(if (local.time < boundary) local.date else tomorrow, boundary)
        val candidate = minOf(nextMidnight, nextBoundary).toInstant(offset)
        return if (zone.offsetAt(candidate) == offset) candidate else firstOffsetChange(now, candidate, zone, offset)
    }

    /** Bisects (to the second; offsets change on whole seconds) for the first instant after [from] whose offset is not [offset]. */
    private fun firstOffsetChange(from: Instant, to: Instant, zone: TimeZone, offset: UtcOffset): Instant {
        var same = from.epochSeconds // offset here is [offset]
        var changed = to.epochSeconds + 1 // offset here differs (sub-second part of [to] rounded up)
        while (changed - same > 1) {
            val mid = same + (changed - same) / 2
            if (zone.offsetAt(Instant.fromEpochSeconds(mid)) == offset) same = mid else changed = mid
        }
        return Instant.fromEpochSeconds(changed)
    }

    private companion object {
        val MIDNIGHT = LocalTime(0, 0)
    }
}
