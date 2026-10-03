package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MovableFeastsTest {

    @Test
    fun matches2026CbckAnnouncement() {
        // docs/04 §8-1. Provenance (docs/04 §8-4): research ③ (2026-09-28), which cites
        // https://missa.cbck.or.kr/Liturgy/2026 and reports that every value matches the CBCK announcement.
        // No person has compared them yet; replace "not yet compared" with "compared YYYY-MM-DD" when done.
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

    @Test
    fun matches2026CbckAnnouncementForTheRestOfTheMovableFeasts() {
        // docs/04 §8-2 "2026 이동 축일 전체(CBCK 일치)" — research ③, https://missa.cbck.or.kr/Liturgy/2026, not yet compared
        assertEquals(date("2026-05-31"), LiturgicalCalendar.trinity(2026)) // https://missa.cbck.or.kr/DailyMissa/20260531, not yet compared
        assertEquals(date("2026-06-12"), LiturgicalCalendar.sacredHeart(2026)) // https://missa.cbck.or.kr/DailyMissa/20260612, not yet compared
        assertEquals(date("2026-11-22"), LiturgicalCalendar.christTheKing(2026)) // https://missa.cbck.or.kr/DailyMissa/20261122, not yet compared
        assertEquals(date("2026-12-27"), LiturgicalCalendar.holyFamily(2026)) // https://missa.cbck.or.kr/DailyMissa/20261227, not yet compared
    }

    @Test
    fun holyFamilyIsDecember30WhenChristmasIsASunday() {
        // [derived] no Sunday within the octave (design C1). CBCK 2022 to be compared:
        // [cbck] 성가정 축일 — https://missa.cbck.or.kr/DailyMissa/20221230, not yet compared
        for (year in listOf(2022, 2033, 2039)) {
            assertEquals(DayOfWeek.SUNDAY, LocalDate(year, 12, 25).dayOfWeek, "$year")
            assertEquals(LocalDate(year, 12, 30), LiturgicalCalendar.holyFamily(year), "holyFamily($year)")
        }
    }

    @Test
    fun matches2027Fixtures() {
        assertEquals(date("2027-02-10"), LiturgicalCalendar.ashWednesday(2027))
        assertEquals(date("2027-11-28"), LiturgicalCalendar.advent1(2027))
    }

    @Test
    fun matchesDerivedValuesFor2024To2027() {
        // Expected values derived independently (Oudin computus + calendar arithmetic), not from the engine.
        val expected = mapOf(
            2024 to listOf("2024-01-07", "2024-01-08", "2024-02-14", "2024-03-24", "2024-03-29", "2024-05-12", "2024-05-19", "2024-06-02", "2024-12-01"),
            2025 to listOf("2025-01-05", "2025-01-12", "2025-03-05", "2025-04-13", "2025-04-18", "2025-06-01", "2025-06-08", "2025-06-22", "2025-11-30"),
            2026 to listOf("2026-01-04", "2026-01-11", "2026-02-18", "2026-03-29", "2026-04-03", "2026-05-17", "2026-05-24", "2026-06-07", "2026-11-29"),
            2027 to listOf("2027-01-03", "2027-01-10", "2027-02-10", "2027-03-21", "2027-03-26", "2027-05-09", "2027-05-16", "2027-05-30", "2027-11-28"),
        )
        for ((year, dates) in expected) {
            assertEquals(dates.map(::date), movableFeasts(year), "movable feasts of $year")
        }
    }

    @Test
    fun baptismMovesToMondayWhenEpiphanyIsJanuary7() {
        // docs/04 §8-3: 2024 Epiphany 1/7 → Baptism 1/8 (Monday).
        assertEquals(date("2024-01-07"), LiturgicalCalendar.epiphany(2024))
        assertEquals(date("2024-01-08"), LiturgicalCalendar.baptism(2024))
        assertEquals(DayOfWeek.MONDAY, LiturgicalCalendar.baptism(2024).dayOfWeek)
    }

    @Test
    fun baptismMovesToMondayWhenEpiphanyIsJanuary8() {
        assertEquals(date("2023-01-08"), LiturgicalCalendar.epiphany(2023))
        assertEquals(date("2023-01-09"), LiturgicalCalendar.baptism(2023))
    }

    @Test
    fun baptismIsTheFollowingSundayWhenEpiphanyIsJanuary2To6() {
        assertEquals(date("2022-01-02"), LiturgicalCalendar.epiphany(2022))
        assertEquals(date("2022-01-09"), LiturgicalCalendar.baptism(2022))
        assertEquals(date("2030-01-06"), LiturgicalCalendar.epiphany(2030))
        assertEquals(date("2030-01-13"), LiturgicalCalendar.baptism(2030))
    }

    @Test
    fun weekdaysAndWindowsHoldInEverySupportedYear() {
        for (year in LiturgicalCalendar.supportedYears) {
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

    @Test
    fun easterOffsetsHoldInEverySupportedYear() {
        for (year in LiturgicalCalendar.supportedYears) {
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
