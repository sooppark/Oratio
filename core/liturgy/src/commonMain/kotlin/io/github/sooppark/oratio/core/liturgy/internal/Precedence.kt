package io.github.sooppark.oratio.core.liturgy.internal

import io.github.sooppark.oratio.core.liturgy.CelebrationGrade
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank
import io.github.sooppark.oratio.core.liturgy.data.CalendarEntry
import kotlinx.datetime.LocalDate

/** A celebration competing for a day: a catalog row, and where it was moved from when transferred. */
internal data class Candidate(val entry: CalendarEntry, val transferredFrom: LocalDate? = null) {
    val level: Int get() = entry.rank.level
}

/**
 * Order of precedence among candidates (design §3): rank level (UNLY 59), then the tie-breaks
 * T1 source (Proper of Time > General Roman > Korea), T2 person (Lord > Mary > saint), T3 id order (determinism).
 */
internal val precedence: Comparator<Candidate> = compareBy<Candidate>(
    { it.level },
    { it.entry.source.ordinal },
    { it.entry.person.ordinal },
    { it.entry.id.ordinal },
)

/** What wins a day, and what happens to the rest (design §3 resolveDay). */
internal class Resolution(val winner: Candidate?, val rank: LiturgicalRank, val commemorations: List<Candidate>, val optional: List<Candidate>)

/**
 * Decides a day from its temporal [baseRank] and the competing [pool]:
 * - the best candidate wins when its level is at most the temporal day's (a celebration beats an equal-level temporal
 *   day: e.g. Palm Sunday, Ascension); optional memorials never displace the day (they are options);
 * - on privileged weekdays (level 9) the losing memorials become commemorations (UNLY 14 analogue, GIRM 355a);
 * - on plain weekdays (level 13) the optional memorials stay available (P1); anywhere else losers are omitted.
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
