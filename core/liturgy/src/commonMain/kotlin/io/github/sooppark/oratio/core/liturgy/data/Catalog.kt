package io.github.sooppark.oratio.core.liturgy.data

import io.github.sooppark.oratio.core.liturgy.CalendarSource
import io.github.sooppark.oratio.core.liturgy.Celebration
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade
import io.github.sooppark.oratio.core.liturgy.CelebrationId
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank
import io.github.sooppark.oratio.core.liturgy.internal.YearAnchors
import kotlinx.datetime.LocalDate

/** Who a celebration honours. Second tie-break at equal rank and source (design §3 T2): the Lord, then Mary, then saints. */
internal enum class Person { LORD, MARY, SAINT }

/** Release tier of a catalog row. Only [P0] rows are emitted by the engine. */
internal enum class Tier {
    /** Shipped now: solemnities, feasts, obligatory memorials (and the Korean proper). */
    P0,

    /** Optional memorials and the Saturday of the BVM — the resolver handles them, the catalog does not ship them yet. */
    P1,

    /** Known row whose Korean name is not reviewed yet: kept in the data, not emitted (release fallback). */
    HELD,
    ;

    val isEmitted: Boolean get() = this == P0
}

/** When a celebration falls in a civil year, before any transfer. */
internal sealed interface DateRule {
    data class Fixed(val month: Int, val day: Int) : DateRule

    /** [rule] is the human description used in docs/07 (e.g. "부활 + 56일"). */
    class Movable(val rule: String, val compute: (YearAnchors) -> LocalDate) : DateRule {
        override fun toString(): String = "Movable($rule)"
    }
}

/** One row of the catalog (design §2). [rank] follows from grade, source and person unless [rankOverride] is set. */
internal data class CalendarEntry(
    val id: CelebrationId,
    val grade: CelebrationGrade?,
    val color: LiturgicalColor,
    val source: CalendarSource,
    val person: Person,
    val date: DateRule,
    val rankOverride: LiturgicalRank? = null,
    val tier: Tier = Tier.P0,
) {
    val rank: LiturgicalRank = rankOverride ?: when (grade) {
        CelebrationGrade.SOLEMNITY ->
            if (source == CalendarSource.KOREA) LiturgicalRank.PROPER_SOLEMNITY else LiturgicalRank.SOLEMNITY
        CelebrationGrade.FEAST -> when {
            person == Person.LORD -> LiturgicalRank.FEAST_OF_THE_LORD
            source == CalendarSource.KOREA -> LiturgicalRank.PROPER_FEAST
            else -> LiturgicalRank.FEAST
        }
        CelebrationGrade.MEMORIAL ->
            if (source == CalendarSource.KOREA) LiturgicalRank.PROPER_MEMORIAL else LiturgicalRank.MEMORIAL
        CelebrationGrade.OPTIONAL_MEMORIAL -> LiturgicalRank.OPTIONAL_MEMORIAL
        null -> error("$id has no grade: it needs a rankOverride")
    }

    fun dateIn(anchors: YearAnchors): LocalDate = when (date) {
        is DateRule.Fixed -> LocalDate(anchors.year, date.month, date.day)
        is DateRule.Movable -> date.compute(anchors)
    }

    fun toCelebration(transferredFrom: LocalDate? = null): Celebration =
        Celebration(id, grade, rank, color, source, transferredFrom)
}

/** The resolver's view of a calendar: rows indexed for lookup. Only emitted tiers are indexed for resolution. */
internal class Catalog(val entries: List<CalendarEntry>) {
    val byId: Map<CelebrationId, CalendarEntry> = entries.associateBy { it.id }

    private val emitted = entries.filter { it.tier.isEmitted }

    /** Emitted Proper of Time rows (movable, plus Christmas and Mary, Mother of God on fixed dates). */
    val properOfTime: List<CalendarEntry> = emitted.filter { it.source == CalendarSource.PROPER_OF_TIME }

    /**
     * Emitted fixed-date sanctoral rows below the solemnities (rank level > 4: feasts and memorials), by
     * `month * 100 + day`. They are considered on their own date only — feasts and memorials are never transferred.
     */
    val dailyFixed: Map<Int, List<CalendarEntry>> = emitted
        .filter { it.date is DateRule.Fixed && it.source != CalendarSource.PROPER_OF_TIME && it.rank.level > LiturgicalRank.PROPER_SOLEMNITY.level }
        .groupBy { (it.date as DateRule.Fixed).let { d -> d.month * 100 + d.day } }

    /**
     * Fixed rows placed by the solemnity pass (design §3 placeSolemnities): rank level <= 4, sorted by natural date.
     * Christmas and Mary, Mother of God are Proper of Time and never impeded, so they stay with the daily pool.
     */
    val fixedSolemnities: List<CalendarEntry> = emitted
        .filter { it.date is DateRule.Fixed && it.source != CalendarSource.PROPER_OF_TIME && it.rank.level <= LiturgicalRank.PROPER_SOLEMNITY.level }
        .sortedBy { (it.date as DateRule.Fixed).let { d -> d.month * 100 + d.day } }

    companion object {
        /** The calendar of the Church in Korea: Proper of Time + General Roman Calendar, patched by the Korean proper. */
        val KOREA: Catalog = Catalog(applyPatches(ProperOfTime + GeneralRomanCalendar, KoreaProperCalendar))
    }
}

/** A national proper's change to the general calendar (design §2). */
internal sealed interface CalendarPatch {
    /** Raise [id] to [grade]; the row becomes the proper calendar's (rank level 4 for a solemnity). */
    data class Elevate(val id: CelebrationId, val grade: CelebrationGrade) : CalendarPatch

    data class Add(val entry: CalendarEntry) : CalendarPatch
}

internal fun applyPatches(base: List<CalendarEntry>, patches: List<CalendarPatch>): List<CalendarEntry> {
    var result = base
    for (patch in patches) {
        result = when (patch) {
            is CalendarPatch.Elevate -> {
                require(result.any { it.id == patch.id }) { "Elevate: unknown ${patch.id}" }
                result.map { if (it.id == patch.id) it.copy(grade = patch.grade, source = CalendarSource.KOREA) else it }
            }
            is CalendarPatch.Add -> {
                require(result.none { it.id == patch.entry.id }) { "Add: duplicate ${patch.entry.id}" }
                result + patch.entry
            }
        }
    }
    return result
}
