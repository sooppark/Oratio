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
        // given
        val novena = novena(onDay = 1..2)

        // when
        val months = novenaCalendarMonths(novena, day("2026-07-05"))

        // then
        assertEquals(listOf("2026년 7월", "2026년 8월"), months.map { it.title })
        val july = months[0]
        assertEquals(listOf("일", "월", "화", "수", "목", "금", "토"), july.weekdayLabels)
        // 2026-07-01은 수요일이다. 빈칸 3개, 날짜 31개, 빈칸 1개로 5주가 된다.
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
        assertEquals(NovenaMark.Today, july.weeks[1][0]?.mark) // 일요일 07-05 = 3일째
        assertEquals(29, july.agenda.size)
        assertEquals("7월 3일 (금) · 1일째 · 청원 · 환희의 신비", july.agenda.first().text)
        assertEquals("7월 3일 금요일, 1일째, 청원, 환희의 신비", july.agenda.first().spokenText)
        // 2026-08-01은 토요일이고 novena는 25일에 끝난다.
        val august = months[1]
        assertEquals(6, august.weeks[0].count { it == null })
        assertEquals((30..54).toList(), august.agenda.map { it.key })
    }

    @Test
    fun monthsSpanTheShiftedRangeAndLeapFebruary() {
        // given: 이어 가기가 없는 novena
        val unshifted = novena(start = "2028-01-20")

        // when
        val plain = novenaCalendarMonths(unshifted, day("2028-01-20"))

        // then
        assertEquals(listOf("2028년 1월", "2028년 2월", "2028년 3월"), plain.map { it.title })
        assertEquals(29, plain[1].weeks.flatten().count { it != null }, "February 2028 has 29 days")


        // given: 40일째(02-28)부터 03-20으로 이어 가면 마치는 날이 04-03으로 밀려 네 번째 달이 생긴다.
        val shifted = novena(start = "2028-01-20", onDay = 1..39, shifts = listOf(NovenaShift(1, 40, day("2028-03-20"))))

        // when
        val months = novenaCalendarMonths(shifted, day("2028-03-20"))

        // then
        assertEquals(listOf("2028년 1월", "2028년 2월", "2028년 3월", "2028년 4월"), months.map { it.title })
        val march = months[2].weeks.flatten().filterNotNull()
        assertNull(march.first { it.dateLabel == "1" }.key, "a date the shift left behind is a plain date")
        assertEquals(40, march.first { it.dateLabel == "20" }.key)
        assertEquals(listOf(52, 53, 54), months[3].agenda.map { it.key })
    }
}
