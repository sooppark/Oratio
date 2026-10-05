package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.CelebrationId.ANNUNCIATION
import io.github.sooppark.oratio.core.liturgy.CelebrationId.IMMACULATE_CONCEPTION
import io.github.sooppark.oratio.core.liturgy.CelebrationId.JOSEPH
import io.github.sooppark.oratio.core.liturgy.CelebrationId.NATIVITY_OF_JOHN_THE_BAPTIST
import io.github.sooppark.oratio.core.liturgy.CelebrationId.PETER_AND_PAUL
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.GREEN
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.RED
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.VIOLET
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.WHITE
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Precedence and transfer (UNLY 59/60, UNLY 5 as amended; design §3). Tags:
 * - `[derived]` rule + date arithmetic, checked by hand;
 * - `[practice]` follows what Rome did in a past year (named);
 * - `[oracle] LitCal agrees (checked 2026-10-03)` — the General Roman Calendar result matches LitCal API 5.7 with
 *   Korean-style settings (Epiphany/Ascension/Corpus Christi on Sunday);
 * - `[provisional]` a rule chosen where no source was found (docs/07 §F) — Korean cases wait for CBCK.
 */
class PrecedenceTest {

    // ---- Annunciation (A1–A5) ----

    @Test
    fun annunciationInHolyWeekOrTheEasterOctaveMovesToMondayAfterEasterII() {
        // [derived] UNLY 60 + octave; [oracle] LitCal agrees (checked 2026-10-03)
        assertMoved(ANNUNCIATION, from = "2024-03-25", to = "2024-04-08") // A1 Holy Monday
        assertMoved(ANNUNCIATION, from = "2027-03-25", to = "2027-04-05") // A2 Holy Thursday
        assertMoved(ANNUNCIATION, from = "2032-03-25", to = "2032-04-05")
        assertMoved(ANNUNCIATION, from = "2029-03-25", to = "2029-04-09") // A3 Palm Sunday
        assertMoved(ANNUNCIATION, from = "2040-03-25", to = "2040-04-09")
        assertMoved(ANNUNCIATION, from = "2035-03-25", to = "2035-04-02") // A4 Easter Sunday
        assertMoved(ANNUNCIATION, from = "2008-03-25", to = "2008-03-31") // A4 Easter Tuesday — [practice] 2008
        assertEquals(LiturgicalRank.PRINCIPAL, day("2024-03-25").rank)
    }

    @Test
    fun annunciationOnALentSundayMovesToMonday() {
        // A5 [derived] UNLY 5 (amended); [oracle] LitCal agrees (checked 2026-10-03)
        assertMoved(ANNUNCIATION, from = "2057-03-25", to = "2057-03-26")
    }

    // ---- St Joseph (J1–J2) ----

    @Test
    fun josephOnALentSundayMovesToMonday() {
        // J1 [derived] UNLY 5 (amended); [oracle] LitCal agrees (checked 2026-10-03)
        for (year in listOf(2023, 2028, 2034)) assertMoved(JOSEPH, from = "$year-03-19", to = "$year-03-20")
    }

    @Test
    fun josephInHolyWeekMovesToTheSaturdayBeforePalmSunday() {
        // J2 [practice] 2008 (Holy Wednesday → 3/15); [oracle] LitCal agrees (checked 2026-10-03)
        assertMoved(JOSEPH, from = "2008-03-19", to = "2008-03-15")
        assertMoved(JOSEPH, from = "2035-03-19", to = "2035-03-17") // Holy Monday
        assertMoved(JOSEPH, from = "2062-03-19", to = "2062-03-18") // Palm Sunday
    }

    // ---- Immaculate Conception (I1) ----

    @Test
    fun immaculateConceptionOnAnAdventSundayMovesToMonday() {
        // I1 [derived] UNLY 5; docs/04 §7-9 (2024 → 12/9);
        // [cbck] 원죄 없이 잉태되신 복되신 동정 마리아 대축일 — https://missa.cbck.or.kr/DailyMissa/20241209, not yet compared
        for (year in listOf(2024, 2030, 2041)) {
            assertMoved(IMMACULATE_CONCEPTION, from = "$year-12-08", to = "$year-12-09")
            assertEquals(LiturgicalRank.PRINCIPAL, day("$year-12-08").rank, "$year-12-08 is Advent Sunday II")
            assertEquals(VIOLET, day("$year-12-08").color)
        }
    }

