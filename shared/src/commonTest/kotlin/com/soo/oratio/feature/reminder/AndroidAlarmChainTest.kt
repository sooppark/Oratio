package com.soo.oratio.feature.reminder

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

private fun at(iso: String): LocalDateTime = LocalDateTime.parse(iso)

private fun reminder(id: String, iso: String) = Reminder(id, ReminderKind.ROSARY, "rosary", at(iso), "제목", "본문이에요.")

/**
 * Android 알람 사슬(docs/02 §8-6 P4): 알람이 울릴 때 게시할 알림만 고른다. 알람이 조금 늦어도 한 번씩만,
 * 오래된 것은 버린다.
 */
class AndroidAlarmChainTest {

    /** 제때 울린 알람은 그 시각의 알림만 게시한다. */
    @Test
    fun onTimeAlarmPostsTheReminderOfThatMoment() {
        // given
        val reminders = listOf(reminder("a", "2026-11-22T06:00"), reminder("b", "2026-11-22T12:00"))

        // when
        val due = dueOnAlarm(reminders, scheduledAt = at("2026-11-22T06:00"), now = at("2026-11-22T06:00:02"))

        // then
        assertEquals(listOf("a"), due.map { it.id })
    }

    /** 같은 시각의 알림이 여럿이면 모두, id순으로 한 번씩 게시한다. */
    @Test
    fun remindersAtTheSameMomentArePostedTogether() {
        // given
        val reminders = listOf(reminder("b", "2026-11-22T18:00"), reminder("a", "2026-11-22T18:00"))

        // when
        val due = dueOnAlarm(reminders, scheduledAt = at("2026-11-22T18:00"), now = at("2026-11-22T18:00:01"))

        // then
        assertEquals(listOf("a", "b"), due.map { it.id })
    }

    /** 알람이 늦게 울려 그 사이 시각의 알림이 둘이면 둘 다 게시한다. */
    @Test
    fun aLateAlarmPostsEveryReminderThatCameDueMeanwhile() {
        // given
        val reminders = listOf(reminder("a", "2026-11-22T06:00"), reminder("b", "2026-11-22T06:10"), reminder("c", "2026-11-22T06:30"))

        // when
        val due = dueOnAlarm(reminders, scheduledAt = at("2026-11-22T06:00"), now = at("2026-11-22T06:20"))

        // then
        assertEquals(listOf("a", "b"), due.map { it.id })
    }

    /** 60분 안이면 게시하고(경계 포함), 넘으면 버린다(재부팅 직후 등 오래된 알림). */
    @Test
    fun graceIsSixtyMinutesAndInclusive() {
        // given
        val reminders = listOf(reminder("a", "2026-11-22T06:00"))

        // when
        val onTheEdge = dueOnAlarm(reminders, at("2026-11-22T06:00"), at("2026-11-22T07:00"), grace = 60.minutes)
        val tooLate = dueOnAlarm(reminders, at("2026-11-22T06:00"), at("2026-11-22T07:01"), grace = 60.minutes)

        // then
        assertEquals(listOf("a"), onTheEdge.map { it.id })
        assertEquals(emptyList(), tooLate)
    }

    /** 알람을 건 시각 이전의 알림과 아직 오지 않은 알림은 게시하지 않는다. */
    @Test
    fun remindersBeforeTheScheduledMomentOrAfterNowAreNotDue() {
        // given
        val reminders = listOf(reminder("early", "2026-11-22T05:50"), reminder("late", "2026-11-22T06:05"))

        // when
        val due = dueOnAlarm(reminders, scheduledAt = at("2026-11-22T06:00"), now = at("2026-11-22T06:01"))

        // then
        assertEquals(emptyList(), due)
    }
}
