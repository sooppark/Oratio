package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.feature.pray.assertNoGuiltWords
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The 묵주기도 card on the 기도 home: in progress > prayed today > the day's set. */
class RosaryHomeStateTest {
    private val friday = LocalDate(2026, 10, 2)

    @Test
    fun idleShowsTheSetOfThePrayerDay() {
        val day = rosaryHomeState(snapshotAt("2026-10-03T14:00"), progress = null, prayedToday = false)
        assertEquals(listOf("오늘의 신비 · 환희의 신비"), day.lines.map { it.text })
        assertEquals("묵주기도 시작", day.actionLabel)
        assertFalse(day.resumes)
        assertFalse(day.prayed)

        // Saturday 01:00 is still Friday's prayer.
        val night = rosaryHomeState(snapshotAt("2026-10-03T01:00"), progress = null, prayedToday = false)
        assertEquals(listOf("어제의 신비 · 고통의 신비"), night.lines.map { it.text })
    }

    @Test
    fun inProgressWinsAndSaysWhereToContinue() {
        val progress = RosaryProgress(RosaryMystery.SORROWFUL, section = 2, bead = 4, prayerDay = friday)
        // Even with the day's rosary already recorded, the one in progress comes first.
        val sameDay = rosaryHomeState(snapshotAt("2026-10-02T21:00"), progress, prayedToday = true)
        assertEquals(listOf("고통의 신비 · 2단 4번째 알 차례예요"), sameDay.lines.map { it.text })
        assertEquals("이어서 바치기", sameDay.actionLabel)
        assertTrue(sameDay.resumes)
        assertFalse(sameDay.prayed)

        val later = rosaryHomeState(snapshotAt("2026-10-04T08:00"), progress, prayedToday = false)
        assertEquals(listOf("고통의 신비 · 2단 4번째 알 차례예요", "10월 2일 (금)에 시작했어요"), later.lines.map { it.text })
        assertEquals("10월 2일 금요일에 시작했어요", later.lines[1].spoken)
    }

    @Test
    fun prayedTodayIsShownWhenNothingIsInProgress() {
        val day = rosaryHomeState(snapshotAt("2026-10-02T21:00"), progress = null, prayedToday = true)
        assertTrue(day.prayed)
        assertEquals(listOf("오늘 묵주기도를 바쳤어요"), day.lines.map { it.text })
        assertEquals("묵주기도 열기", day.actionLabel)
        assertFalse(day.resumes)

        val night = rosaryHomeState(snapshotAt("2026-10-03T01:00"), progress = null, prayedToday = true)
        assertEquals(listOf("어제 기도로 묵주기도를 바쳤어요"), night.lines.map { it.text })

        // Copy check for the card, with the start and praying screens' in RosaryLabelsTest.
        assertNoGuiltWords((day.lines + night.lines).flatMap { listOf(it.text, it.spoken) } + day.actionLabel)
    }
}
