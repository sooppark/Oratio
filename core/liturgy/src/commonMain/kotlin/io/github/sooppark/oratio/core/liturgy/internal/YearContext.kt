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
 * 한 달력 연도에 대해 판정기가 필요로 하는 모든 것. 한 번 계산하고 바뀌지 않는다(design §0, §3): 이동 기준일,
 * 시간 전례의 배치, 이동(UNLY 5, 60)을 거친 고정 대축일의 배치.
 * `dayOf`는 호출마다, `daysIn`은 연도마다 하나를 만든다. 배치는 달력 연도를 넘지 않는다.
 */
internal class YearContext(val year: Int, private val catalog: Catalog = Catalog.KOREA) {
    val anchors = YearAnchors(year)

    private val properOfTime: Map<LocalDate, List<CalendarEntry>> = catalog.properOfTime.groupBy { it.dateIn(anchors) }

    /** 이동을 거친 뒤 지내는 날짜별 고정 대축일. */
    private val placements: Map<LocalDate, Candidate> = placeSolemnities()

    private val placedDateById: Map<CelebrationId, LocalDate> = placements.entries.associate { (date, c) -> c.entry.id to date }

    /** design §3 placeSolemnities: 본래 날짜 순서대로, 각 고정 대축일을 제 날짜에 두거나 옮긴다. */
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
                // UNLY 60: 성주간이나 부활 팔일 축제에 걸리면 → 팔일 뒤(부활 제2주일 다음 월요일)로 옮긴다.
                entry.id == CelebrationId.ANNUNCIATION && natural in palm..easter.plusDays(7) -> easter.plusDays(8)
                // 2008 관례(CDW): 성주간에 걸린 성 요셉 대축일 → 성지 주일 전 토요일.
                entry.id == CelebrationId.JOSEPH && natural in palm..easter.plusDays(-1) -> palm.plusDays(-1)
                // UNLY 5(개정): 대림·사순·부활 시기의 주일에 걸린 대축일 → 다음 월요일.
                isPrivilegedSunday(natural) && natural != palm && natural != easter ->
                    natural.plusDays(1).takeIf { isFree(it, placed) } ?: nearestFree(natural, placed)
                // UNLY 60: 가장 가까운 빈 날(거리가 같으면 앞날 먼저: 2022 세례자 요한 → 6/23).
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

    /** 대축일이 옮겨 갈 수 있는 날: 9단계나 13단계의 평일로, 8단계 이상 전례일이 없고 배치된 것도 없는 날. */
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

    /** 그날의 승자를 정한다(design §3 resolveDay). */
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
     * 설·한가위 기원 미사는 순위 단계 5 이상(숫자 기준)인 날에 드린다([provisional]: GIRM 374 유추 — 대축일,
     * 재의 수요일, 성주간, 성삼일, 부활 팔일 축제, 우선 주일에는 기원 미사 없음. docs/07 §F).
     * 7/5는 해마다 신심 미사이며(2019 CBCK 결정, docs/04 §7-9) 대축일이 되지 않는다.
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

    /** 올해 [id]를 지내는 날짜(전례일로든 기념으로든), 이동을 거친 뒤의 날짜. 생략되면 null이다. */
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

        /** 음력 기원 미사를 드리는 가장 낮은 우선 순위 단계(숫자로 가장 작은 값). */
        const val VOTIVE_MIN_LEVEL = 5

        val ANDREW_KIM_TAEGON_DEVOTIONAL = VotiveMass(VotiveMassId.ANDREW_KIM_TAEGON_DEVOTIONAL, VotiveKind.DEVOTIONAL, LiturgicalColor.RED)
    }
}
