package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MovableFeastsTest {

    /** 2026년 이동 축일 9개가 CBCK 발표와 같은지 확인한다. */
    @Test
    fun matches2026CbckAnnouncement() {
        // docs/04 §8-1. 출처(docs/04 §8-4): 조사 ③(2026-09-28)이
        // https://missa.cbck.or.kr/Liturgy/2026 을 인용하며 모든 값이 CBCK 발표와 일치한다고 보고했다.
        // 아직 사람이 대조하지 않았다. 대조하면 "not yet compared"를 "compared YYYY-MM-DD"로 바꾼다.
        // when & then
        assertEquals(date("2026-01-04"), LiturgicalCalendar.epiphany(2026)) // https://missa.cbck.or.kr/DailyMissa/20260104, not yet compared
        assertEquals(date("2026-01-11"), LiturgicalCalendar.baptism(2026)) // https://missa.cbck.or.kr/DailyMissa/20260111, not yet compared
        assertEquals(date("2026-02-18"), LiturgicalCalendar.ashWednesday(2026)) // https://missa.cbck.or.kr/DailyMissa/20260218, not yet compared
        assertEquals(date("2026-03-29"), LiturgicalCalendar.palmSunday(2026)) // https://missa.cbck.or.kr/DailyMissa/20260329, not yet compared
        assertEquals(date("2026-04-03"), LiturgicalCalendar.goodFriday(2026)) // https://missa.cbck.or.kr/DailyMissa/20260403, not yet compared
        assertEquals(date("2026-05-17"), LiturgicalCalendar.ascension(2026)) // https://missa.cbck.or.kr/DailyMissa/20260517, not yet compared
        assertEquals(date("2026-05-24"), LiturgicalCalendar.pentecost(2026)) // https://missa.cbck.or.kr/DailyMissa/20260524, not yet compared
        assertEquals(date("2026-06-07"), LiturgicalCalendar.corpusChristi(2026)) // https://missa.cbck.or.kr/DailyMissa/20260607, not yet compared
        assertEquals(date("2026-11-29"), LiturgicalCalendar.advent1(2026)) // https://missa.cbck.or.kr/DailyMissa/20261129, not yet compared
    }

    /** 나머지 이동 축일 4개도 2026년 CBCK 발표와 같은지 확인한다. */
    @Test
    fun matches2026CbckAnnouncementForTheRestOfTheMovableFeasts() {
        // docs/04 §8-2 "2026 이동 축일 전체(CBCK 일치)" — 조사 ③, https://missa.cbck.or.kr/Liturgy/2026, not yet compared
        // when & then
        assertEquals(date("2026-05-31"), LiturgicalCalendar.trinity(2026)) // https://missa.cbck.or.kr/DailyMissa/20260531, not yet compared
        assertEquals(date("2026-06-12"), LiturgicalCalendar.sacredHeart(2026)) // https://missa.cbck.or.kr/DailyMissa/20260612, not yet compared
        assertEquals(date("2026-11-22"), LiturgicalCalendar.christTheKing(2026)) // https://missa.cbck.or.kr/DailyMissa/20261122, not yet compared
        assertEquals(date("2026-12-27"), LiturgicalCalendar.holyFamily(2026)) // https://missa.cbck.or.kr/DailyMissa/20261227, not yet compared
    }

    /** 성탄이 주일이면 성가정 축일은 12월 30일이다. */
    @Test
    fun holyFamilyIsDecember30WhenChristmasIsASunday() {
        // [derived] 팔일 안에 주일이 없다(design C1). CBCK 2022 대조 예정:
        // [cbck] 성가정 축일 — https://missa.cbck.or.kr/DailyMissa/20221230, not yet compared
        for (year in listOf(2022, 2033, 2039)) {
            // when
            val christmas = LocalDate(year, 12, 25)
            val holyFamily = LiturgicalCalendar.holyFamily(year)

            // then
            assertEquals(DayOfWeek.SUNDAY, christmas.dayOfWeek, "$year")
            assertEquals(LocalDate(year, 12, 30), holyFamily, "holyFamily($year)")
        }
    }

    /** 2027년 재의 수요일과 대림 1주일이 고정 기대값과 같은지 확인한다. */
    @Test
    fun matches2027Fixtures() {
        // when & then
        assertEquals(date("2027-02-10"), LiturgicalCalendar.ashWednesday(2027))
        assertEquals(date("2027-11-28"), LiturgicalCalendar.advent1(2027))
    }

    /** 2024~2027년 이동 축일이 엔진과 별개로 계산한 값과 같은지 확인한다. */
    @Test
    fun matchesDerivedValuesFor2024To2027() {
        // given: 엔진이 아니라 Oudin 부활 계산과 달력 산술로 따로 구한 기대값
        val expected = mapOf(
            2024 to listOf("2024-01-07", "2024-01-08", "2024-02-14", "2024-03-24", "2024-03-29", "2024-05-12", "2024-05-19", "2024-06-02", "2024-12-01"),
            2025 to listOf("2025-01-05", "2025-01-12", "2025-03-05", "2025-04-13", "2025-04-18", "2025-06-01", "2025-06-08", "2025-06-22", "2025-11-30"),
            2026 to listOf("2026-01-04", "2026-01-11", "2026-02-18", "2026-03-29", "2026-04-03", "2026-05-17", "2026-05-24", "2026-06-07", "2026-11-29"),
            2027 to listOf("2027-01-03", "2027-01-10", "2027-02-10", "2027-03-21", "2027-03-26", "2027-05-09", "2027-05-16", "2027-05-30", "2027-11-28"),
        )
        for ((year, dates) in expected) {
            // when
            val actual = movableFeasts(year)

            // then
            assertEquals(dates.map(::date), actual, "movable feasts of $year")
        }
    }

    /** 공현이 1월 7일이면 주님 세례 축일은 월요일인 1월 8일이다. */
    @Test
    fun baptismMovesToMondayWhenEpiphanyIsJanuary7() {
        // docs/04 §8-3: 2024년 공현 1/7 → 세례 1/8(월요일).
        // when & then
        assertEquals(date("2024-01-07"), LiturgicalCalendar.epiphany(2024))
        assertEquals(date("2024-01-08"), LiturgicalCalendar.baptism(2024))
        assertEquals(DayOfWeek.MONDAY, LiturgicalCalendar.baptism(2024).dayOfWeek)
    }

    /** 공현이 1월 8일이면 주님 세례 축일은 월요일인 1월 9일이다. */
    @Test
    fun baptismMovesToMondayWhenEpiphanyIsJanuary8() {
        // when & then
        assertEquals(date("2023-01-08"), LiturgicalCalendar.epiphany(2023))
        assertEquals(date("2023-01-09"), LiturgicalCalendar.baptism(2023))
    }

    /** 공현이 1월 2~6일이면 주님 세례 축일은 그다음 주일이다. */
    @Test
    fun baptismIsTheFollowingSundayWhenEpiphanyIsJanuary2To6() {
        // when & then
        assertEquals(date("2022-01-02"), LiturgicalCalendar.epiphany(2022))
        assertEquals(date("2022-01-09"), LiturgicalCalendar.baptism(2022))
        assertEquals(date("2030-01-06"), LiturgicalCalendar.epiphany(2030))
        assertEquals(date("2030-01-13"), LiturgicalCalendar.baptism(2030))
    }

    /** 지원하는 모든 해에서 이동 축일의 요일과 날짜 범위가 지켜지는지 확인한다. */
    @Test
    fun weekdaysAndWindowsHoldInEverySupportedYear() {
        for (year in LiturgicalCalendar.supportedYears) {
            // when & then
            val epiphany = LiturgicalCalendar.epiphany(year)
            assertEquals(DayOfWeek.SUNDAY, epiphany.dayOfWeek, "epiphany($year)")
            assertTrue(epiphany in LocalDate(year, 1, 2)..LocalDate(year, 1, 8), "epiphany($year) = $epiphany")

            val baptism = LiturgicalCalendar.baptism(year)
            val expectedGap = if (epiphany.day >= 7) 1 else 7
            assertEquals(expectedGap, epiphany.daysUntil(baptism), "baptism($year) = $baptism")

            val advent1 = LiturgicalCalendar.advent1(year)
            assertEquals(DayOfWeek.SUNDAY, advent1.dayOfWeek, "advent1($year)")
            assertTrue(advent1 in LocalDate(year, 11, 27)..LocalDate(year, 12, 3), "advent1($year) = $advent1")

            assertEquals(DayOfWeek.WEDNESDAY, LiturgicalCalendar.ashWednesday(year).dayOfWeek, "ashWednesday($year)")
            assertEquals(DayOfWeek.SUNDAY, LiturgicalCalendar.palmSunday(year).dayOfWeek, "palmSunday($year)")
            assertEquals(DayOfWeek.FRIDAY, LiturgicalCalendar.goodFriday(year).dayOfWeek, "goodFriday($year)")
            assertEquals(DayOfWeek.SUNDAY, LiturgicalCalendar.ascension(year).dayOfWeek, "ascension($year)")
            assertEquals(DayOfWeek.SUNDAY, LiturgicalCalendar.pentecost(year).dayOfWeek, "pentecost($year)")
            assertEquals(DayOfWeek.SUNDAY, LiturgicalCalendar.corpusChristi(year).dayOfWeek, "corpusChristi($year)")
            assertEquals(DayOfWeek.SUNDAY, LiturgicalCalendar.trinity(year).dayOfWeek, "trinity($year)")
            assertEquals(DayOfWeek.FRIDAY, LiturgicalCalendar.sacredHeart(year).dayOfWeek, "sacredHeart($year)")
            val christTheKing = LiturgicalCalendar.christTheKing(year)
            assertEquals(DayOfWeek.SUNDAY, christTheKing.dayOfWeek, "christTheKing($year)")
            assertTrue(christTheKing in LocalDate(year, 11, 20)..LocalDate(year, 11, 26), "christTheKing($year) = $christTheKing")
            val holyFamily = LiturgicalCalendar.holyFamily(year)
            if (LocalDate(year, 12, 25).dayOfWeek == DayOfWeek.SUNDAY) {
                assertEquals(LocalDate(year, 12, 30), holyFamily, "holyFamily($year)")
            } else {
                assertEquals(DayOfWeek.SUNDAY, holyFamily.dayOfWeek, "holyFamily($year)")
                assertTrue(holyFamily in LocalDate(year, 12, 26)..LocalDate(year, 12, 31), "holyFamily($year) = $holyFamily")
            }
        }
    }

    /** 지원하는 모든 해에서 부활 대축일 기준 날짜 간격이 지켜지는지 확인한다. */
    @Test
    fun easterOffsetsHoldInEverySupportedYear() {
        for (year in LiturgicalCalendar.supportedYears) {
            // when & then
            val easter = LiturgicalCalendar.easter(year)
            assertEquals(-46, easter.daysUntil(LiturgicalCalendar.ashWednesday(year)), "ashWednesday($year)")
            assertEquals(-7, easter.daysUntil(LiturgicalCalendar.palmSunday(year)), "palmSunday($year)")
            assertEquals(-2, easter.daysUntil(LiturgicalCalendar.goodFriday(year)), "goodFriday($year)")
            assertEquals(42, easter.daysUntil(LiturgicalCalendar.ascension(year)), "ascension($year)")
            assertEquals(49, easter.daysUntil(LiturgicalCalendar.pentecost(year)), "pentecost($year)")
            assertEquals(63, easter.daysUntil(LiturgicalCalendar.corpusChristi(year)), "corpusChristi($year)")
            assertEquals(56, easter.daysUntil(LiturgicalCalendar.trinity(year)), "trinity($year)")
            assertEquals(68, easter.daysUntil(LiturgicalCalendar.sacredHeart(year)), "sacredHeart($year)")
            assertEquals(-7, LiturgicalCalendar.advent1(year).daysUntil(LiturgicalCalendar.christTheKing(year)), "christTheKing($year)")
        }
    }

    private fun movableFeasts(year: Int): List<LocalDate> = with(LiturgicalCalendar) {
        listOf(
            epiphany(year), baptism(year), ashWednesday(year), palmSunday(year), goodFriday(year),
            ascension(year), pentecost(year), corpusChristi(year), advent1(year),
        )
    }
}
