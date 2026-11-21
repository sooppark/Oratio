package com.soo.oratio.feature.reminder

import com.soo.oratio.feature.pray.assertNoGuiltWords
import kotlin.test.Test
import kotlin.test.assertTrue

/** 알림 설정 화면의 문구는 독촉하지 않는다(docs/02 §8-6). 정확한 알람 안내는 "늦게" 대신 "10분쯤 뒤에"를 쓴다. */
class ReminderSettingsCopyToneTest {

    /** 금지어(실패, 끊, 놓치, 밀린, 늦게 …)가 한 군데도 없다. */
    @Test
    fun noGuiltWordsInTheSettingsCopy() {
        // when & then
        assertNoGuiltWords(ReminderSettingsCopy.all)
    }

    /** 설명과 안내는 모두 해요체 문장으로 끝난다. */
    @Test
    fun descriptionsAndNoticesEndInHaeyoStyle() {
        // given
        val sentences = listOf(
            ReminderSettingsCopy.ANGELUS_SUPPORTING,
            ReminderSettingsCopy.ROSARY_DESCRIPTION,
            ReminderSettingsCopy.NOVENA_SUPPORTING,
            ReminderSettingsCopy.NOVENA_EMPTY,
            ReminderSettingsCopy.BLOCKED,
            ReminderSettingsCopy.EXACT_ALARM,
        )

        // when & then
        sentences.forEach { assertTrue(it.endsWith("요."), it) }
    }

    /** 정확한 알람 안내는 허용하지 않아도 알림이 온다는 것과, 지연이 몇 분에서 길게는 한 시간쯤이라는 것을 숨기지 않는다. */
    @Test
    fun exactAlarmNoticeStatesTheDelayInPlainWords() {
        // when & then
        assertTrue("알려 드리지만" in ReminderSettingsCopy.EXACT_ALARM)
        assertTrue("몇 분" in ReminderSettingsCopy.EXACT_ALARM)
        assertTrue("한 시간" in ReminderSettingsCopy.EXACT_ALARM)
    }
}
