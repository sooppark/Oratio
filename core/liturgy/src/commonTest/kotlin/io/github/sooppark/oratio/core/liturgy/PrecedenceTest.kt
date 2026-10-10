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
 * 우선순위와 이동(UNLY 59/60, 수정된 UNLY 5, design §3). 태그는 다음과 같다.
 * - `[derived]` 규칙과 날짜 계산으로 손수 확인했다.
 * - `[practice]` 로마가 과거 어느 해에 한 대로 따른다(해를 밝힌다).
 * - `[oracle] LitCal agrees (checked 2026-10-03)` 보편 전례력 결과가 한국식 설정(공현·주님 승천·성체 성혈 대축일을 주일에 지냄)의
 *   LitCal API 5.7과 일치한다.
 * - `[provisional]` 근거를 찾지 못해 정한 임시 규칙이다(docs/07 §F). 한국 사례는 CBCK 확인을 기다린다.
 */
class PrecedenceTest {

    // ---- 성모 영보 (A1–A5) ----

    /** 성모 영보 대축일이 성주간이나 부활 팔일 안에 걸리면 부활 팔일 다음 월요일로 옮긴다. */
    @Test
    fun annunciationInHolyWeekOrTheEasterOctaveMovesToMondayAfterEasterII() {
        // [derived] UNLY 60 + 팔일; [oracle] LitCal agrees (checked 2026-10-03)
        // when & then
        assertMoved(ANNUNCIATION, from = "2024-03-25", to = "2024-04-08") // A1 성주간 월요일
        assertMoved(ANNUNCIATION, from = "2027-03-25", to = "2027-04-05") // A2 성목요일
        assertMoved(ANNUNCIATION, from = "2032-03-25", to = "2032-04-05")
        assertMoved(ANNUNCIATION, from = "2029-03-25", to = "2029-04-09") // A3 성지 주일
        assertMoved(ANNUNCIATION, from = "2040-03-25", to = "2040-04-09")
        assertMoved(ANNUNCIATION, from = "2035-03-25", to = "2035-04-02") // A4 부활 대축일
        assertMoved(ANNUNCIATION, from = "2008-03-25", to = "2008-03-31") // A4 부활 팔일 화요일 — [practice] 2008
        assertEquals(LiturgicalRank.PRINCIPAL, day("2024-03-25").rank)
    }

    /** 사순 주일과 겹친 성모 영보 대축일은 월요일로 옮긴다. */
    @Test
    fun annunciationOnALentSundayMovesToMonday() {
        // A5 [derived] UNLY 5(수정); [oracle] LitCal agrees (checked 2026-10-03)
        // when & then
        assertMoved(ANNUNCIATION, from = "2057-03-25", to = "2057-03-26")
    }

    // ---- 성 요셉 (J1–J2) ----

    /** 사순 주일과 겹친 성 요셉 대축일은 월요일로 옮긴다. */
    @Test
    fun josephOnALentSundayMovesToMonday() {
        // J1 [derived] UNLY 5(수정); [oracle] LitCal agrees (checked 2026-10-03)
        for (year in listOf(2023, 2028, 2034)) /* when & then */ assertMoved(JOSEPH, from = "$year-03-19", to = "$year-03-20")
    }

    /** 성주간에 걸린 성 요셉 대축일은 성지 주일 전 토요일로 옮긴다. */
    @Test
    fun josephInHolyWeekMovesToTheSaturdayBeforePalmSunday() {
        // J2 [practice] 2008(성주간 수요일 → 3/15); [oracle] LitCal agrees (checked 2026-10-03)
        // when & then
        assertMoved(JOSEPH, from = "2008-03-19", to = "2008-03-15")
        assertMoved(JOSEPH, from = "2035-03-19", to = "2035-03-17") // 성주간 월요일
        assertMoved(JOSEPH, from = "2062-03-19", to = "2062-03-18") // 성지 주일
    }

    // ---- 원죄 없이 잉태되신 동정 마리아 (I1) ----

