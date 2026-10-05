package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.NovenaShift
import io.github.sooppark.oratio.core.designsystem.component.NovenaMark
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NovenaCalendarLayoutTest {
    @Test
    fun weeksStartOnSunday() {
        val months = novenaCalendarMonths(novena(onDay = 1..2), day("2026-07-05"))
        assertEquals(listOf("2026년 7월", "2026년 8월"), months.map { it.title })
        val july = months[0]
        assertEquals(listOf("일", "월", "화", "수", "목", "금", "토"), july.weekdayLabels)
        // 2026-07-01 is a Wednesday: three blanks, then 31 dates, then one blank — five weeks.
        assertEquals(5, july.weeks.size)
        assertTrue(july.weeks.all { it.size == 7 })
        assertEquals(listOf(null, null, null), july.weeks[0].take(3))
        assertEquals("1", july.weeks[0][3]?.dateLabel)
        assertNull(july.weeks[0][3]?.key, "before the start")
        val third = july.weeks[0][5]!!
        assertEquals(1, third.key)
        assertEquals(NovenaMark.Done, third.mark)
        assertEquals("완료", third.markLabel)
        assertEquals("7월 3일 금요일, 1일째, 청원, 환희의 신비, 완료", third.spokenLabel)
        assertEquals(NovenaMark.Today, july.weeks[1][0]?.mark) // Sunday 07-05 = day 3
        assertEquals(29, july.agenda.size)
        assertEquals("7월 3일 (금) · 1일째 · 청원 · 환희의 신비", july.agenda.first().text)
        assertEquals("7월 3일 금요일, 1일째, 청원, 환희의 신비", july.agenda.first().spokenText)
        // 2026-08-01 is a Saturday; the novena ends on the 25th.
        val august = months[1]
        assertEquals(6, august.weeks[0].count { it == null })
        assertEquals((30..54).toList(), august.agenda.map { it.key })
    }

    @Test
    fun monthsSpanTheShiftedRangeAndLeapFebruary() {
        val plain = novenaCalendarMonths(novena(start = "2028-01-20"), day("2028-01-20"))
        assertEquals(listOf("2028년 1월", "2028년 2월", "2028년 3월"), plain.map { it.title })
        assertEquals(29, plain[1].weeks.flatten().count { it != null }, "February 2028 has 29 days")

        // 이어 가기 from day 40 (02-28) to 03-20 moves the end to 04-03: a fourth month.
        val shifted = novena(start = "2028-01-20", onDay = 1..39, shifts = listOf(NovenaShift(1, 40, day("2028-03-20"))))
        val months = novenaCalendarMonths(shifted, day("2028-03-20"))
        assertEquals(listOf("2028년 1월", "2028년 2월", "2028년 3월", "2028년 4월"), months.map { it.title })
        val march = months[2].weeks.flatten().filterNotNull()
        assertNull(march.first { it.dateLabel == "1" }.key, "a date the shift left behind is a plain date")
        assertEquals(40, march.first { it.dateLabel == "20" }.key)
        assertEquals(listOf(52, 53, 54), months[3].agenda.map { it.key })
    }
}
