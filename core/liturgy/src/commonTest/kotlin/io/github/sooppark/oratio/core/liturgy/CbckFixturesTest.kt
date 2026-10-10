package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.CelebrationId.*
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.GREEN
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.RED
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.VIOLET
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.WHITE
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 정답이 CBCK 매일미사인 사례들(docs/04 §8-2, §8-4; 설계 §8.2). 기대값은 규칙과 조사 ③에서 구했고, 아직 사람이 해당
 * 쪽과 대조하지 않았다. 각 사례에는 사람이 읽고 대조할 쪽을 적어 두었다(긁어 오지 않는다, docs/04 §8-4).
 * 대조를 마치면 "not yet compared"를 "compared YYYY-MM-DD"로 바꾼다.
 */
class CbckFixturesTest {

    /** 한국 고유 전례일(2026년과 2024년 12/9 이동)을 확인한다. */
    @Test
    fun koreanProperDays2026() {
        // when & then
        // [cbck] 성 김대건 안드레아 사제와 성 정하상 바오로와 동료 순교자들 대축일 — https://missa.cbck.or.kr/DailyMissa/20260920, not yet compared
        expect("2026-09-20", KOREAN_MARTYRS, LiturgicalRank.PROPER_SOLEMNITY, RED, theme = RED)
        // [cbck] 복자 윤지충 바오로와 동료 순교자들 기념일 — https://missa.cbck.or.kr/DailyMissa/20260529, not yet compared
        expect("2026-05-29", PAUL_YUN_JI_CHUNG_AND_COMPANIONS, LiturgicalRank.PROPER_MEMORIAL, RED, theme = GREEN)
        // [cbck] 한국 교회의 수호자, 원죄 없이 잉태되신 복되신 동정 마리아 대축일 — https://missa.cbck.or.kr/DailyMissa/20261208, not yet compared
        expect("2026-12-08", IMMACULATE_CONCEPTION, LiturgicalRank.SOLEMNITY, WHITE, theme = WHITE)
        // [cbck] 2024 대림 제2주일과 겹쳐 12/9로 — https://missa.cbck.or.kr/DailyMissa/20241209, not yet compared
        expect("2024-12-09", IMMACULATE_CONCEPTION, LiturgicalRank.SOLEMNITY, WHITE, theme = WHITE, transferredFrom = "2024-12-08")
    }

    /** 설·한가위 기원 미사와 성 김대건 신심 미사를 확인한다. */
    @Test
    fun votiveAndDevotionalMasses2026() {
        // when & then
        // [cbck] 설 [백] (기원 미사) — https://missa.cbck.or.kr/DailyMissa/20260217, not yet compared
        assertEquals(listOf(VotiveMass(VotiveMassId.SEOLLAL, VotiveKind.OPTIONAL_VOTIVE, WHITE)), day("2026-02-17").votiveMasses)
        // [cbck] 한가위 [백] (수확 감사 미사) — https://missa.cbck.or.kr/DailyMissa/20260925, not yet compared
        assertEquals(listOf(VotiveMass(VotiveMassId.CHUSEOK, VotiveKind.OPTIONAL_VOTIVE, WHITE)), day("2026-09-25").votiveMasses)
        // [cbck] 한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 신심 미사 [홍] (대축일 아님) —
        // https://missa.cbck.or.kr/DailyMissa/20260705, not yet compared
        expect("2026-07-05", null, LiturgicalRank.SUNDAY, GREEN, theme = GREEN)
        assertEquals(listOf(VotiveMass(VotiveMassId.ANDREW_KIM_TAEGON_DEVOTIONAL, VotiveKind.DEVOTIONAL, RED)), day("2026-07-05").votiveMasses)
    }

