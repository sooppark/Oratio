package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.data.LunarHolidayTable
import io.github.sooppark.oratio.core.liturgy.internal.YearAnchors
import io.github.sooppark.oratio.core.liturgy.internal.YearContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.next
import kotlinx.datetime.nextOrSame
import kotlinx.datetime.plus

/**
 * 한국 천주교 전례력(docs/04 §7).
 *
 * 순수하고 결정적이다: 시계, 시간대, 플랫폼에 접근하지 않는다. 호출하는 쪽이 달력 날짜를 넘긴다.
 * 현행 한국 규칙(공현·승천·성체 성혈 대축일을 주일에 지냄)을 모든 해에 적용한다.
 * 모든 함수는 [supportedYears] 밖의 해에 [IllegalArgumentException]을 던진다.
 */
object LiturgicalCalendar {

    /**
     * 모든 함수가 받아들이는 연도. 하한 1583은 그레고리력의 첫 온전한 해다. 상한 4099는 일부러 보수적으로 잡은
     * 값이며 부활 날짜 계산법의 한계가 아니다. Meeus/Jones/Butcher 알고리즘은 1583년 이후 모든 그레고리력 연도에서
     * 성립한다. 범위를 넓히는 것은 API 변경이므로 테스트도 고쳐야 한다.
     */
    val supportedYears: IntRange = 1583..4099

    /**
     * 설·한가위를 아는 연도(내장 음력 표, tools/lunar). 이 밖에서는 [dayOf]가 설/한가위 기원 미사를 내지 않는다.
     * UI는 표가 끝났음을 사용자에게 알릴 수 있다.
     */
    val lunarHolidayYears: IntRange get() = LunarHolidayTable.years

    /** 부활 대축일. 그레고리력 부활 날짜 계산법 Meeus/Jones/Butcher를 쓴다(docs/04 §7-2). */
    fun easter(year: Int): LocalDate {
        requireSupported(year)
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = (h + l - 7 * m + 114) % 31 + 1
        return LocalDate(year, month, day)
    }

    /** 주님 공현. 한국에서는 1월 2~8일 사이의 주일에 지낸다. */
    fun epiphany(year: Int): LocalDate = dateIn(year, month = 1, day = 2).nextOrSame(DayOfWeek.SUNDAY)

    /** 주님 세례. [epiphany] 다음 주일이며, 공현이 1월 7일이나 8일이면 월요일이다. */
    fun baptism(year: Int): LocalDate {
        val epiphany = epiphany(year)
        return if (epiphany.day >= 7) epiphany.plusDays(1) else epiphany.next(DayOfWeek.SUNDAY)
    }

    /** 재의 수요일. 부활 − 46일. */
    fun ashWednesday(year: Int): LocalDate = easter(year).plusDays(YearAnchors.ASH_WEDNESDAY)

    /** 주님 수난 성지 주일. 부활 − 7일. */
    fun palmSunday(year: Int): LocalDate = easter(year).plusDays(YearAnchors.PALM_SUNDAY)

    /** 성금요일. 부활 − 2일. */
    fun goodFriday(year: Int): LocalDate = easter(year).plusDays(YearAnchors.GOOD_FRIDAY)

    /** 주님 승천. 한국에서는 주일로 옮긴다: 부활 + 42일. */
    fun ascension(year: Int): LocalDate = easter(year).plusDays(YearAnchors.ASCENSION)

    /** 성령 강림 대축일. 부활 + 49일. */
    fun pentecost(year: Int): LocalDate = easter(year).plusDays(YearAnchors.PENTECOST)

    /** 삼위일체 대축일. 부활 + 56일. */
    fun trinity(year: Int): LocalDate = easter(year).plusDays(YearAnchors.TRINITY)

    /** 성체 성혈 대축일. 한국에서는 주일로 옮긴다: 부활 + 63일. */
    fun corpusChristi(year: Int): LocalDate = easter(year).plusDays(YearAnchors.CORPUS_CHRISTI)

    /** 예수 성심 대축일. 부활 + 68일. */
    fun sacredHeart(year: Int): LocalDate = easter(year).plusDays(YearAnchors.SACRED_HEART)

    /** 대림 제1주일. 11월 27일~12월 3일 사이의 주일. */
    fun advent1(year: Int): LocalDate = dateIn(year, month = 11, day = 27).nextOrSame(DayOfWeek.SUNDAY)

    /** 그리스도왕 대축일. 연중 마지막 주일: [advent1] − 7일. */
    fun christTheKing(year: Int): LocalDate = advent1(year).plusDays(-7)

    /**
     * 성가정 축일. 성탄 팔일 축제(12월 26~31일) 안의 주일이다. 성탄이 주일이라 팔일 안에 다른 주일이 없으면
     * 12월 30일이다(docs/04 §7-3).
     */
    fun holyFamily(year: Int): LocalDate {
        val christmas = dateIn(year, month = 12, day = 25)
        return if (christmas.dayOfWeek == DayOfWeek.SUNDAY) LocalDate(year, 12, 30) else christmas.next(DayOfWeek.SUNDAY)
    }

    /**
     * [date]의 전례력 연도(docs/04 §7-7). 대림 제1주일에 시작하고 끝나는 해의 연도로 이름을 붙이므로,
     * [advent1]부터의 날짜는 다음 해 번호를 가진다.
     */
    fun liturgicalYear(date: LocalDate): Int = if (date >= advent1(date.year)) date.year + 1 else date.year

    /** 달력이 [date]에 대해 알려 주는 것(docs/04 §7-4~§7-10): 시기, 색, 순위, 전례일, 독서 주기. */
    fun dayOf(date: LocalDate): LiturgicalDay {
        requireSupported(date.year)
        return YearContext(date.year).resolve(date)
    }

    /** [year]의 모든 날, 1월 1일부터 12월 31일까지 순서대로: `daysIn(y)[i] == dayOf(1월 1일 + i)`. */
    fun daysIn(year: Int): List<LiturgicalDay> {
        requireSupported(year)
        val context = YearContext(year)
        val first = LocalDate(year, 1, 1).toEpochDays()
        val last = LocalDate(year, 12, 31).toEpochDays()
        return (first..last).map { context.resolve(LocalDate.fromEpochDays(it)) }
    }

    /**
     * [year]에 [id]를 지내는 날짜. 그날의 전례일로든 기념으로든, 이동(UNLY 5, 60)을 거친 뒤의 날짜다.
     * 그해에 생략되거나(예: 주일과 겹친 축일) 싣지 않은 전례일이면 null이다.
     */
    fun observedDate(id: CelebrationId, year: Int): LocalDate? {
        requireSupported(year)
        return YearContext(year).observedDate(id)
    }

    private fun requireSupported(year: Int) {
        require(year in supportedYears) { "Year $year is outside the supported range $supportedYears" }
    }

    private fun dateIn(year: Int, month: Int, day: Int): LocalDate {
        requireSupported(year)
        return LocalDate(year, month, day)
    }

    private fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
}