    /** 대림 주일과 겹친 원죄 없이 잉태되신 동정 마리아 대축일은 월요일로 옮긴다. */
    @Test
    fun immaculateConceptionOnAnAdventSundayMovesToMonday() {
        // I1 [derived] UNLY 5; docs/04 §7-9(2024 → 12/9);
        // [cbck] 원죄 없이 잉태되신 복되신 동정 마리아 대축일 — https://missa.cbck.or.kr/DailyMissa/20241209, not yet compared
        for (year in listOf(2024, 2030, 2041)) {
            // when & then
            assertMoved(IMMACULATE_CONCEPTION, from = "$year-12-08", to = "$year-12-09")
            assertEquals(LiturgicalRank.PRINCIPAL, day("$year-12-08").rank, "$year-12-08 is Advent Sunday II")
            assertEquals(VIOLET, day("$year-12-08").color)
        }
    }

    // ---- 세례자 요한, 베드로와 바오로 대 이동 대축일 (S1–S2) ----

    /** 성 요한 세례자 탄생 대축일은 예수 성심 대축일에 양보해 하루 앞으로 옮긴다. */
    @Test
    fun johnTheBaptistYieldsToTheSacredHeartAndMovesToTheDayBefore() {
        // S1 [practice] CDW 2022(6/23); 동순위 판정 T1: 순위가 같으면 시간 전례가 이긴다.
        // [oracle] LitCal agrees (checked 2026-10-03)
        for (year in listOf(2022, 2033)) {
            // when & then
            assertCelebration("$year-06-24", CelebrationId.SACRED_HEART)
            assertMoved(NATIVITY_OF_JOHN_THE_BAPTIST, from = "$year-06-24", to = "$year-06-23")
        }
    }

    /** 주일의 성체 성혈 대축일과 예수 성심 대축일이 세례자 요한, 베드로와 바오로 대축일을 앞으로 민다. */
    @Test
    fun corpusChristiOnSundayAndSacredHeartPushJohnAndPeterAndPaulBack() {
        // S2 [derived] 한국 고유(성체 성혈 대축일을 주일에 지냄)라 선례가 없다. [provisional], docs/07 §F.
        // LitCal 5.7(같은 주일 설정)은 세례자 요한을 미해결로 두고("ask the Dicastery") 베드로와 바오로를 다음 날 6/30로 옮긴다.
        // 엔진은 2022년처럼 거리가 같으면 앞날로 정한다(checked 2026-10-03).
        for (year in listOf(2057, 2068)) {
            // when & then
            assertCelebration("$year-06-24", CelebrationId.CORPUS_CHRISTI)
            assertMoved(NATIVITY_OF_JOHN_THE_BAPTIST, from = "$year-06-24", to = "$year-06-23")
            assertCelebration("$year-06-29", CelebrationId.SACRED_HEART)
            assertMoved(PETER_AND_PAUL, from = "$year-06-29", to = "$year-06-28")
        }
    }

    // ---- 주일 (L1, L2, F1) ----

    /** 주님 축일은 연중 주일을 대체한다. */
    @Test
    fun feastsOfTheLordReplaceOrdinarySundays() {
        // L1 [derived] UNLY 59(5가 6을 이긴다); [oracle] LitCal agrees (checked 2026-10-03)
        // given
        val cases = mapOf(
            "2025-02-02" to CelebrationId.PRESENTATION_OF_THE_LORD, "2031-02-02" to CelebrationId.PRESENTATION_OF_THE_LORD,
            "2028-08-06" to CelebrationId.TRANSFIGURATION, "2034-08-06" to CelebrationId.TRANSFIGURATION,
            "2025-09-14" to CelebrationId.EXALTATION_OF_THE_HOLY_CROSS, "2031-09-14" to CelebrationId.EXALTATION_OF_THE_HOLY_CROSS,
            "2025-11-09" to CelebrationId.DEDICATION_OF_THE_LATERAN_BASILICA, "2031-11-09" to CelebrationId.DEDICATION_OF_THE_LATERAN_BASILICA,
        )
        for ((iso, id) in cases) {
            // when
            val d = day(iso)

            // then
            assertEquals(kotlinx.datetime.DayOfWeek.SUNDAY, d.date.dayOfWeek, iso)
            assertCelebration(iso, id)
            assertEquals(LiturgicalRank.FEAST_OF_THE_LORD, d.rank, iso)
            assertEquals(d.color, d.themeColor(), "$iso: the feast's colour owns the theme")
        }
        // when & then
        assertEquals(RED, day("2025-09-14").themeColor())
        assertEquals(WHITE, day("2025-11-09").themeColor())
    }

