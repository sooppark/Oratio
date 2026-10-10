package io.github.sooppark.oratio.app

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** [offset]만큼 옮긴 시스템 시계. 스레드 안전하다. offset이 StateFlow이기 때문이다. */
internal class OffsetClock(private val base: Clock) : Clock {
    val offset = MutableStateFlow(Duration.ZERO)

    override fun now(): Instant = base.now() + offset.value

    fun baseNow(): Instant = base.now()
}

/**
 * 개발자 전용 컨트롤. 디버그 빌드에만 있다(`AppGraph.debug`). iOS 시뮬레이터는 시계를 바꿀 수 없으므로
 * 날짜 전환은 앱의 시계를 옮겨 시험한다. 옮긴 값은 메모리에만 있어서 앱을 다시 시작하면 실제 시각으로 돌아간다.
 */
internal class DebugControls(
    private val clock: OffsetClock,
    private val zone: () -> TimeZone,
    private val onTimeChanged: () -> Unit,
) {
    /** 앱의 시계가 실제 시계에서 얼마나 떨어져 있는가. 옮기지 않았으면 [Duration.ZERO]이다. */
    val clockOffset: StateFlow<Duration> = clock.offset.asStateFlow()

    val clockPresets: List<ClockPreset> = ClockPreset.ALL

    /** 앱의 현재 현지 시각(옮겼든 아니든). */
    fun now(): LocalDateTime = clock.now().toLocalDateTime(zone())

    /** 앱의 "지금"을 현재 시간대에서 [preset]의 현지 시각과 같게 만든다. 시계는 거기서부터 계속 간다. */
    fun apply(preset: ClockPreset) {
        val realToday = clock.baseNow().toLocalDateTime(zone()).date
        setLocalNow(preset.target(realToday))
    }

    fun setLocalNow(target: LocalDateTime) {
        clock.offset.value = target.toInstant(zone()) - clock.baseNow()
        onTimeChanged()
    }

    fun resetClock() {
        clock.offset.value = Duration.ZERO
        onTimeChanged()
    }
}

/** [DebugControls.apply]용 이름 붙은 시점. [target]은 실제 현지 날짜를 받는다. */
internal class ClockPreset(val label: String, val target: (realToday: LocalDate) -> LocalDateTime) {
    companion object {
        private val BEFORE_BOUNDARY = LocalTime(2, 59, 30)

        /** 오늘, 기본 기도일 경계 30초 전. */
        val TODAY_BEFORE_BOUNDARY = ClockPreset("오늘 02:59:30") { LocalDateTime(it, BEFORE_BOUNDARY) }

        /** 2026년 부활 대축일, 03:00 30초 전: 체크리스트가 부활 삼종기도로 바뀐다. */
        val EASTER_2026_BEFORE_BOUNDARY = ClockPreset("2026-04-05 02:59:30") { LocalDateTime(LocalDate(2026, 4, 5), BEFORE_BOUNDARY) }

        /** 2026년 성령 강림 대축일, 자정 30초 전: 부활 시기가 끝나고 연중 시기가 시작된다. */
        val PENTECOST_2026_BEFORE_MIDNIGHT = ClockPreset("2026-05-24 23:59:30") {
            LocalDateTime(LocalDate(2026, 5, 24), LocalTime(23, 59, 30))
        }

        val ALL: List<ClockPreset> = listOf(TODAY_BEFORE_BOUNDARY, EASTER_2026_BEFORE_BOUNDARY, PENTECOST_2026_BEFORE_MIDNIGHT)
    }
}
