package com.soo.oratio.app

import com.soo.oratio.core.data.records.PrayerRecordRepository
import com.soo.oratio.core.data.rosary.RosaryPreferences
import com.soo.oratio.core.data.rosary.RosaryProgress
import com.soo.oratio.core.data.rosary.RosaryRepository
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.data.settings.ChecklistItem
import com.soo.oratio.core.data.settings.SettingsRepository
import com.soo.oratio.feature.novena.FakeNovenaRepository
import com.soo.oratio.feature.reminder.FakeReminderNotifier
import com.soo.oratio.feature.reminder.InMemorySettings
import com.soo.oratio.feature.rosary.FakeRecords
import com.soo.oratio.platform.HapticAvailability
import com.soo.oratio.platform.HapticPattern
import com.soo.oratio.platform.Haptics
import com.soo.oratio.platform.LinkTarget
import com.soo.oratio.platform.OfficialLink
import com.soo.oratio.platform.OfficialLinkLauncher
import com.soo.oratio.platform.OpenResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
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

    /** 알림 동기화는 개발자 시계를 옮겨도 실제 시계로 계획한다. OS 알람은 실제 시각에 울리기 때문이다(docs/02 §8-6 P10). */
    @Test
    fun remindersKeepTheRealClockWhenTheAppClockIsShifted() = runTest {
        // given
        val reminderSettings = InMemorySettings(AppSettings(rosaryReminder = LocalTime(20, 0)))
        val notifier = FakeReminderNotifier()
        val graph = assembleAppGraph(
            reminderSettings, FakeRecords(), rosary, haptics, links, novenas, AppConfig(isDebugBuild = true), fixedClock, notifier,
        ) { seoul }

        // when: 앱의 시계를 부활 대축일 직전으로 옮긴다.
        assertNotNull(graph.debug).apply(ClockPreset.EASTER_2026_BEFORE_BOUNDARY)
        graph.reminders.sync()

        // then: 알림 계획은 실제 시각(2026-10-03 14:20)부터이고, 같은 실행기를 그래프가 가진다.
        assertEquals("rosary-2026-10-03", notifier.scheduled.single().first().id)
        assertSame(notifier, graph.notifier)
    }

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