    /** 대축일은 연중 주일을 대체한다. */
    @Test
    fun solemnitiesReplaceOrdinarySundays() {
        // L2 [derived]; [oracle] 보편 전례력 사례는 LitCal과 일치한다(checked 2026-10-03)
        // when & then
        assertCelebration("2026-11-01", CelebrationId.ALL_SAINTS)
        assertCelebration("2026-09-20", CelebrationId.KOREAN_MARTYRS) // 한국: docs/04 §7-9
        assertCelebration("2027-08-15", CelebrationId.ASSUMPTION)
        assertCelebration("2025-06-29", PETER_AND_PAUL)
        assertCelebration("2029-06-24", NATIVITY_OF_JOHN_THE_BAPTIST)
        assertCelebration("2025-11-02", CelebrationId.ALL_SOULS)
        assertEquals(VIOLET, day("2025-11-02").color)
        assertEquals(LiturgicalRank.SOLEMNITY, day("2025-11-02").rank)
    }

    /** 연중·대림·사순·부활 시기 주일에 걸린 축일은 생략한다. */
    @Test
    fun feastsOnSundaysOfOrdinaryTimeAdventLentAndEasterAreOmitted() {
        // F1 [derived] UNLY 59; [oracle] LitCal agrees (checked 2026-10-03)
        // when & then
        assertCelebration("2026-02-22", null) // 사순 제1주일에 베드로 사도좌
        assertCelebration("2026-05-03", null) // 부활 제5주일에 필립보와 야고보
        assertCelebration("2026-10-18", null) // 연중 제29주일에 루카
        assertCelebration("2025-11-30", null) // 대림 제1주일에 안드레아
        assertCelebration("2026-12-27", CelebrationId.HOLY_FAMILY) // 요한
        assertCelebration("2025-12-28", CelebrationId.HOLY_FAMILY) // 거룩한 아기 순교자
        assertCelebration("2027-12-26", CelebrationId.HOLY_FAMILY) // 스테파노
        for (iso in listOf("2026-02-22", "2026-05-03", "2026-10-18", "2025-11-30")) {
            assertEquals(emptyList(), day(iso).commemorations, iso)
        }
    }

