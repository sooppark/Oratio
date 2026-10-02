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

/** docs/04 §8-1 fixtures checked through [LiturgicalCalendar.dayOf]. */
class DayOfTest {

    @Test
    fun cbck2026SeasonsAndColors() {
        assertDay("2026-01-04", CHRISTMAS, WHITE) // 주님 공현
        assertDay("2026-01-11", CHRISTMAS, WHITE) // 주님 세례
        assertDay("2026-02-18", LENT, VIOLET) // 재의 수요일
        assertDay("2026-03-29", LENT, RED) // 주님 수난 성지 주일
        assertDay("2026-04-03", TRIDUUM, RED) // 성금요일
        assertDay("2026-04-05", EASTER, WHITE) // 부활 대축일
        assertDay("2026-05-17", EASTER, WHITE) // 주님 승천 (주일)
        assertDay("2026-05-24", EASTER, RED) // 성령 강림
        assertDay("2026-11-29", ADVENT, VIOLET) // 대림 제1주일
    }

    @Test
    fun corpusChristi2026IsInOrdinaryTime() {
        // Season only: the skeleton does not emit a celebration's own colour (docs/04 §8-1, §8-2).
        assertEquals(ORDINARY, LiturgicalCalendar.dayOf(date("2026-06-07")).season)
    }

    @Test
    fun ordinaryTimeIsGreen() {
        assertDay("2026-09-28", ORDINARY, GREEN)
    }

    @Test
    fun gaudeteAndLaetareSundaysAreVioletNotRose() {
        assertDay("2026-12-13", ADVENT, VIOLET) // 대림 제3주일
        assertDay("2026-03-15", LENT, VIOLET) // 사순 제4주일
        assertDay("2027-12-12", ADVENT, VIOLET)
        assertDay("2027-03-07", LENT, VIOLET)
    }

    @Test
    fun triduumHasAColorPerDay() {
        assertDay("2026-04-02", TRIDUUM, WHITE) // 성목요일 (주님 만찬 미사)
        assertDay("2026-04-03", TRIDUUM, RED) // 성금요일
        // 성토요일: provisional skeleton value, to be checked against the CBCK 2026 매일미사 (docs/04 §7-5).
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
