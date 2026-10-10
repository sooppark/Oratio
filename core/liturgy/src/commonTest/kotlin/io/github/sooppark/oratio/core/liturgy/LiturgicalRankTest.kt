package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.LiturgicalRank.PRINCIPAL
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank.PRIVILEGED_WEEKDAY
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank.SUNDAY
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank.TRIDUUM
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank.WEEKDAY
import kotlin.test.Test
import kotlin.test.assertEquals

/** 전례일 표(UNLY 59, CBCK '전례력의 이해'의 13단계, docs/04 §7-8). */
class LiturgicalRankTest {

    /** 순서와 단계를 고정한다. */
    @Test
    fun orderAndLevelsArePinned() {
        // when & then
        // ordinal이 곧 순위다: level = ordinal + 1. 순서를 바꾸면 모든 판정이 달라진다.
        assertEquals(
            listOf(
                "TRIDUUM", "PRINCIPAL", "SOLEMNITY", "PROPER_SOLEMNITY", "FEAST_OF_THE_LORD", "SUNDAY", "FEAST",
                "PROPER_FEAST", "PRIVILEGED_WEEKDAY", "MEMORIAL", "PROPER_MEMORIAL", "OPTIONAL_MEMORIAL", "WEEKDAY",
            ),
            LiturgicalRank.entries.map { it.name },
        )
        assertEquals((1..13).toList(), LiturgicalRank.entries.map { it.level })
        assertEquals(LiturgicalRank.entries.take(8), LiturgicalRank.entries.filter { it.isFeastOrHigher })
    }

    /** 2026년에 전례일이 없는 날의 시간 전례 순위를 확인한다. */
    @Test
    fun temporalRanksOfDaysWithoutCelebrations2026() {
        // when & then
        assertRank("2026-04-02", TRIDUUM) // 성목요일
        assertRank("2026-04-04", TRIDUUM) // 성토요일
        assertRank("2026-04-05", TRIDUUM) // 부활 대축일
        assertRank("2026-02-18", PRINCIPAL) // 재의 수요일
        assertRank("2026-03-30", PRINCIPAL) // 성주간 월요일
        assertRank("2026-04-08", PRINCIPAL) // 부활 팔일 축제
        assertRank("2026-11-29", PRINCIPAL) // 대림 제1주일
        assertRank("2026-03-15", PRINCIPAL) // 사순 제4주일
        assertRank("2026-05-10", PRINCIPAL) // 부활 제6주일
        assertRank("2026-09-27", SUNDAY) // 연중 제26주일
        assertRank("2026-12-17", PRIVILEGED_WEEKDAY)
        assertRank("2026-12-29", PRIVILEGED_WEEKDAY) // 성탄 팔일 축제 제5일
        assertRank("2026-03-17", PRIVILEGED_WEEKDAY) // 사순 평일
        assertRank("2026-09-28", WEEKDAY)
        assertRank("2026-12-16", WEEKDAY) // 대림 평일 (12/16까지)
        assertRank("2026-01-05", WEEKDAY) // 성탄 시기 평일
        assertRank("2026-04-24", WEEKDAY) // 부활 시기 평일
    }

    private fun assertRank(iso: String, expected: LiturgicalRank) {
        // when
        val rank = LiturgicalCalendar.dayOf(date(iso)).rank

        // then
        assertEquals(expected, rank, "rank($iso)")
    }
}