    /** 이동 대축일·축일(삼위일체, 성체 성혈, 성심, 그리스도왕, 성가정, 공현, 세례, 모든 성인, 위령의 날)을 확인한다. */
    @Test
    fun movableSolemnitiesAndFeasts2026() {
        // when & then
        // [cbck] 지극히 거룩하신 삼위일체 대축일 — https://missa.cbck.or.kr/DailyMissa/20260531, not yet compared (방문 축일 생략)
        expect("2026-05-31", TRINITY, LiturgicalRank.SOLEMNITY, WHITE, theme = WHITE)
        // [cbck] 지극히 거룩하신 그리스도의 성체 성혈 대축일 — https://missa.cbck.or.kr/DailyMissa/20260607, not yet compared
        expect("2026-06-07", CORPUS_CHRISTI, LiturgicalRank.SOLEMNITY, WHITE, theme = WHITE)
        // [cbck] 지극히 거룩하신 예수 성심 대축일 — https://missa.cbck.or.kr/DailyMissa/20260612, not yet compared
        expect("2026-06-12", SACRED_HEART, LiturgicalRank.SOLEMNITY, WHITE, theme = WHITE)
        // [cbck] 그리스도왕 대축일 — https://missa.cbck.or.kr/DailyMissa/20261122, not yet compared
        expect("2026-11-22", CHRIST_THE_KING, LiturgicalRank.SOLEMNITY, WHITE, theme = WHITE)
        // [cbck] 성가정 축일 (성 요한 사도 생략) — https://missa.cbck.or.kr/DailyMissa/20261227, not yet compared
        expect("2026-12-27", HOLY_FAMILY, LiturgicalRank.FEAST_OF_THE_LORD, WHITE, theme = WHITE)
        // [cbck] 주님 공현 대축일 — https://missa.cbck.or.kr/DailyMissa/20260104, not yet compared
        expect("2026-01-04", EPIPHANY, LiturgicalRank.PRINCIPAL, WHITE, theme = WHITE)
        // [cbck] 주님 세례 축일 — https://missa.cbck.or.kr/DailyMissa/20260111, not yet compared
        expect("2026-01-11", BAPTISM_OF_THE_LORD, LiturgicalRank.FEAST_OF_THE_LORD, WHITE, theme = WHITE)
        // [cbck] 모든 성인 대축일 (주일) — https://missa.cbck.or.kr/DailyMissa/20261101, not yet compared
        expect("2026-11-01", ALL_SAINTS, LiturgicalRank.SOLEMNITY, WHITE, theme = WHITE)
        // [cbck] 위령의 날 — https://missa.cbck.or.kr/DailyMissa/20261102, not yet compared (테마 자색: docs/07 §F)
        expect("2026-11-02", ALL_SOULS, LiturgicalRank.SOLEMNITY, VIOLET, theme = VIOLET)
    }

    /** 평일과 생략되는 축일(기념 병기, 우선순위로 밀린 기념일)을 확인한다. */
    @Test
    fun weekdaysAndOmissions2026() {
        // when & then
        // [cbck] 연중 제8주간 목요일 (영원한 대사제 축일 없음) — https://missa.cbck.or.kr/DailyMissa/20260528, not yet compared
        expect("2026-05-28", null, LiturgicalRank.WEEKDAY, GREEN, theme = GREEN)
        assertEquals(8, day("2026-05-28").week)
        // [cbck] 교회의 어머니 복되신 동정 마리아 기념일 — https://missa.cbck.or.kr/DailyMissa/20260525, not yet compared
        expect("2026-05-25", MARY_MOTHER_OF_THE_CHURCH, LiturgicalRank.MEMORIAL, WHITE, theme = GREEN)
        // [cbck] 사순 제1주일 (성 베드로 사도좌 축일 생략) — https://missa.cbck.or.kr/DailyMissa/20260222, not yet compared
        expect("2026-02-22", null, LiturgicalRank.PRINCIPAL, VIOLET, theme = VIOLET)
        // [cbck] 사순 제1주간 월요일 (성 폴리카르포 기념) — https://missa.cbck.or.kr/DailyMissa/20260223, not yet compared
        expect("2026-02-23", null, LiturgicalRank.PRIVILEGED_WEEKDAY, VIOLET, theme = VIOLET, commemorated = listOf(POLYCARP))
        // [cbck] 사순 제2주간 토요일 (성녀 페르페투아와 성녀 펠리치타 기념) — https://missa.cbck.or.kr/DailyMissa/20260307, not yet compared
        expect("2026-03-07", null, LiturgicalRank.PRIVILEGED_WEEKDAY, VIOLET, theme = VIOLET, commemorated = listOf(PERPETUA_AND_FELICITY))
        // [cbck] 부활 팔일 축제 화요일 — https://missa.cbck.or.kr/DailyMissa/20260407, not yet compared
        expect("2026-04-07", null, LiturgicalRank.PRINCIPAL, WHITE, theme = WHITE)
        // [cbck] 부활 팔일 축제 토요일 — https://missa.cbck.or.kr/DailyMissa/20260411, not yet compared
        expect("2026-04-11", null, LiturgicalRank.PRINCIPAL, WHITE, theme = WHITE)
        // [cbck] 부활 제5주일 (성 필립보와 성 야고보 사도 축일 생략) — https://missa.cbck.or.kr/DailyMissa/20260503, not yet compared
        expect("2026-05-03", null, LiturgicalRank.PRINCIPAL, WHITE, theme = WHITE)
        // [cbck] 원죄 없으신 성모 성심 기념일 (파도바의 성 안토니오 기념일과 겹침) — https://missa.cbck.or.kr/DailyMissa/20260613, not yet compared
        expect("2026-06-13", IMMACULATE_HEART, LiturgicalRank.MEMORIAL, WHITE, theme = GREEN)
        // [cbck] 연중 제17주일 (성 요아킴과 성녀 안나 기념일 생략) — https://missa.cbck.or.kr/DailyMissa/20260726, not yet compared
        expect("2026-07-26", null, LiturgicalRank.SUNDAY, GREEN, theme = GREEN)
        // [cbck] 연중 제29주일 (성 루카 복음사가 축일 생략) — https://missa.cbck.or.kr/DailyMissa/20261018, not yet compared
        expect("2026-10-18", null, LiturgicalRank.SUNDAY, GREEN, theme = GREEN)
        // [cbck] 성 대 바실리오와 나지안조의 성 그레고리오 주교 학자 기념일 — https://missa.cbck.or.kr/DailyMissa/20260102, not yet compared
        expect("2026-01-02", BASIL_AND_GREGORY, LiturgicalRank.MEMORIAL, WHITE, theme = WHITE)
    }

