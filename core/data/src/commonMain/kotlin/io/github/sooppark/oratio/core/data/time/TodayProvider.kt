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
 * 앱이 보여 주는 "오늘".
 *
 * @property calendarDate 현지 날짜: 전례 헤더, 테마, 매일미사 링크를 움직인다.
 * @property prayerDay 기도를 기록하는 날([PrayerDay]). 자정부터 [boundary]까지는 [calendarDate]의 전날이다.
 */
data class TodaySnapshot(
    val calendarDate: LocalDate,
    val prayerDay: LocalDate,
    val zone: TimeZone,
    val boundary: LocalTime,
)

/**
 * [TodaySnapshot]을 내보내고, 수집되는 동안 앱을 다시 시작하지 않고도 최신으로 유지한다.
 *
 * - 현지 날짜나 기도일이 바뀌는 정확한 순간(자정, 경계, 또는 그 둘을 가로지르는 서머타임 점프)에 깨어나며,
 *   수동 시계·시간대 변경이 그 시간 안에 반영되도록 최소 [recheck]마다 깨어난다. [zone]은 깰 때마다 다시 읽는다.
 * - [refresh]는 즉시 다시 읽는다(앱이 포그라운드로 돌아올 때 부른다. Android 기기가 잠든 동안에는 타이머가
 *   돌지 않는다).
 * - 새 [boundary] 값은 일정을 다시 시작한다. 같은 스냅샷은 반복하지 않는다.
 * - 콜드: 수집자마다 자기 타이머를 돌리며, 수집하는 동안에만 돈다.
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

    /** 이 순간의 스냅샷. 예: [today]가 값을 내기 전의 초기값. */
    fun snapshotNow(boundary: LocalTime): TodaySnapshot = snapshot(clock.now(), zone(), boundary)

    /** 활성인 모든 수집자에서 지금 시계와 시간대를 다시 읽는다. */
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
     * [now] 뒤에 스냅샷이 바뀔 수 있는 첫 순간: 다음 현지 자정이나 [boundary], 또는 그 전에 이 시간대의 UTC
     * 오프셋이 바뀌면 그 오프셋 변경 시점(그 뒤에 일정을 다시 계산한다). 항상 [now]보다 늦다.
     *
     * 한 오프셋 안에서 현지 시각은 순간에 따라 선형으로 움직이므로 두 후보 모두 정확하다. 서머타임 공백
     * 안의 경계(예: 뉴욕의 봄 앞당김 날 02:30)도 처리한다: 기도일은 시계가 03:00으로 건너뛰는
     * 오프셋 변경 시점에 바뀐다.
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

    /** [from] 뒤에 오프셋이 [offset]이 아닌 첫 순간을 초 단위로 이분 탐색한다(오프셋은 정수 초 단위로 바뀐다). */
    private fun firstOffsetChange(from: Instant, to: Instant, zone: TimeZone, offset: UtcOffset): Instant {
        var same = from.epochSeconds // 여기의 오프셋은 [offset]이다
        var changed = to.epochSeconds + 1 // 여기의 오프셋은 다르다([to]의 초 미만 부분은 올림)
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
