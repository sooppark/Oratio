package io.github.sooppark.oratio.core.liturgy.internal

import io.github.sooppark.oratio.core.liturgy.CelebrationGrade
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank
import io.github.sooppark.oratio.core.liturgy.data.CalendarEntry
import kotlinx.datetime.LocalDate

/** 하루를 두고 겨루는 전례일: 카탈로그의 한 행과, 옮겨 왔다면 그 원래 날짜. */
internal data class Candidate(val entry: CalendarEntry, val transferredFrom: LocalDate? = null) {
    val level: Int get() = entry.rank.level
}

/**
 * 후보 사이의 우선 순서(design §3): 순위 단계(UNLY 59), 그다음 우열 기준
 * T1 출처(시간 전례 > 보편 > 한국), T2 인물(주님 > 마리아 > 성인), T3 id 순서(결정성).
 */
internal val precedence: Comparator<Candidate> = compareBy<Candidate>(
    { it.level },
    { it.entry.source.ordinal },
    { it.entry.person.ordinal },
    { it.entry.id.ordinal },
)

/** 하루를 차지하는 것과 나머지의 처리(design §3 resolveDay). */
internal class Resolution(val winner: Candidate?, val rank: LiturgicalRank, val commemorations: List<Candidate>, val optional: List<Candidate>)

/**
 * 시간 전례의 [baseRank]와 겨루는 [pool]로 하루를 정한다.
 * - 가장 좋은 후보의 단계가 시간 전례일의 단계 이하이면 그 후보가 이긴다(같은 단계면 전례일이 시간 전례일을
 *   이긴다. 예: 성지 주일, 승천). 선택 기념일은 선택지일 뿐이라 그날을 밀어내지 않는다.
 * - 우선 평일(9단계)에서는 진 기념일이 기념(commemoration)이 된다(UNLY 14 유추, GIRM 355a).
 * - 일반 평일(13단계)에서는 선택 기념일을 그대로 고를 수 있다(P1). 그 밖에는 진 후보를 생략한다.
 */
internal fun resolve(baseRank: LiturgicalRank, pool: List<Candidate>): Resolution {
    if (pool.isEmpty()) return Resolution(null, baseRank, emptyList(), emptyList())
    val ranked = if (pool.size == 1) pool else pool.sortedWith(precedence)
    val winner = ranked.firstOrNull()?.takeIf {
        it.level <= baseRank.level && it.entry.grade != CelebrationGrade.OPTIONAL_MEMORIAL
    }
    val rank = winner?.entry?.rank ?: baseRank
    val losers = if (winner == null) ranked else ranked - winner
    val commemorations = if (rank == LiturgicalRank.PRIVILEGED_WEEKDAY) {
        losers.filter { it.entry.grade == CelebrationGrade.MEMORIAL || it.entry.grade == CelebrationGrade.OPTIONAL_MEMORIAL }
    } else {
        emptyList()
    }
    val optional = if (rank == LiturgicalRank.WEEKDAY) {
        losers.filter { it.entry.grade == CelebrationGrade.OPTIONAL_MEMORIAL }
    } else {
        emptyList()
    }
    return Resolution(winner, rank, commemorations, optional)
}