    // ---- John the Baptist, Peter and Paul vs movable solemnities (S1–S2) ----

    @Test
    fun johnTheBaptistYieldsToTheSacredHeartAndMovesToTheDayBefore() {
        // S1 [practice] CDW 2022 (6/23); tie-break T1: the Proper of Time wins at equal rank.
        // [oracle] LitCal agrees (checked 2026-10-03)
        for (year in listOf(2022, 2033)) {
            assertCelebration("$year-06-24", CelebrationId.SACRED_HEART)
            assertMoved(NATIVITY_OF_JOHN_THE_BAPTIST, from = "$year-06-24", to = "$year-06-23")
        }
    }

    @Test
    fun corpusChristiOnSundayAndSacredHeartPushJohnAndPeterAndPaulBack() {
        // S2 [derived] Korea-specific (Corpus Christi on Sunday) — no precedent; [provisional], docs/07 §F.
        // LitCal 5.7 (same Sunday settings) leaves John the Baptist unresolved ("ask the Dicastery") and moves Peter and
        // Paul to the following day 6/30; the engine breaks the distance tie toward the earlier day as in 2022 (checked 2026-10-03).
        for (year in listOf(2057, 2068)) {
            assertCelebration("$year-06-24", CelebrationId.CORPUS_CHRISTI)
            assertMoved(NATIVITY_OF_JOHN_THE_BAPTIST, from = "$year-06-24", to = "$year-06-23")
            assertCelebration("$year-06-29", CelebrationId.SACRED_HEART)
            assertMoved(PETER_AND_PAUL, from = "$year-06-29", to = "$year-06-28")
        }
    }

    // ---- Sundays (L1, L2, F1) ----

    @Test
    fun feastsOfTheLordReplaceOrdinarySundays() {
        // L1 [derived] UNLY 59 (5 beats 6); [oracle] LitCal agrees (checked 2026-10-03)
        val cases = mapOf(
            "2025-02-02" to CelebrationId.PRESENTATION_OF_THE_LORD, "2031-02-02" to CelebrationId.PRESENTATION_OF_THE_LORD,
            "2028-08-06" to CelebrationId.TRANSFIGURATION, "2034-08-06" to CelebrationId.TRANSFIGURATION,
            "2025-09-14" to CelebrationId.EXALTATION_OF_THE_HOLY_CROSS, "2031-09-14" to CelebrationId.EXALTATION_OF_THE_HOLY_CROSS,
            "2025-11-09" to CelebrationId.DEDICATION_OF_THE_LATERAN_BASILICA, "2031-11-09" to CelebrationId.DEDICATION_OF_THE_LATERAN_BASILICA,
        )
        for ((iso, id) in cases) {
            val d = day(iso)
            assertEquals(kotlinx.datetime.DayOfWeek.SUNDAY, d.date.dayOfWeek, iso)
            assertCelebration(iso, id)
            assertEquals(LiturgicalRank.FEAST_OF_THE_LORD, d.rank, iso)
            assertEquals(d.color, d.themeColor(), "$iso: the feast's colour owns the theme")
        }
        assertEquals(RED, day("2025-09-14").themeColor())
        assertEquals(WHITE, day("2025-11-09").themeColor())
    }

    @Test
    fun solemnitiesReplaceOrdinarySundays() {
        // L2 [derived]; [oracle] LitCal agrees for the General Roman cases (checked 2026-10-03)
        assertCelebration("2026-11-01", CelebrationId.ALL_SAINTS)
        assertCelebration("2026-09-20", CelebrationId.KOREAN_MARTYRS) // Korea: docs/04 §7-9
        assertCelebration("2027-08-15", CelebrationId.ASSUMPTION)
        assertCelebration("2025-06-29", PETER_AND_PAUL)
        assertCelebration("2029-06-24", NATIVITY_OF_JOHN_THE_BAPTIST)
        assertCelebration("2025-11-02", CelebrationId.ALL_SOULS)
        assertEquals(VIOLET, day("2025-11-02").color)
        assertEquals(LiturgicalRank.SOLEMNITY, day("2025-11-02").rank)
    }

