package com.soo.oratio.platform.reminder

import com.soo.oratio.feature.pray.assertNoGuiltWords
import com.soo.oratio.feature.reminder.ReminderKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 알림 종류를 채널로 옮기는 순수 함수와 채널 문구를 확인한다(docs/02 §8-6: 다른 종류의 알림이 섞이지 않는다,
 * 문구는 독촉이 아니라 초대다). 호스트에서 Android 프레임워크를 호출하지 않는다.
 */
class ReminderChannelTest {

    /** 종류마다 채널이 따로 있어서 한 종류의 알림이 다른 종류의 채널에 올라가지 않는다. */
    @Test
    fun everyKindHasItsOwnChannel() {
        // when
        val ids = ReminderKind.entries.map { channelFor(it).id }

        // then
        assertEquals(ReminderKind.entries.size, ids.toSet().size, "ids=$ids")
    }

    /** 채널 id는 사용자가 시스템 설정에서 바꾼 소리·표시가 이어지도록 고정이다. 바꾸면 이 테스트가 깨진다. */
    @Test
    fun channelIdsAreStable() {
        // when & then
        assertEquals("angelus", channelFor(ReminderKind.ANGELUS).id)
        assertEquals("rosary", channelFor(ReminderKind.ROSARY).id)
        assertEquals("novena", channelFor(ReminderKind.NOVENA).id)
    }

    /** 채널 이름은 시스템 설정에 보이는 기도 이름 그대로다. 54일기도와 9일기도는 한 채널을 쓴다. */
    @Test
    fun channelLabelsArePrayerNames() {
        // when & then
        assertEquals("삼종기도", channelFor(ReminderKind.ANGELUS).label)
        assertEquals("묵주기도", channelFor(ReminderKind.ROSARY).label)
        assertEquals("54일·9일기도", channelFor(ReminderKind.NOVENA).label)
    }

    /** 채널 설명은 해요체이고, 빠진 날이나 중단을 탓하는 말이 없다. */
    @Test
    fun channelDescriptionsArePoliteAndFreeOfGuiltWords() {
        // given
        val copy = ReminderChannel.entries.flatMap { listOf(it.label, it.description) }

        // when & then
        assertNoGuiltWords(copy)
        ReminderChannel.entries.forEach { channel ->
            assertTrue(channel.description.endsWith("요."), "해요체로 끝나야 한다: ${channel.description}")
        }
    }
}
