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

/** The system clock shifted by [offset]. Thread-safe: the offset is a StateFlow. */
internal class OffsetClock(private val base: Clock) : Clock {
    val offset = MutableStateFlow(Duration.ZERO)

    override fun now(): Instant = base.now() + offset.value

    fun baseNow(): Instant = base.now()
}

/**
 * Developer-only controls, present in debug builds only (`AppGraph.debug`). The iOS simulator
 * cannot change its clock, so date transitions are tested by shifting the app's clock instead.
 * The shift lives in memory: restarting the app returns to the real time.
 */
internal class DebugControls(
    private val clock: OffsetClock,
    private val zone: () -> TimeZone,
    private val onTimeChanged: () -> Unit,
) {
    /** How far the app's clock is from the real one; [Duration.ZERO] when not shifted. */
    val clockOffset: StateFlow<Duration> = clock.offset.asStateFlow()

    val clockPresets: List<ClockPreset> = ClockPreset.ALL

    /** The app's current local time (shifted or not). */
    fun now(): LocalDateTime = clock.now().toLocalDateTime(zone())

    /** Makes the app's "now" equal [preset]'s local time in the current zone; the clock keeps running from there. */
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

/** A named moment for [DebugControls.apply]; [target] gets the real local date. */
internal class ClockPreset(val label: String, val target: (realToday: LocalDate) -> LocalDateTime) {
    companion object {
        private val BEFORE_BOUNDARY = LocalTime(2, 59, 30)

        /** 30 s before the default prayer-day boundary, today. */
        val TODAY_BEFORE_BOUNDARY = ClockPreset("오늘 02:59:30") { LocalDateTime(it, BEFORE_BOUNDARY) }

        /** Easter Sunday 2026, 30 s before 03:00: the checklist turns to 부활 삼종기도. */
        val EASTER_2026_BEFORE_BOUNDARY = ClockPreset("2026-04-05 02:59:30") { LocalDateTime(LocalDate(2026, 4, 5), BEFORE_BOUNDARY) }

        /** Pentecost 2026, 30 s before midnight: Easter season ends, Ordinary Time begins. */
        val PENTECOST_2026_BEFORE_MIDNIGHT = ClockPreset("2026-05-24 23:59:30") {
            LocalDateTime(LocalDate(2026, 5, 24), LocalTime(23, 59, 30))
        }

        val ALL: List<ClockPreset> = listOf(TODAY_BEFORE_BOUNDARY, EASTER_2026_BEFORE_BOUNDARY, PENTECOST_2026_BEFORE_MIDNIGHT)
    }
}
