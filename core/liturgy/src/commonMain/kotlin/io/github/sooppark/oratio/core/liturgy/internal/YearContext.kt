package io.github.sooppark.oratio.core.liturgy.internal

import io.github.sooppark.oratio.core.liturgy.CelebrationId
import io.github.sooppark.oratio.core.liturgy.DevotionMonth
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason
import io.github.sooppark.oratio.core.liturgy.SundayCycle
import io.github.sooppark.oratio.core.liturgy.VotiveKind
import io.github.sooppark.oratio.core.liturgy.VotiveMass
import io.github.sooppark.oratio.core.liturgy.VotiveMassId
import io.github.sooppark.oratio.core.liturgy.WeekdayCycle
import io.github.sooppark.oratio.core.liturgy.data.CalendarEntry
import io.github.sooppark.oratio.core.liturgy.data.Catalog
import io.github.sooppark.oratio.core.liturgy.data.LunarHolidayTable
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.number

/**
 * Everything the resolver needs for one civil year, computed once and immutable (design §0, §3): the movable anchors,
 * the Proper of Time placements and the placement of the fixed solemnities after transfers (UNLY 5, 60).
 * `dayOf` builds one per call; `daysIn` one per year. Placements never cross the civil year.
 */
internal class YearContext(val year: Int, private val catalog: Catalog = Catalog.KOREA) {
    val anchors = YearAnchors(year)

    private val properOfTime: Map<LocalDate, List<CalendarEntry>> = catalog.properOfTime.groupBy { it.dateIn(anchors) }

    /** Fixed solemnities by the date they are kept on, after transfer. */
    private val placements: Map<LocalDate, Candidate> = placeSolemnities()

    private val placedDateById: Map<CelebrationId, LocalDate> = placements.entries.associate { (date, c) -> c.entry.id to date }

    /** design §3 placeSolemnities: in natural-date order, keep each fixed solemnity on its date or move it. */
    private fun placeSolemnities(): Map<LocalDate, Candidate> {
        val placed = LinkedHashMap<LocalDate, Candidate>()
        for (entry in catalog.fixedSolemnities) {
            val natural = entry.dateIn(anchors)
            if (beatsEverythingOn(Candidate(entry), natural, placed)) {
                placed[natural] = Candidate(entry)
                continue
            }
            val easter = anchors.easter
            val palm = anchors.palmSunday
            val target = when {
                // UNLY 60: impeded in Holy Week or the Easter octave → after the octave (Monday after Easter II).
                entry.id == CelebrationId.ANNUNCIATION && natural in palm..easter.plusDays(7) -> easter.plusDays(8)
                // 2008 practice (CDW): St Joseph in Holy Week → the Saturday before Palm Sunday.
                entry.id == CelebrationId.JOSEPH && natural in palm..easter.plusDays(-1) -> palm.plusDays(-1)
                // UNLY 5 (amended): a solemnity on a Sunday of Advent, Lent or Easter → the following Monday.
                isPrivilegedSunday(natural) && natural != palm && natural != easter ->
                    natural.plusDays(1).takeIf { isFree(it, placed) } ?: nearestFree(natural, placed)
                // UNLY 60: the nearest free day (earlier first on ties: 2022 John the Baptist → 6/23).
                else -> nearestFree(natural, placed)
            }
            placed[target] = Candidate(entry, transferredFrom = natural)
        }
        return placed
    }

    private fun beatsEverythingOn(candidate: Candidate, date: LocalDate, placed: Map<LocalDate, Candidate>): Boolean {
        if (candidate.level >= anchors.temporal(date).rank.level) return false
        val rivals = properOfTime[date].orEmpty().map { Candidate(it) } + listOfNotNull(placed[date])
        return rivals.all { precedence.compare(candidate, it) < 0 }
    }

    private fun isPrivilegedSunday(date: LocalDate): Boolean = date.dayOfWeek == DayOfWeek.SUNDAY &&
        anchors.season(date) in setOf(LiturgicalSeason.ADVENT, LiturgicalSeason.LENT, LiturgicalSeason.EASTER)

    /** A day a solemnity can move to: a weekday of level 9 or 13 with no celebration of level <= 8 and nothing placed. */
    private fun isFree(date: LocalDate, placed: Map<LocalDate, Candidate>): Boolean =
        date.year == year &&
            anchors.temporal(date).rank.level >= 9 &&
            properOfTime[date].orEmpty().none { it.rank.isFeastOrHigher } &&
            catalog.dailyFixed[date.month.number * 100 + date.day].orEmpty().none { it.rank.isFeastOrHigher } &&
            date !in placed

