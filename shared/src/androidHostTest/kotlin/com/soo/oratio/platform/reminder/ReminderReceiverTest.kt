package com.soo.oratio.platform.reminder

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * 알람 방송이 싣는 알림 시각을 읽는 판단을 확인한다. 읽지 못하면 리시버가 계획을 다시 올려 알람 사슬을 잇는다.
 * 순수 함수라서 호스트에서 Android 프레임워크를 호출하지 않는다.
 */
class ReminderReceiverTest {

    private val at = LocalDateTime(2026, 11, 22, 6, 0)

    /** 알람을 걸 때 싣는 문자열(`LocalDateTime.toString()`, ISO)을 그대로 읽는다. */
    @Test
    fun readsTheTimeTheAlarmWasSetFor() {
        // given
        val extra = at.toString()

        // when
        val scheduledAt = scheduledAtOf(ReminderReceiver.ACTION_ALARM, extra)

        // then
        assertEquals("2026-11-22T06:00", extra)
        assertEquals(at, scheduledAt)
    }

    /** 알람인데 시각이 없거나 읽을 수 없으면 null이다. 그러면 리시버가 계획을 다시 올려 다음 알람을 건다. */
    @Test
    fun nullWhenTheAlarmHasNoReadableTime() {
        listOf(null, "", "내일 아침", "2026-11-22").forEach { extra ->
            // when & then
            assertNull(scheduledAtOf(ReminderReceiver.ACTION_ALARM, extra), "extra=$extra")
        }
    }

    /** 시스템 방송(재부팅·시각 변경 등)은 알람이 아니므로 시각이 실려 있어도 읽지 않는다. */
    @Test
    fun systemBroadcastsAreNotAlarms() {
        listOf(null, "android.intent.action.BOOT_COMPLETED", "android.intent.action.TIME_SET").forEach { action ->
            // when & then
            assertNull(scheduledAtOf(action, at.toString()), "action=$action")
        }
    }
}