    /** 마르코 축일은 부활 팔일 안이면 생략하고 옮기지 않는다. */
    @Test
    fun markIsOmittedInTheEasterOctave() {
        // F2 [derived]; 축일은 옮기지 않는다. [oracle] LitCal agrees (checked 2026-10-03)
        // when & then
        assertCelebration("2025-04-25", null)
        assertCelebration("2038-04-25", CelebrationId.EASTER)
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.MARK, 2025))
    }

    /** 사순 평일의 축일은 지키며 테마 색을 가진다. */
    @Test
    fun aFeastOnALentWeekdayIsKeptAndOwnsTheTheme() {
        // F3 [derived]; [oracle] LitCal agrees (checked 2026-10-03)
        // when
        val d = day("2027-02-22")

        // then
        assertCelebration("2027-02-22", CelebrationId.CHAIR_OF_PETER)
        assertEquals(LiturgicalRank.FEAST, d.rank)
        assertEquals(WHITE, d.themeColor())
        assertEquals(VIOLET, d.seasonColor)
    }

    // ---- 기념일 (M1–M6) ----

    /** 우선 평일에 걸린 기념일은 기념(commemoration)으로만 남는다. */
    @Test
    fun memorialsOnPrivilegedWeekdaysBecomeCommemorations() {
        // M1 [derived] UNLY 14; [oracle] LitCal agrees (commemoration, checked 2026-10-03)
        for ((iso, id) in mapOf("2026-02-23" to CelebrationId.POLYCARP, "2026-03-07" to CelebrationId.PERPETUA_AND_FELICITY)) {
            // when
            val d = day(iso)

            // then
            assertEquals(null, d.celebration, iso)
            assertEquals(listOf(id), d.commemorations.map { it.id }, iso)
            assertEquals(LiturgicalRank.PRIVILEGED_WEEKDAY, d.rank, iso)
            assertEquals(VIOLET, d.color, iso)
        }
    }

    /** 재의 수요일 다음 목·금·토요일은 사순 평일이다. */
    @Test
    fun theDaysAfterAshWednesdayAreLentWeekdays() {
        // [derived] UNLY 16b, 59 (9): 재의 수요일 다음 목~토요일은 사순 평일이므로 기념일은 기념으로만 남는다.
        // romcal도 같다(우선 평일). LitCal 5.7은 이 사흘에도 기념일을 지낸다
        // (예: 2023-02-23 폴리카르포, 2025-03-07 페르페투아와 펠리치타) — LitCal과 다른 점이다(checked 2026-10-03).
        for ((iso, id) in mapOf("2023-02-23" to CelebrationId.POLYCARP, "2025-03-07" to CelebrationId.PERPETUA_AND_FELICITY)) {
            // when & then
            assertEquals(null, day(iso).celebration, iso)
            assertEquals(listOf(id), day(iso).commemorations.map { it.id }, iso)
        }
    }

    /** 더 높은 날에 걸린 기념일은 기념 없이 생략한다. */
    @Test
    fun memorialsOnHigherDaysAreOmittedWithoutCommemoration() {
        // M2 [derived]; [oracle] LitCal agrees (checked 2026-10-03)
        // when & then
        assertCelebration("2027-02-10", CelebrationId.ASH_WEDNESDAY) // 스콜라스티카
        assertCelebration("2026-04-07", null) // 요한 밥티스타 드 라 살, 부활 팔일
        assertCelebration("2026-04-11", null) // 스타니슬라오, 부활 팔일
        assertCelebration("2033-04-11", null) // 스타니슬라오, 성주간 월요일
        assertCelebration("2026-07-26", null) // 요아킴과 안나, 주일
        assertCelebration("2022-01-02", CelebrationId.EPIPHANY) // 바실리오와 그레고리오
        assertCelebration("2028-01-02", CelebrationId.EPIPHANY)
        for (iso in listOf("2027-02-10", "2026-04-07", "2026-04-11", "2033-04-11", "2026-07-26", "2022-01-02", "2028-01-02")) {
            assertEquals(emptyList(), day(iso).commemorations, iso)
        }
    }

    /** 성탄 평일은 기념일을 지킨다. */
    @Test
    fun christmasWeekdaysKeepMemorials() {
        // M3 [derived] (1월 2일부터의 성탄 평일은 순위 13이다); [oracle] LitCal agrees (checked 2026-10-03)
        // when & then
        assertCelebration("2026-01-02", CelebrationId.BASIL_AND_GREGORY)
        assertEquals(LiturgicalRank.MEMORIAL, day("2026-01-02").rank)
    }

    /** 시간 전례의 성모 기념일은 다른 기념일보다 우선한다. */
    @Test
    fun marianMemorialsOfTheProperOfTimeWinOverOtherMemorials() {
        // M4 [provisional] 동순위 판정 T1/T2 — CDW 2018-03-24 통지(교회의 어머니가 우선하며, 같은 경우로
        // 성모 성심을 든다). CDW 통지 Prot. 2671/98/L은 반대로 성모 성심과 다른 기념일을 둘 다 선택으로 두고,
        // LitCal이 이를 따른다(checked 2026-10-03): docs/07 §F-3.
        // when & then
        assertCelebration("2026-06-13", CelebrationId.IMMACULATE_HEART) // 파도바의 안토니오
        assertCelebration("2025-06-28", CelebrationId.IMMACULATE_HEART) // 이레네오
        assertCelebration("2027-06-05", CelebrationId.IMMACULATE_HEART) // 보니파시오
        assertCelebration("2028-06-05", CelebrationId.MARY_MOTHER_OF_THE_CHURCH) // 보니파시오 — [oracle] LitCal agrees
        assertEquals(GREEN, day("2026-06-13").themeColor(), "a memorial keeps the season colour")
    }

    /** 교회의 어머니 기념일은 5월 29일 한국 기념일보다 우선한다. */
    @Test
    fun motherOfTheChurchWinsOverTheKoreanMemorialOfMay29() {
        // M5 [derived] 순위 10이 11을 이긴다. 한국 사례 — [cbck] 교회의 어머니 복되신 동정 마리아 기념일 —
        // https://missa.cbck.or.kr/DailyMissa/20230529, not yet compared
        // when & then
        assertCelebration("2023-05-29", CelebrationId.MARY_MOTHER_OF_THE_CHURCH)
        assertCelebration("2034-05-29", CelebrationId.MARY_MOTHER_OF_THE_CHURCH)
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.PAUL_YUN_JI_CHUNG_AND_COMPANIONS, 2023))
    }

    /** 낮은 전례일은 높은 전례일에 밀려 생략한다. */
    @Test
    fun lowerCelebrationsAreOmittedByHigherOnes() {
        // M6 [derived]; [oracle] LitCal agrees (checked 2026-10-03)
        // when & then
        assertCelebration("2028-06-24", NATIVITY_OF_JOHN_THE_BAPTIST) // 성모 성심 생략
        assertCelebration("2030-06-29", PETER_AND_PAUL)
        assertCelebration("2038-07-03", CelebrationId.THOMAS)
        assertCelebration("2035-05-14", CelebrationId.MATTHIAS) // 교회의 어머니 생략
        assertCelebration("2021-06-11", CelebrationId.SACRED_HEART) // 바르나바 생략
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.IMMACULATE_HEART, 2028))
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.BARNABAS, 2021))
    }

    // ---- 한국 (K1–K2) ----

    /** 5월 29일은 부활 시기 평일이면 지킨다. */
    @Test
    fun may29IsKeptOnAnEasterWeekday() {
        // K1 [derived] (한국은 주님 승천을 목요일에 지내지 않는다) — [cbck] 복자 윤지충 바오로와 동료 순교자들 기념일 —
        // https://missa.cbck.or.kr/DailyMissa/20250529, not yet compared
        // when
        val d = day("2025-05-29")

        // then
        assertCelebration("2025-05-29", CelebrationId.PAUL_YUN_JI_CHUNG_AND_COMPANIONS)
        assertEquals(RED, d.color)
        assertEquals(WHITE, d.themeColor())
        assertEquals(LiturgicalRank.PROPER_MEMORIAL, d.rank)
    }

    /** 5월 29일은 주님 승천 대축일과 성령 강림 대축일이면 생략한다. */
    @Test
    fun may29IsOmittedOnAscensionAndPentecost() {
        // K2 [derived]
        // when & then
        assertCelebration("2033-05-29", CelebrationId.ASCENSION)
        assertCelebration("2039-05-29", CelebrationId.PENTECOST)
    }

    // ---- 성탄, 삼위일체 (C1, T1) ----

    /** 성탄이 주일이면 성가정 축일은 12월 30일이다. */
    @Test
    fun holyFamilyOnDecember30WhenChristmasIsASunday() {
        // C1 [derived] — [cbck] 성가정 축일 — https://missa.cbck.or.kr/DailyMissa/20221230, not yet compared
        for (year in listOf(2022, 2033, 2039)) /* when & then */ assertCelebration("$year-12-30", CelebrationId.HOLY_FAMILY)
    }

    /** 지극히 거룩하신 삼위일체 대축일이 있는 해는 성모 방문 축일을 생략한다. */
    @Test
    fun trinityOmitsTheVisitation() {
        // T1 [derived]; [oracle] LitCal agrees (checked 2026-10-03)
        // when & then
        assertCelebration("2026-05-31", CelebrationId.TRINITY)
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.VISITATION, 2026))
    }

    // ---- 기원 미사와 신심 미사 (V1–V2) ----

    /** 설·한가위 기원 미사는 대축일보다 낮은 날에 제시한다. */
    @Test
    fun lunarVotivesAreOfferedOnDaysBelowSolemnities() {
        // V1 [provisional] 기원 미사는 순위 수치가 5 이상인 날에 제시한다(GIRM 374 유추). docs/07 §F.
        // when & then
        assertEquals(listOf(VotiveMassId.SEOLLAL), day("2023-01-22").votiveMasses.map { it.id }) // 연중 주일
        assertEquals(LiturgicalRank.SUNDAY, day("2023-01-22").rank)
        assertEquals(listOf(VotiveMassId.CHUSEOK), day("2023-09-29").votiveMasses.map { it.id }) // 대천사 축일
        assertCelebration("2023-09-29", CelebrationId.ARCHANGELS)
        assertCelebration("2032-02-11", CelebrationId.ASH_WEDNESDAY) // 2032년 설이 재의 수요일이다
        assertEquals(emptyList(), day("2032-02-11").votiveMasses, "no votive on Ash Wednesday")
    }

    /** 7월 5일은 신심 미사이며 대축일이 아니다. */
    @Test
    fun july5IsADevotionalMassAndNeverASolemnity() {
        // V2 docs/04 §7-9(2019 CBCK 결정) — [cbck] 한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 신심 미사 —
        // https://missa.cbck.or.kr/DailyMissa/20260705, not yet compared. 주일의 머리글: [provisional], docs/07 §F.
        for (iso in listOf("2026-07-05", "2037-07-05", "2027-07-05")) {
            // when
            val d = day(iso)

            // then
            assertEquals(null, d.celebration, iso)
            assertEquals(
                listOf(VotiveMass(VotiveMassId.ANDREW_KIM_TAEGON_DEVOTIONAL, VotiveKind.DEVOTIONAL, RED)),
                d.votiveMasses, iso,
            )
            assertEquals(GREEN, d.color, "$iso keeps the day's colour")
        }
        // when & then
        assertEquals(LiturgicalRank.SUNDAY, day("2026-07-05").rank)
        assertEquals(LiturgicalRank.WEEKDAY, day("2027-07-05").rank)
    }

    // ---- observedDate ----

    /** observedDate가 이동과 생략을 반영하는지 확인한다. */
    @Test
    fun observedDateFollowsTransfersAndOmissions() {
        // when & then
        assertEquals(date("2024-04-08"), LiturgicalCalendar.observedDate(ANNUNCIATION, 2024))
        assertEquals(date("2026-03-25"), LiturgicalCalendar.observedDate(ANNUNCIATION, 2026))
        assertEquals(date("2026-04-05"), LiturgicalCalendar.observedDate(CelebrationId.EASTER, 2026))
        assertEquals(date("2026-09-20"), LiturgicalCalendar.observedDate(CelebrationId.KOREAN_MARTYRS, 2026))
        assertEquals(date("2026-02-23"), LiturgicalCalendar.observedDate(CelebrationId.POLYCARP, 2026), "kept as a commemoration")
        assertEquals(null, LiturgicalCalendar.observedDate(CelebrationId.LUKE, 2026))
        assertTrue(runCatching { LiturgicalCalendar.observedDate(JOSEPH, 1582) }.isFailure)
    }

    /** [id]가 [from]에서는 지키지 않고 [to]로 옮겨 지내는지 확인한다. */
    private fun assertMoved(id: CelebrationId, from: String, to: String) {
        assertTrue(day(from).celebration?.id != id, "$id is not kept on $from")
        assertCelebration(to, id, transferredFrom = from)
        assertEquals(date(to), LiturgicalCalendar.observedDate(id, date(to).year), "observedDate($id)")
    }
}