    private fun nearestFree(natural: LocalDate, placed: Map<LocalDate, Candidate>): LocalDate {
        for (k in 1..MAX_SHIFT) {
            natural.plusDays(-k).takeIf { isFree(it, placed) }?.let { return it }
            natural.plusDays(k).takeIf { isFree(it, placed) }?.let { return it }
        }
        error("No free day within $MAX_SHIFT days of $natural")
    }

    /** design §3 resolveDay. */
    fun resolve(date: LocalDate): LiturgicalDay {
        val base = anchors.temporal(date)
        val properOfTimeHere = properOfTime[date]
        val placed = placements[date]
        val fixedHere = catalog.dailyFixed[date.month.number * 100 + date.day]
        val pool = if (properOfTimeHere == null && placed == null && fixedHere == null) {
            emptyList()
        } else {
            buildList {
                properOfTimeHere?.forEach { add(Candidate(it)) }
                placed?.let { add(it) }
                fixedHere?.forEach { add(Candidate(it)) }
            }
        }
        val resolution = resolve(base.rank, pool)
        val celebration = resolution.winner?.let { it.entry.toCelebration(it.transferredFrom) }
        val color = celebration?.color ?: base.seasonColor ?: error("Triduum day without its celebration: $date")
        val liturgicalYear = if (date >= anchors.advent1) year + 1 else year
        return LiturgicalDay(
            date = date,
            season = base.season,
            color = color,
            seasonColor = base.seasonColor ?: color,
            rank = resolution.rank,
            temporal = base.day,
            celebration = celebration,
            commemorations = resolution.commemorations.map { it.entry.toCelebration(it.transferredFrom) },
            optionalMemorials = resolution.optional.map { it.entry.toCelebration(it.transferredFrom) },
            sundayCycle = SundayCycle.entries[(liturgicalYear + 2) % 3],
            weekdayCycle = if (liturgicalYear % 2 == 1) WeekdayCycle.I else WeekdayCycle.II,
            devotionMonth = DevotionMonth.of(date.month.number),
            votiveMasses = votiveMasses(date, resolution.rank),
        )
    }

    /**
     * 설·한가위 votive Masses are offered on days of level >= 5 ([provisional]: GIRM 374 analogy — no votive on
     * solemnities, Ash Wednesday, Holy Week, the Triduum, the Easter octave or privileged Sundays; docs/07 §F).
     * 7/5 is a devotional Mass every year (2019 CBCK decision, docs/04 §7-9); it never becomes a solemnity.
     */
    private fun votiveMasses(date: LocalDate, rank: LiturgicalRank): List<VotiveMass> {
        val lunar = when (date) {
            seollal -> VotiveMass(VotiveMassId.SEOLLAL, VotiveKind.OPTIONAL_VOTIVE, LiturgicalColor.WHITE)
            chuseok -> VotiveMass(VotiveMassId.CHUSEOK, VotiveKind.OPTIONAL_VOTIVE, LiturgicalColor.WHITE)
            else -> null
        }?.takeIf { rank.level >= VOTIVE_MIN_LEVEL }
        val devotional = if (date.month == Month.JULY && date.day == 5) ANDREW_KIM_TAEGON_DEVOTIONAL else null
        return listOfNotNull(lunar, devotional)
    }

    private val seollal: LocalDate? = LunarHolidayTable.seollal.getOrNull(year - LunarHolidayTable.years.first)
        ?.takeIf { year in LunarHolidayTable.years }
    private val chuseok: LocalDate? = LunarHolidayTable.chuseok.getOrNull(year - LunarHolidayTable.years.first)
        ?.takeIf { year in LunarHolidayTable.years }

    /** The date [id] is kept on this year (as the celebration or a commemoration), after transfer; null if omitted. */
    fun observedDate(id: CelebrationId): LocalDate? {
        val entry = catalog.byId[id]?.takeIf { it.tier.isEmitted } ?: return null
        placedDateById[id]?.let { return it }
        val date = entry.dateIn(anchors)
        val day = resolve(date)
        val kept = day.celebration?.id == id || day.commemorations.any { it.id == id } || day.optionalMemorials.any { it.id == id }
        return date.takeIf { kept }
    }

    private companion object {
        const val MAX_SHIFT = 31

        /** Lowest precedence level (numerically) on which a lunar votive Mass is offered. */
        const val VOTIVE_MIN_LEVEL = 5

        val ANDREW_KIM_TAEGON_DEVOTIONAL = VotiveMass(VotiveMassId.ANDREW_KIM_TAEGON_DEVOTIONAL, VotiveKind.DEVOTIONAL, LiturgicalColor.RED)
    }
}