    /** 지난 해(2022–2025)의 이동·생략 사례를 확인한다. */
    @Test
    fun pastYears() {
        // when & then
        // [cbck] 성가정 축일 (성탄이 주일인 해) — https://missa.cbck.or.kr/DailyMissa/20221230, not yet compared
        expect("2022-12-30", HOLY_FAMILY, LiturgicalRank.FEAST_OF_THE_LORD, WHITE, theme = WHITE)
        // [cbck] 교회의 어머니 복되신 동정 마리아 기념일 (5/29와 겹침) — https://missa.cbck.or.kr/DailyMissa/20230529, not yet compared
        expect("2023-05-29", MARY_MOTHER_OF_THE_CHURCH, LiturgicalRank.MEMORIAL, WHITE, theme = GREEN)
        // [cbck] 주님 탄생 예고 대축일 (3/25 성주간 월요일에서 이동) — https://missa.cbck.or.kr/DailyMissa/20240408, not yet compared
        expect("2024-04-08", ANNUNCIATION, LiturgicalRank.SOLEMNITY, WHITE, theme = WHITE, transferredFrom = "2024-03-25")
        // [cbck] 부활 팔일 축제 금요일 (성 마르코 축일 생략) — https://missa.cbck.or.kr/DailyMissa/20250425, not yet compared
        expect("2025-04-25", null, LiturgicalRank.PRINCIPAL, WHITE, theme = WHITE)
        // [cbck] 복자 윤지충 바오로와 동료 순교자들 기념일 (부활 제6주간 목요일) — https://missa.cbck.or.kr/DailyMissa/20250529, not yet compared
        expect("2025-05-29", PAUL_YUN_JI_CHUNG_AND_COMPANIONS, LiturgicalRank.PROPER_MEMORIAL, RED, theme = WHITE)
        // [cbck] 라테라노 대성전 봉헌 축일 (주일) — https://missa.cbck.or.kr/DailyMissa/20251109, not yet compared
        expect("2025-11-09", DEDICATION_OF_THE_LATERAN_BASILICA, LiturgicalRank.FEAST_OF_THE_LORD, WHITE, theme = WHITE)
        // [cbck] 대림 제1주일 (성 안드레아 사도 축일 생략) — https://missa.cbck.or.kr/DailyMissa/20251130, not yet compared
        expect("2025-11-30", null, LiturgicalRank.PRINCIPAL, VIOLET, theme = VIOLET)
    }

    private fun expect(
        iso: String,
        celebration: CelebrationId?,
        rank: LiturgicalRank,
        color: LiturgicalColor,
        theme: LiturgicalColor,
        transferredFrom: String? = null,
        commemorated: List<CelebrationId> = emptyList(),
    ) {
        // when
        val d = day(iso)

        // then
        assertCelebration(iso, celebration, transferredFrom)
        assertEquals(rank, d.rank, "rank on $iso")
        assertEquals(color, d.color, "color on $iso")
        assertEquals(theme, d.themeColor(), "theme on $iso")
        assertEquals(commemorated, d.commemorations.map { it.id }, "commemorations on $iso")
    }
}