    @Test
    fun feastsOnSundaysOfOrdinaryTimeAdventLentAndEasterAreOmitted() {
        // F1 [derived] UNLY 59; [oracle] LitCal agrees (checked 2026-10-03)
        assertCelebration("2026-02-22", null) // Chair of Peter on Lent I
        assertCelebration("2026-05-03", null) // Philip and James on Easter V
        assertCelebration("2026-10-18", null) // Luke on OT XXIX
        assertCelebration("2025-11-30", null) // Andrew on Advent I
        assertCelebration("2026-12-27", CelebrationId.HOLY_FAMILY) // John
        assertCelebration("2025-12-28", CelebrationId.HOLY_FAMILY) // Holy Innocents
        assertCelebration("2027-12-26", CelebrationId.HOLY_FAMILY) // Stephen
        for (iso in listOf("2026-02-22", "2026-05-03", "2026-10-18", "2025-11-30")) {
            assertEquals(emptyList(), day(iso).commemorations, iso)
        }
    }

    @Test
    fun markIsOmittedInTheEasterOctave() {
        // F2 [derived]; feasts are never transferred. [oracle] LitCal agrees (checked 2026-10-03)
        assertCelebration("2025-04-25", null)
        assertCelebration("2038-04-25", CelebrationId.EASTER)
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.MARK, 2025))
    }

    @Test
    fun aFeastOnALentWeekdayIsKeptAndOwnsTheTheme() {
        // F3 [derived]; [oracle] LitCal agrees (checked 2026-10-03)
        val d = day("2027-02-22")
        assertCelebration("2027-02-22", CelebrationId.CHAIR_OF_PETER)
        assertEquals(LiturgicalRank.FEAST, d.rank)
        assertEquals(WHITE, d.themeColor())
        assertEquals(VIOLET, d.seasonColor)
    }

    // ---- Memorials (M1–M6) ----

    @Test
    fun memorialsOnPrivilegedWeekdaysBecomeCommemorations() {
        // M1 [derived] UNLY 14; [oracle] LitCal agrees (commemoration, checked 2026-10-03)
        for ((iso, id) in mapOf("2026-02-23" to CelebrationId.POLYCARP, "2026-03-07" to CelebrationId.PERPETUA_AND_FELICITY)) {
            val d = day(iso)
            assertEquals(null, d.celebration, iso)
            assertEquals(listOf(id), d.commemorations.map { it.id }, iso)
            assertEquals(LiturgicalRank.PRIVILEGED_WEEKDAY, d.rank, iso)
            assertEquals(VIOLET, d.color, iso)
        }
    }

    @Test
    fun theDaysAfterAshWednesdayAreLentWeekdays() {
        // [derived] UNLY 16b, 59 (9): Thursday–Saturday after Ash Wednesday are Lent weekdays, so a memorial is only
        // commemorated. romcal agrees (privileged weekdays). LitCal 5.7 keeps the memorial on these three days
        // (e.g. 2023-02-23 Polycarp, 2025-03-07 Perpetua and Felicity) — a LitCal difference (checked 2026-10-03).
        for ((iso, id) in mapOf("2023-02-23" to CelebrationId.POLYCARP, "2025-03-07" to CelebrationId.PERPETUA_AND_FELICITY)) {
            assertEquals(null, day(iso).celebration, iso)
            assertEquals(listOf(id), day(iso).commemorations.map { it.id }, iso)
        }
    }

    @Test
    fun memorialsOnHigherDaysAreOmittedWithoutCommemoration() {
        // M2 [derived]; [oracle] LitCal agrees (checked 2026-10-03)
        assertCelebration("2027-02-10", CelebrationId.ASH_WEDNESDAY) // Scholastica
        assertCelebration("2026-04-07", null) // John Baptist de la Salle, Easter octave
        assertCelebration("2026-04-11", null) // Stanislaus, Easter octave
        assertCelebration("2033-04-11", null) // Stanislaus, Holy Monday
        assertCelebration("2026-07-26", null) // Joachim and Anne, Sunday
        assertCelebration("2022-01-02", CelebrationId.EPIPHANY) // Basil and Gregory
        assertCelebration("2028-01-02", CelebrationId.EPIPHANY)
        for (iso in listOf("2027-02-10", "2026-04-07", "2026-04-11", "2033-04-11", "2026-07-26", "2022-01-02", "2028-01-02")) {
            assertEquals(emptyList(), day(iso).commemorations, iso)
        }
    }

    @Test
    fun christmasWeekdaysKeepMemorials() {
        // M3 [derived] (Christmas weekdays from January 2 are level 13); [oracle] LitCal agrees (checked 2026-10-03)
        assertCelebration("2026-01-02", CelebrationId.BASIL_AND_GREGORY)
        assertEquals(LiturgicalRank.MEMORIAL, day("2026-01-02").rank)
    }

    @Test
    fun marianMemorialsOfTheProperOfTimeWinOverOtherMemorials() {
        // M4 [provisional] tie-breaks T1/T2 — CDW notification of 2018-03-24 (Mother of the Church prevails, and it names
        // the Immaculate Heart as the parallel case). The CDW notification Prot. 2671/98/L instead makes the Immaculate
        // Heart and the other memorial both optional, and LitCal follows it (checked 2026-10-03): docs/07 §F-3.
        assertCelebration("2026-06-13", CelebrationId.IMMACULATE_HEART) // Anthony of Padua
        assertCelebration("2025-06-28", CelebrationId.IMMACULATE_HEART) // Irenaeus
        assertCelebration("2027-06-05", CelebrationId.IMMACULATE_HEART) // Boniface
        assertCelebration("2028-06-05", CelebrationId.MARY_MOTHER_OF_THE_CHURCH) // Boniface — [oracle] LitCal agrees
        assertEquals(GREEN, day("2026-06-13").themeColor(), "a memorial keeps the season colour")
    }

    @Test
    fun motherOfTheChurchWinsOverTheKoreanMemorialOfMay29() {
        // M5 [derived] level 10 beats 11; Korean case — [cbck] 교회의 어머니 복되신 동정 마리아 기념일 —
        // https://missa.cbck.or.kr/DailyMissa/20230529, not yet compared
        assertCelebration("2023-05-29", CelebrationId.MARY_MOTHER_OF_THE_CHURCH)
        assertCelebration("2034-05-29", CelebrationId.MARY_MOTHER_OF_THE_CHURCH)
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.PAUL_YUN_JI_CHUNG_AND_COMPANIONS, 2023))
    }

    @Test
    fun lowerCelebrationsAreOmittedByHigherOnes() {
        // M6 [derived]; [oracle] LitCal agrees (checked 2026-10-03)
        assertCelebration("2028-06-24", NATIVITY_OF_JOHN_THE_BAPTIST) // Immaculate Heart omitted
        assertCelebration("2030-06-29", PETER_AND_PAUL)
        assertCelebration("2038-07-03", CelebrationId.THOMAS)
        assertCelebration("2035-05-14", CelebrationId.MATTHIAS) // Mother of the Church omitted
        assertCelebration("2021-06-11", CelebrationId.SACRED_HEART) // Barnabas omitted
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.IMMACULATE_HEART, 2028))
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.BARNABAS, 2021))
    }

    // ---- Korea (K1–K2) ----

    @Test
    fun may29IsKeptOnAnEasterWeekday() {
        // K1 [derived] (no Thursday Ascension in Korea) — [cbck] 복자 윤지충 바오로와 동료 순교자들 기념일 —
        // https://missa.cbck.or.kr/DailyMissa/20250529, not yet compared
        val d = day("2025-05-29")
        assertCelebration("2025-05-29", CelebrationId.PAUL_YUN_JI_CHUNG_AND_COMPANIONS)
        assertEquals(RED, d.color)
        assertEquals(WHITE, d.themeColor())
        assertEquals(LiturgicalRank.PROPER_MEMORIAL, d.rank)
    }

    @Test
    fun may29IsOmittedOnAscensionAndPentecost() {
        // K2 [derived]
        assertCelebration("2033-05-29", CelebrationId.ASCENSION)
        assertCelebration("2039-05-29", CelebrationId.PENTECOST)
    }

    // ---- Christmas, Trinity (C1, T1) ----

    @Test
    fun holyFamilyOnDecember30WhenChristmasIsASunday() {
        // C1 [derived] — [cbck] 성가정 축일 — https://missa.cbck.or.kr/DailyMissa/20221230, not yet compared
        for (year in listOf(2022, 2033, 2039)) assertCelebration("$year-12-30", CelebrationId.HOLY_FAMILY)
    }

    @Test
    fun trinityOmitsTheVisitation() {
        // T1 [derived]; [oracle] LitCal agrees (checked 2026-10-03)
        assertCelebration("2026-05-31", CelebrationId.TRINITY)
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.VISITATION, 2026))
    }

    // ---- Votive and devotional Masses (V1–V2) ----

    @Test
    fun lunarVotivesAreOfferedOnDaysBelowSolemnities() {
        // V1 [provisional] votives are offered on days of level >= 5 (GIRM 374 analogy); docs/07 §F.
        assertEquals(listOf(VotiveMassId.SEOLLAL), day("2023-01-22").votiveMasses.map { it.id }) // OT Sunday
        assertEquals(LiturgicalRank.SUNDAY, day("2023-01-22").rank)
        assertEquals(listOf(VotiveMassId.CHUSEOK), day("2023-09-29").votiveMasses.map { it.id }) // Archangels (feast)
        assertCelebration("2023-09-29", CelebrationId.ARCHANGELS)
        assertCelebration("2032-02-11", CelebrationId.ASH_WEDNESDAY) // 설 2032 is Ash Wednesday
        assertEquals(emptyList(), day("2032-02-11").votiveMasses, "no votive on Ash Wednesday")
    }

    @Test
    fun july5IsADevotionalMassAndNeverASolemnity() {
        // V2 docs/04 §7-9 (2019 CBCK decision) — [cbck] 한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 신심 미사 —
        // https://missa.cbck.or.kr/DailyMissa/20260705, not yet compared. Header on a Sunday: [provisional], docs/07 §F.
        for (iso in listOf("2026-07-05", "2037-07-05", "2027-07-05")) {
            val d = day(iso)
            assertEquals(null, d.celebration, iso)
            assertEquals(
                listOf(VotiveMass(VotiveMassId.ANDREW_KIM_TAEGON_DEVOTIONAL, VotiveKind.DEVOTIONAL, RED)),
                d.votiveMasses, iso,
            )
            assertEquals(GREEN, d.color, "$iso keeps the day's colour")
        }
        assertEquals(LiturgicalRank.SUNDAY, day("2026-07-05").rank)
        assertEquals(LiturgicalRank.WEEKDAY, day("2027-07-05").rank)
    }

    // ---- observedDate ----

    @Test
    fun observedDateFollowsTransfersAndOmissions() {
        assertEquals(date("2024-04-08"), LiturgicalCalendar.observedDate(ANNUNCIATION, 2024))
        assertEquals(date("2026-03-25"), LiturgicalCalendar.observedDate(ANNUNCIATION, 2026))
        assertEquals(date("2026-04-05"), LiturgicalCalendar.observedDate(CelebrationId.EASTER, 2026))
        assertEquals(date("2026-09-20"), LiturgicalCalendar.observedDate(CelebrationId.KOREAN_MARTYRS, 2026))
        assertEquals(date("2026-02-23"), LiturgicalCalendar.observedDate(CelebrationId.POLYCARP, 2026), "kept as a commemoration")
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.LUKE, 2026))
        assertTrue(runCatching { LiturgicalCalendar.observedDate(JOSEPH, 1582) }.isFailure)
    }

    private fun assertMoved(id: CelebrationId, from: String, to: String) {
        assertTrue(day(from).celebration?.id != id, "$id is not kept on $from")
        assertCelebration(to, id, transferredFrom = from)
        assertEquals(date(to), LiturgicalCalendar.observedDate(id, date(to).year), "observedDate($id)")
    }
}
