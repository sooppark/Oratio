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
 * docs/04 §8-1 fixtures checked through [LiturgicalCalendar.dayOf].
 *
 * Provenance of the 2026 CBCK cases (docs/04 §8-4): research ③ (2026-09-28), which cites
 * https://missa.cbck.or.kr/Liturgy/2026 and reports that the values match the CBCK announcement.
 * No person has compared them with the 매일미사 day pages yet. Each case names the page to compare;
 * when a person checks it, replace "not yet compared" with "compared YYYY-MM-DD".
 */
class DayOfTest {

    @Test
    fun cbck2026SeasonsAndColors() {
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

    @Test
    fun corpusChristi2026IsInOrdinaryTime() {
        // Season only: the skeleton does not emit a celebration's own colour (docs/04 §8-1, §8-2).
        // 성체 성혈 대축일 — https://missa.cbck.or.kr/DailyMissa/20260607, not yet compared
        assertEquals(ORDINARY, LiturgicalCalendar.dayOf(date("2026-06-07")).season)
    }

    @Test
    fun ordinaryTimeIsGreen() {
        assertDay("2026-09-28", ORDINARY, GREEN)
    }

    @Test
    fun gaudeteAndLaetareSundaysAreVioletNotRose() {
        assertDay("2026-12-13", ADVENT, VIOLET) // 대림 제3주일
        // 사순 제4주일: research ③ reports [자] in the 2026 매일미사 — https://missa.cbck.or.kr/DailyMissa/20260315, not yet compared
        assertDay("2026-03-15", LENT, VIOLET)
        assertDay("2027-12-12", ADVENT, VIOLET)
        assertDay("2027-03-07", LENT, VIOLET)
    }

    @Test
    fun triduumHasAColorPerDay() {
        // 성목요일 (주님 만찬 미사): derived / general knowledge, not a research ③ CBCK value (docs/04 §7-5).
        // Page to compare: https://missa.cbck.or.kr/DailyMissa/20260402, not yet compared
        assertDay("2026-04-02", TRIDUUM, WHITE)
        assertDay("2026-04-03", TRIDUUM, RED) // 성금요일 — https://missa.cbck.or.kr/DailyMissa/20260403, not yet compared
        // 성토요일: provisional skeleton value, not a CBCK value (docs/04 §7-5).
        // Page to compare: https://missa.cbck.or.kr/DailyMissa/20260404, not yet compared
        assertDay("2026-04-04", TRIDUUM, VIOLET)
    }

    @Test
    fun returnsTheRequestedDate() {
        val date = date("2026-10-02")
        assertEquals(date, LiturgicalCalendar.dayOf(date).date)
    }

    @Test
    fun isDeterministic() {
        val date = date("2026-04-04")
        assertEquals(LiturgicalCalendar.dayOf(date), LiturgicalCalendar.dayOf(date))
    }
}
