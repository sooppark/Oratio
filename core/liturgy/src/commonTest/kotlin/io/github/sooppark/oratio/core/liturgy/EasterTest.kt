package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 부활 대축일 계산을 고정 날짜와 독립 계산법으로 확인한다. */
class EasterTest {

    /** 뼈대 단계의 고정 날짜와 일치한다. */
    @Test
    fun matchesSkeletonFixtures() {
        // when & then
        // docs/04 §8-1. 2024, 2025, 2027은 마스터 플랜에서 가져왔다.
        assertEquals(date("2024-03-31"), LiturgicalCalendar.easter(2024))
        assertEquals(date("2025-04-20"), LiturgicalCalendar.easter(2025))
        // 2026: 조사 ③(2026-09-28)은 CBCK 공지와 일치한다고 보고한다(https://missa.cbck.or.kr/Liturgy/2026).
        // 아직 사람이 대조하지 않았다(docs/04 §8-4) — https://missa.cbck.or.kr/DailyMissa/20260405, not yet compared
        assertEquals(date("2026-04-05"), LiturgicalCalendar.easter(2026))
        assertEquals(date("2027-03-28"), LiturgicalCalendar.easter(2027))
    }

    /** 가장 이른 부활 대축일은 3월 22일이다. */
    @Test
    fun earliestPossibleEasterIsMarch22() {
        // when & then
        assertEquals(date("1818-03-22"), LiturgicalCalendar.easter(1818))
        assertEquals(date("2285-03-22"), LiturgicalCalendar.easter(2285))
    }

    /** 가장 늦은 부활 대축일은 4월 25일이다. */
    @Test
    fun latestPossibleEasterIsApril25() {
        // when & then
        assertEquals(date("1943-04-25"), LiturgicalCalendar.easter(1943))
        assertEquals(date("2038-04-25"), LiturgicalCalendar.easter(2038))
    }

    /** 지원하는 첫 해와 마지막 해의 부활 대축일이 맞다. */
    @Test
    fun firstAndLastSupportedYears() {
        // when & then
        assertEquals(date("1583-04-10"), LiturgicalCalendar.easter(1583))
        assertEquals(date("4099-04-19"), LiturgicalCalendar.easter(4099))
    }

    /** 지원하는 모든 해에서 부활 대축일은 3/22~4/25 사이의 주일이다. */
    @Test
    fun isASundayBetweenMarch22AndApril25InEverySupportedYear() {
        for (year in LiturgicalCalendar.supportedYears) {
            // when
            val easter = LiturgicalCalendar.easter(year)

            // then
            assertEquals(DayOfWeek.SUNDAY, easter.dayOfWeek, "easter($year) = $easter")
            assertTrue(easter in LocalDate(year, 3, 22)..LocalDate(year, 4, 25), "easter($year) = $easter")
        }
    }

    /** 지원하는 모든 해에서 독립된 부활 계산법과 결과가 같다. */
    @Test
    fun agreesWithAnIndependentComputusInEverySupportedYear() {
        for (year in LiturgicalCalendar.supportedYears) {
            // given
            val expected = oudinEaster(year)

            // when
            val actual = LiturgicalCalendar.easter(year)

            // then
            assertEquals(expected, actual, "year $year")
        }
    }

    /**
     * 테스트 기준값: Explanatory Supplement to the Astronomical Almanac에 실린 Oudin(1940)의 그레고리력 부활 계산법.
     * 엔진의 Meeus/Jones/Butcher 공식과 유도 방식이 다르다.
     * 1583~4099년에서는 중간 값이 모두 0 이상이라 `/`와 `%`가 내림 연산처럼 동작한다.
     */
    private fun oudinEaster(year: Int): LocalDate {
        val g = year % 19
        val c = year / 100
        val h = (c - c / 4 - (8 * c + 13) / 25 + 19 * g + 15) % 30
        val i = h - (h / 28) * (1 - (h / 28) * (29 / (h + 1)) * ((21 - g) / 11))
        val j = (year + year / 4 + i + 2 - c + c / 4) % 7
        val p = i - j
        return LocalDate(year, 3 + (p + 26) / 30, 1 + (p + 27 + (p + 6) / 40) % 31)
    }
}
