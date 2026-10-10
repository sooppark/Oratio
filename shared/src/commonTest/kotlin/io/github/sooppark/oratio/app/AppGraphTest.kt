package io.github.sooppark.oratio.app

import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.rosary.RosaryPreferences
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.rosary.RosaryRepository
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
import io.github.sooppark.oratio.feature.novena.FakeNovenaRepository
import io.github.sooppark.oratio.platform.HapticAvailability
import io.github.sooppark.oratio.platform.HapticPattern
import io.github.sooppark.oratio.platform.Haptics
import io.github.sooppark.oratio.platform.LinkTarget
import io.github.sooppark.oratio.platform.OfficialLink
import io.github.sooppark.oratio.platform.OfficialLinkLauncher
import io.github.sooppark.oratio.platform.OpenResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class AppGraphTest {
    private val seoul = TimeZone.of("Asia/Seoul")
    private val realNow = LocalDateTime.parse("2026-10-03T14:20:00").toInstant(seoul)
    private val fixedClock = object : Clock {
        override fun now(): Instant = realNow
    }

    private val settings = object : SettingsRepository {
        val state = MutableStateFlow(AppSettings())
        override val settings: Flow<AppSettings> = state
        override suspend fun update(transform: (AppSettings) -> AppSettings) = state.update(transform)
    }
    private val records = object : PrayerRecordRepository {
        override fun completedOn(prayerDay: LocalDate): Flow<Set<ChecklistItem>> = emptyFlow()
        override suspend fun setCompleted(prayerDay: LocalDate, item: ChecklistItem, done: Boolean) = Unit
    }
    private val rosary = object : RosaryRepository {
        override val progress: Flow<RosaryProgress?> = MutableStateFlow(null)
        override val preferences: Flow<RosaryPreferences> = MutableStateFlow(RosaryPreferences())
        override suspend fun save(progress: RosaryProgress) = Unit
        override suspend fun redate(prayerDay: LocalDate) = Unit
        override suspend fun clear() = Unit
        override suspend fun setHapticsEnabled(enabled: Boolean) = Unit
    }
    private val haptics = object : Haptics {
        override fun play(pattern: HapticPattern) = Unit
        override fun prepare() = Unit
        override fun availability() = HapticAvailability.AVAILABLE
    }
    private val links = object : OfficialLinkLauncher {
        override suspend fun open(link: OfficialLink, date: LocalDate, target: LinkTarget): OpenResult = OpenResult.Failed
    }
    private val novenas = FakeNovenaRepository()

    private fun graph(debug: Boolean) =
        assembleAppGraph(settings, records, rosary, haptics, links, novenas, AppConfig(isDebugBuild = debug), fixedClock) { seoul }

    @Test
    fun releaseBuildHasNoDebugControls() {
        // when
        val graph = graph(debug = false)

        // then
        assertNull(graph.debug)
        assertEquals(LocalDate(2026, 10, 3), graph.today.snapshotNow(LocalTime(3, 0)).calendarDate)
    }

    @Test
    fun debugClockPresetsMoveTheWholeApp() {
        // given
        val graph = graph(debug = true)
        val debug = assertNotNull(graph.debug)

        // when
        debug.apply(ClockPreset.EASTER_2026_BEFORE_BOUNDARY)
        val easter = graph.today.snapshotNow(LocalTime(3, 0))

        // then
        assertEquals(LocalDate(2026, 4, 5), easter.calendarDate)
        assertEquals(LocalDate(2026, 4, 4), easter.prayerDay)

        // when
        debug.resetClock()

        // then
        assertEquals(LocalDate(2026, 10, 3), graph.today.snapshotNow(LocalTime(3, 0)).prayerDay)
    }

    @Test
    fun presetsSetTheirLocalTimeAndNotifyTheProvider() {
        // given
        var notified = 0
        val debug = DebugControls(OffsetClock(fixedClock), { seoul }) { notified++ }

        // then
        assertEquals(listOf("오늘 02:59:30", "2026-04-05 02:59:30", "2026-05-24 23:59:30"), debug.clockPresets.map { it.label })

        // when
        debug.apply(ClockPreset.TODAY_BEFORE_BOUNDARY)

        // then
        assertEquals(LocalDateTime.parse("2026-10-03T02:59:30"), debug.now())

        // when
        debug.apply(ClockPreset.PENTECOST_2026_BEFORE_MIDNIGHT)

        // then
        assertEquals(LocalDateTime.parse("2026-05-24T23:59:30"), debug.now())

        // when: "오늘"은 시계를 옮긴 상태에서도 실제 날짜를 뜻한다.
        debug.apply(ClockPreset.TODAY_BEFORE_BOUNDARY)

        // then
        assertEquals(LocalDateTime.parse("2026-10-03T02:59:30"), debug.now())
        assertEquals(3, notified)

        // when
        debug.resetClock()

        // then
        assertEquals(Duration.ZERO, debug.clockOffset.value)
        assertEquals(LocalDateTime.parse("2026-10-03T14:20:00"), debug.now())
        assertEquals(4, notified)
    }
}
