package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.settings.AngelusSlot
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.data.settings.ChecklistItem
import com.soo.oratio.core.data.time.TodayProvider
import com.soo.oratio.feature.novena.FakeNovenaRepository
import com.soo.oratio.feature.novena.novena
import com.soo.oratio.feature.rosary.FakeRecords
import com.soo.oratio.feature.rosary.Seoul
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

private val BOUNDARY = LocalTime(3, 0)

private fun at(iso: String): LocalDateTime = LocalDateTime.parse(iso)

/** 가짜 저장소·가짜 실행기·움직이는 시계로 만든 [ReminderSync]. */
private class SyncRig(settings: AppSettings = AppSettings(), nowIso: String = "2026-11-22T10:00") {
    val settings = InMemorySettings(settings)
    val records = FakeRecords()
    val novenas = FakeNovenaRepository()
    val notifier = FakeReminderNotifier()
    val clock = MutableClock(at(nowIso).toInstant(Seoul))
    val sync = ReminderSync(this.settings, records, novenas, notifier, TodayProvider(clock, { Seoul }, flowOf(BOUNDARY)), clock, { Seoul })

    /** 7월 3일에 시작한 54일기도 하나(알림 시각이 있다)를 더한다. */
    fun addNovena(time: LocalTime? = LocalTime(20, 30)) = novenas.add(novena(start = "2026-11-18").copy(reminderTime = time))
}

