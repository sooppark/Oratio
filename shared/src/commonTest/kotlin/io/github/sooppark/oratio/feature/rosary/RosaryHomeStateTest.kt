package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.feature.pray.assertNoGuiltWords
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 기도 홈의 묵주기도 카드. 진행 중 > 오늘 바침 > 그날의 신비 순으로 보여 준다. */
class RosaryHomeStateTest {
    private val friday = LocalDate(2026, 10, 2)

    @Test
    fun idleShowsTheSetOfThePrayerDay() {
        // when
        val day = rosaryHomeState(snapshotAt("2026-10-03T14:00"), progress = null, prayedToday = false)

        // then
        assertEquals(listOf("오늘의 신비 · 환희의 신비"), day.lines.map { it.text })
        assertEquals("묵주기도 시작", day.actionLabel)
        assertFalse(day.resumes)
        assertFalse(day.prayed)

        // when
        // 토요일 01:00은 아직 금요일의 기도이다.
        val night = rosaryHomeState(snapshotAt("2026-10-03T01:00"), progress = null, prayedToday = false)

        // then
        assertEquals(listOf("어제의 신비 · 고통의 신비"), night.lines.map { it.text })
    }

    @Test
    fun inProgressWinsAndSaysWhereToContinue() {
        // given
        val progress = RosaryProgress(RosaryMystery.SORROWFUL, section = 2, bead = 4, prayerDay = friday)

        // when
        // 그날의 묵주기도를 이미 기록했어도 진행 중인 기도가 먼저다.
        val sameDay = rosaryHomeState(snapshotAt("2026-10-02T21:00"), progress, prayedToday = true)

        // then
        assertEquals(listOf("고통의 신비 · 2단 4번째 알 차례예요"), sameDay.lines.map { it.text })
        assertEquals("이어서 바치기", sameDay.actionLabel)
        assertTrue(sameDay.resumes)
        assertFalse(sameDay.prayed)

        // when
        val later = rosaryHomeState(snapshotAt("2026-10-04T08:00"), progress, prayedToday = false)

        // then
        assertEquals(listOf("고통의 신비 · 2단 4번째 알 차례예요", "10월 2일 (금)에 시작했어요"), later.lines.map { it.text })
        assertEquals("10월 2일 금요일에 시작했어요", later.lines[1].spoken)
    }

    @Test
    fun prayedTodayIsShownWhenNothingIsInProgress() {
        // when
        val day = rosaryHomeState(snapshotAt("2026-10-02T21:00"), progress = null, prayedToday = true)

        // then
        assertTrue(day.prayed)
        assertEquals(listOf("오늘 묵주기도를 바쳤어요"), day.lines.map { it.text })
        assertEquals("묵주기도 열기", day.actionLabel)
        assertFalse(day.resumes)

        // when
        val night = rosaryHomeState(snapshotAt("2026-10-03T01:00"), progress = null, prayedToday = true)

        // then
        assertEquals(listOf("어제 기도로 묵주기도를 바쳤어요"), night.lines.map { it.text })

        // 카드의 문구 점검이다. 시작·기도 화면의 문구 점검은 RosaryLabelsTest에 있다.
        assertNoGuiltWords((day.lines + night.lines).flatMap { listOf(it.text, it.spoken) } + day.actionLabel)
    }
}
