package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.novena.MysteryCycle
import com.soo.oratio.core.data.novena.NovenaKind
import com.soo.oratio.core.data.settings.AngelusSlot
import com.soo.oratio.core.liturgy.LiturgicalSeason
import com.soo.oratio.feature.novena.novena
import com.soo.oratio.feature.pray.assertNoGuiltWords
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertTrue

/** 알림 문구는 독촉이 아니라 초대다(docs/02 §8-6). 모든 시기·슬롯·종류·일차의 문구가 같은 규칙을 지킨다. */
class ReminderCopyToneTest {

    private fun allCopy(): List<String> {
        val angelus = AngelusSlot.entries.flatMap { slot ->
            LiturgicalSeason.entries.flatMap { season -> listOf(ReminderCopy.angelusTitle(season), ReminderCopy.angelusBody(slot, season)) }
        }
        val rosary = listOf(ReminderCopy.ROSARY_TITLE, ReminderCopy.ROSARY_BODY)
        val novenas = listOf(
            novena(kind = NovenaKind.FIFTY_FOUR, cycle = MysteryCycle.THREE_DAY),
            novena(kind = NovenaKind.FIFTY_FOUR, cycle = MysteryCycle.FOUR_DAY),
            novena(kind = NovenaKind.NINE, cycle = MysteryCycle.NONE),
            novena(kind = NovenaKind.NINE, cycle = MysteryCycle.THREE_DAY),
        ).map { it.copy(reminderTime = LocalTime(20, 0)) }
        val novenaCopy = novenas.flatMap { prayer ->
            (1..prayer.length).flatMap { day -> listOf(ReminderCopy.novenaTitle(prayer, day), ReminderCopy.novenaBody(prayer, day)) }
        }
        return angelus + rosary + novenaCopy
    }

    /** 금지어(실패, 끊, 놓치, 밀린, 늦게 …)가 한 군데도 없다. */
    @Test
    fun noGuiltWordsInAnyReminderCopy() {
        // when & then
        assertNoGuiltWords(allCopy())
    }

    /** 본문은 모두 해요체로 끝난다("…요." 또는 "…요?"). */
    @Test
    fun everyBodyEndsInHaeyoStyle() {
        // given
        val bodies = AngelusSlot.entries.flatMap { slot -> LiturgicalSeason.entries.map { ReminderCopy.angelusBody(slot, it) } } +
            ReminderCopy.ROSARY_BODY +
            listOf(NovenaKind.FIFTY_FOUR to MysteryCycle.THREE_DAY, NovenaKind.NINE to MysteryCycle.NONE).flatMap { (kind, cycle) ->
                val prayer = novena(kind = kind, cycle = cycle)
                (1..prayer.length).map { ReminderCopy.novenaBody(prayer, it) }
            }

        // when & then
        bodies.forEach { body -> assertTrue(body.endsWith("요.") || body.endsWith("요?"), body) }
    }
}