/** 알림 동기화(docs/02 §8-6): 입력을 읽어 계획하고 실행기에 올린다. 알림이 막혀 있으면 모두 거둔다. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReminderSyncTest {

    /** 지금 기준으로 계획을 만들어 실행기에 한 번 올린다. */
    @Test
    fun syncHandsTheCurrentPlanToTheNotifier() = runTest {
        // given
        val rig = SyncRig(AppSettings(angelusReminders = setOf(AngelusSlot.MORNING), rosaryReminder = LocalTime(20, 0)))

        // when
        rig.sync.sync()

        // then
        val expected = planReminders(rig.settings.stored.value, emptyList(), emptySet(), at("2026-11-22T10:00"))
        assertEquals(listOf(expected), rig.notifier.scheduled)
        assertEquals("rosary-2026-11-22", expected.first().id)
    }

    /** 기기에서 알림이 막혀 있으면 계획 대신 빈 목록을 올려 이전 예약을 모두 없앤다. */
    @Test
    fun blockedNotificationsClearEverything() = runTest {
        // given
        val rig = SyncRig(AppSettings(rosaryReminder = LocalTime(20, 0)))
        rig.notifier.allowed = false

        // when
        rig.sync.sync()

        // then
        assertEquals(listOf(emptyList()), rig.notifier.scheduled)
    }

    /** 다시 불러도 같은 계획이다(같은 입력은 같은 결과). */
    @Test
    fun syncingTwiceGivesTheSamePlan() = runTest {
        // given
        val rig = SyncRig(AppSettings(angelusReminders = setOf(AngelusSlot.EVENING), rosaryReminder = LocalTime(20, 0)))
        rig.addNovena()

        // when
        rig.sync.sync()
        rig.sync.sync()

        // then
        assertEquals(2, rig.notifier.scheduled.size)
        assertEquals(rig.notifier.scheduled[0], rig.notifier.scheduled[1])
    }

    /** 오늘 묵주기도를 마치면 오늘 알림만 빠지고, 체크를 풀면 돌아온다. */
    @Test
    fun rosaryDoneTodayDropsOnlyTodaysReminder() = runTest {
        // given
        val rig = SyncRig(AppSettings(rosaryReminder = LocalTime(20, 0)))
        val today = LocalDate(2026, 11, 22)

        // when
        rig.records.setCompleted(today, ChecklistItem.ROSARY, true)
        rig.sync.sync()
        val done = rig.notifier.scheduled.last()
        rig.records.setCompleted(today, ChecklistItem.ROSARY, false)
        rig.sync.sync()
        val undone = rig.notifier.scheduled.last()

        // then
        assertTrue(done.none { it.id == "rosary-2026-11-22" })
        assertEquals("rosary-2026-11-23", done.first().id)
        assertEquals("rosary-2026-11-22", undone.first().id)
    }

    /** 54일·9일기도를 보관하거나 지우면 그 알림이 계획에서 사라진다. */
    @Test
    fun archivedOrDeletedNovenaLeavesThePlan() = runTest {
        // given
        val rig = SyncRig()
        val kept = rig.addNovena()
        val removed = rig.addNovena()

        // when
        rig.sync.sync()
        val before = rig.notifier.scheduled.last().map { it.stream }.toSet()
        rig.novenas.archive(kept.id)
        rig.novenas.delete(removed.id)
        rig.sync.sync()
        val after = rig.notifier.scheduled.last()

        // then
        assertEquals(setOf("novena-${kept.id}", "novena-${removed.id}"), before)
        assertEquals(emptyList(), after)
    }

    /** 알람이 울리면 그 시각의 알림을 게시하게 넘기고 다음 알림에 알람을 건다. */
    @Test
    fun onAlarmPostsTheDueReminderAndSchedulesTheNext() = runTest {
        // given
        val rig = SyncRig(AppSettings(rosaryReminder = LocalTime(20, 0)), nowIso = "2026-11-22T20:00:03")
        var posted: List<Reminder> = emptyList()

        // when
        rig.sync.onAlarm(at("2026-11-22T20:00")) { posted = it }

        // then
        assertEquals(listOf("rosary-2026-11-22"), posted.map { it.id })
        assertEquals("rosary-2026-11-23", rig.notifier.scheduled.last().first().id)
    }

    /** 게시가 실패해도 다음 알람은 건다. 알람 사슬이 끊기면 모든 알림이 멈춘다. */
    @Test
    fun onAlarmSchedulesTheNextEvenWhenPostingFails() = runTest {
        // given
        val rig = SyncRig(AppSettings(rosaryReminder = LocalTime(20, 0)), nowIso = "2026-11-22T20:00:03")

        // when & then
        assertFailsWith<IllegalStateException> { rig.sync.onAlarm(at("2026-11-22T20:00")) { error("게시 실패") } }
        assertEquals("rosary-2026-11-23", rig.notifier.scheduled.last().first().id)
    }

    /** 알림이 막혀 있으면 게시하지 않고 예약만 거둔다. */
    @Test
    fun onAlarmPostsNothingWhileBlocked() = runTest {
        // given
        val rig = SyncRig(AppSettings(rosaryReminder = LocalTime(20, 0)), nowIso = "2026-11-22T20:00:03")
        rig.notifier.allowed = false
        var posted = false

        // when
        rig.sync.onAlarm(at("2026-11-22T20:00")) { posted = true }

        // then
        assertEquals(false, posted)
        assertEquals(listOf(emptyList()), rig.notifier.scheduled)
    }

    /** 알람은 취소되지 못했어도, 그 사이에 묵주기도를 마쳤다면 울려도 게시하지 않는다. */
    @Test
    fun onAlarmSkipsARosaryPrayedBeforeItRang() = runTest {
        // given
        val rig = SyncRig(AppSettings(rosaryReminder = LocalTime(20, 0)), nowIso = "2026-11-22T20:00:03")
        rig.records.setCompleted(LocalDate(2026, 11, 22), ChecklistItem.ROSARY, true)
        var posted: List<Reminder>? = null

        // when
        rig.sync.onAlarm(at("2026-11-22T20:00")) { posted = it }

        // then
        assertEquals(emptyList(), posted)
        assertEquals("rosary-2026-11-23", rig.notifier.scheduled.last().first().id)
    }

    /** 계획에 영향을 주는 입력(설정, 기도, 오늘의 체크, 새로고침)이 바뀔 때마다 입력 변화가 나온다. */
    @Test
    fun inputChangesEmitForEverythingThatChangesThePlan() = runTest {
        // given
        val rig = SyncRig()
        var count = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { rig.sync.inputChanges.collect { count++ } }
        runCurrent()
        assertTrue(count >= 1, "수집을 시작하면 처음 값이 나온다")

        // when & then
        var before = count
        rig.settings.update { it.copy(rosaryReminder = LocalTime(20, 0)) }
        runCurrent()
        assertTrue(count > before, "설정")

        before = count
        rig.addNovena()
        runCurrent()
        assertTrue(count > before, "기도")

        before = count
        rig.records.setCompleted(LocalDate(2026, 11, 22), ChecklistItem.ROSARY, true)
        runCurrent()
        assertTrue(count > before, "오늘의 체크")

        before = count
        rig.sync.refresh()
        runCurrent()
        assertTrue(count > before, "새로고침")
    }
}
