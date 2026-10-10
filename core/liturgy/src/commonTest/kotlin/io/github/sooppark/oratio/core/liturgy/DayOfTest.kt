package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.GREEN
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.RED
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.VIOLET
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.WHITE
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.ADVENT
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.CHRISTMAS
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.EASTER
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.LENT
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.ORDINARY
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.TRIDUUM
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * docs/04 §8-1의 고정 날짜를 [LiturgicalCalendar.dayOf]로 확인한다.
 *
 * 2026 CBCK 사례의 출처(docs/04 §8-4)는 조사 ③(2026-09-28)이다. 이 조사는
 * https://missa.cbck.or.kr/Liturgy/2026 을 인용하며 값이 CBCK 공지와 일치한다고 보고한다.
 * 사람이 매일미사 날짜별 페이지와 대조한 적은 아직 없다. 사례마다 대조할 페이지를 적어 두었고,
 * 사람이 확인하면 "not yet compared"를 "compared YYYY-MM-DD"로 바꾼다.
 */
class DayOfTest {

    /** 2026년 CBCK 사례의 시기와 색을 확인한다. */
    @Test
    fun cbck2026SeasonsAndColors() {
        // when & then
        assertDay("2026-01-04", CHRISTMAS, WHITE) // 주님 공현 — https://missa.cbck.or.kr/DailyMissa/20260104, not yet compared
        assertDay("2026-01-11", CHRISTMAS, WHITE) // 주님 세례 — https://missa.cbck.or.kr/DailyMissa/20260111, not yet compared
        assertDay("2026-02-18", LENT, VIOLET) // 재의 수요일 — https://missa.cbck.or.kr/DailyMissa/20260218, not yet compared
        assertDay("2026-03-29", LENT, RED) // 주님 수난 성지 주일 — https://missa.cbck.or.kr/DailyMissa/20260329, not yet compared
        assertDay("2026-04-03", TRIDUUM, RED) // 성금요일 — https://missa.cbck.or.kr/DailyMissa/20260403, not yet compared
        assertDay("2026-04-05", EASTER, WHITE) // 부활 대축일 — https://missa.cbck.or.kr/DailyMissa/20260405, not yet compared
        assertDay("2026-05-17", EASTER, WHITE) // 주님 승천 (주일) — https://missa.cbck.or.kr/DailyMissa/20260517, not yet compared
        assertDay("2026-05-24", EASTER, RED) // 성령 강림 — https://missa.cbck.or.kr/DailyMissa/20260524, not yet compared
        assertDay("2026-11-29", ADVENT, VIOLET) // 대림 제1주일 — https://missa.cbck.or.kr/DailyMissa/20261129, not yet compared
    }

    /** 2026년 성체 성혈 대축일은 연중 시기에 있다. */
    @Test
    fun corpusChristi2026IsInOrdinaryTime() {
        // when & then
        // 시기만 확인한다. 뼈대는 전례일 고유의 색을 내지 않는다(docs/04 §8-1, §8-2).
        // 성체 성혈 대축일 — https://missa.cbck.or.kr/DailyMissa/20260607, not yet compared
        assertEquals(ORDINARY, LiturgicalCalendar.dayOf(date("2026-06-07")).season)
    }

    /** 연중 시기는 녹색이다. */
    @Test
    fun ordinaryTimeIsGreen() {
        // when & then
        assertDay("2026-09-28", ORDINARY, GREEN)
    }

    /** 대림 제3주일과 사순 제4주일은 분홍색이 아니라 자색이다. */
    @Test
    fun gaudeteAndLaetareSundaysAreVioletNotRose() {
        // when & then
        assertDay("2026-12-13", ADVENT, VIOLET) // 대림 제3주일
        // 사순 제4주일: 조사 ③은 2026 매일미사에 [자]로 적혀 있다고 보고한다 — https://missa.cbck.or.kr/DailyMissa/20260315, not yet compared
        assertDay("2026-03-15", LENT, VIOLET)
        assertDay("2027-12-12", ADVENT, VIOLET)
        assertDay("2027-03-07", LENT, VIOLET)
    }

    /** 성삼일은 날마다 색이 다르다. */
    @Test
    fun triduumHasAColorPerDay() {
        // when & then
        // 성목요일 (주님 만찬 미사): 유도한 값·일반 상식이며 조사 ③의 CBCK 값이 아니다(docs/04 §7-5).
        // 대조할 페이지: https://missa.cbck.or.kr/DailyMissa/20260402, not yet compared
        assertDay("2026-04-02", TRIDUUM, WHITE)
        assertDay("2026-04-03", TRIDUUM, RED) // 성금요일 — https://missa.cbck.or.kr/DailyMissa/20260403, not yet compared
        // 성토요일: 뼈대의 임시 값이며 CBCK 값이 아니다(docs/04 §7-5).
        // 대조할 페이지: https://missa.cbck.or.kr/DailyMissa/20260404, not yet compared
        assertDay("2026-04-04", TRIDUUM, VIOLET)
    }

    /** 요청한 날짜를 그대로 돌려준다. */
    @Test
    fun returnsTheRequestedDate() {
        // given
        val date = date("2026-10-02")

        // when
        val result = LiturgicalCalendar.dayOf(date)

        // then
        assertEquals(date, result.date)
    }

    /** 같은 날짜는 언제나 같은 결과를 낸다. */
    @Test
    fun isDeterministic() {
        // given
        val date = date("2026-04-04")

        // when
        val first = LiturgicalCalendar.dayOf(date)
        val second = LiturgicalCalendar.dayOf(date)

        // then
        assertEquals(first, second)
    }
}
