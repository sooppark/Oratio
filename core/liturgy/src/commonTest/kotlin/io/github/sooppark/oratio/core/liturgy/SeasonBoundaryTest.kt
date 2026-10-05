package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.GREEN
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.RED
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.ROSE
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.VIOLET
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.WHITE
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.ADVENT
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.CHRISTMAS
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.EASTER
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.LENT
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.ORDINARY
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason.TRIDUUM
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Season transitions (docs/04 §7-4) checked on both sides, plus whole-year sweeps. */
class SeasonBoundaryTest {

    /** Per-year anchors, derived independently of the engine (Oudin computus + calendar arithmetic). */
    private class Anchors(
        val baptism: LocalDate,
        val ashWednesday: LocalDate,
        val easter: LocalDate,
        val pentecost: LocalDate,
        val advent1: LocalDate,
    ) {
        val year: Int get() = easter.year
        val palmSunday: LocalDate get() = easter.minusDays(7)
        val holyThursday: LocalDate get() = easter.minusDays(3)
        val goodFriday: LocalDate get() = easter.minusDays(2)
        val holySaturday: LocalDate get() = easter.minusDays(1)
    }

    private val anchors = listOf(
        Anchors(date("2024-01-08"), date("2024-02-14"), date("2024-03-31"), date("2024-05-19"), date("2024-12-01")),
        Anchors(date("2025-01-12"), date("2025-03-05"), date("2025-04-20"), date("2025-06-08"), date("2025-11-30")),
        Anchors(date("2026-01-11"), date("2026-02-18"), date("2026-04-05"), date("2026-05-24"), date("2026-11-29")),
        Anchors(date("2027-01-10"), date("2027-02-10"), date("2027-03-28"), date("2027-05-16"), date("2027-11-28")),
    )

    @Test
    fun christmasEndsWithTheBaptismOfTheLord() {
        for (a in anchors) {
            assertDay(a.baptism, CHRISTMAS, WHITE)
            assertDay(a.baptism.plusDays(1), ORDINARY, GREEN)
        }
    }

    @Test
    fun lentBeginsOnAshWednesday() {
        for (a in anchors) {
            assertDay(a.ashWednesday.minusDays(1), ORDINARY, GREEN) // Shrove Tuesday
            assertDay(a.ashWednesday, LENT, VIOLET)
        }
    }

    @Test
    fun palmSundayIsRedInsideLent() {
        for (a in anchors) {
            assertDay(a.palmSunday.minusDays(1), LENT, VIOLET)
            assertDay(a.palmSunday, LENT, RED)
            assertDay(a.palmSunday.plusDays(1), LENT, VIOLET)
        }
    }

    @Test
    fun triduumBeginsOnHolyThursday() {
        for (a in anchors) {
            assertDay(a.holyThursday.minusDays(1), LENT, VIOLET) // Wednesday of Holy Week
            assertDay(a.holyThursday, TRIDUUM, WHITE)
        }
    }

    @Test
    fun easterSeasonBeginsOnEasterSunday() {
        for (a in anchors) {
            assertDay(a.goodFriday, TRIDUUM, RED)
            assertDay(a.holySaturday, TRIDUUM, VIOLET) // provisional colour (docs/04 §7-5)
            assertDay(a.easter, EASTER, WHITE)
        }
    }

    @Test
    fun easterSeasonEndsWithPentecost() {
        for (a in anchors) {
            assertDay(a.pentecost.minusDays(1), EASTER, WHITE)
            assertDay(a.pentecost, EASTER, RED)
            // Pentecost Monday is Mary, Mother of the Church (white memorial): the season colour is green.
            assertSeason(a.pentecost.plusDays(1), ORDINARY, GREEN)
            assertDay(a.pentecost.plusDays(1), ORDINARY, WHITE)
        }
    }

    @Test
    fun adventBeginsOnItsFirstSunday() {
        for (a in anchors) {
            // The eve can be a feast (2024-11-30 St Andrew, red): the season colour is what changes here.
            assertSeason(a.advent1.minusDays(1), ORDINARY, GREEN)
            assertDay(a.advent1, ADVENT, VIOLET)
        }
        assertDay("2024-11-30", ORDINARY, RED) // St Andrew
    }

    @Test
    fun christmasBeginsOnDecember25() {
        for (a in anchors) {
            assertDay(LocalDate(a.year, 12, 24), ADVENT, VIOLET)
            assertDay(LocalDate(a.year, 12, 25), CHRISTMAS, WHITE)
        }
    }

    @Test
    fun christmasSeasonSpansTheYearBoundary() {
        // January 1 .. Baptism belongs to the Christmas season begun on the previous December 25.
        for (a in anchors) {
            val christmas = LocalDate(a.year - 1, 12, 25)
            assertDay(christmas.minusDays(1), ADVENT, VIOLET)
            // Season colour throughout; the day's colour turns red on St Stephen and the Holy Innocents.
            for (day in christmas..a.baptism) assertSeason(day, CHRISTMAS, WHITE)
            assertDay(a.baptism.plusDays(1), ORDINARY, GREEN)
        }
        assertDay("2023-12-26", CHRISTMAS, RED) // St Stephen
        assertDay("2023-12-28", CHRISTMAS, RED) // Holy Innocents
        assertDay("2023-12-27", CHRISTMAS, WHITE) // St John
    }

    // The checks below run for every supported year in CalendarSweepTest (one daysIn per year for all sweeps);
    // here they run on a short range so a failure points at this class.

    @Test
    fun everyYearRunsThroughTheSeasonsInOrder() {
        for (year in SAMPLE_YEARS) checkSeasonOrder(year, LiturgicalCalendar.daysIn(year))
    }

    @Test
    fun everyDayFollowsTheSkeletonSeasonColorRules() {
        for (year in SAMPLE_YEARS) checkSeasonColors(year, LiturgicalCalendar.daysIn(year))
    }

    @Test
    fun theEasterCycleKeepsItsRedDays() {
        for (year in SAMPLE_YEARS) checkEasterCycleRedDays(year, LiturgicalCalendar.daysIn(year))
    }

    internal companion object {
        val SAMPLE_YEARS = 2000..2040

        fun checkSeasonOrder(year: Int, days: List<LiturgicalDay>) {
            val order = listOf(CHRISTMAS, ORDINARY, LENT, TRIDUUM, EASTER, ORDINARY, ADVENT, CHRISTMAS)
            val runs = seasonRuns(days)
            checkEquals(order, runs.map { it.first }) { "season order of $year" }
            val lengths = runs.map { it.second }
            check(lengths[0] in 8..13) { "$year: Jan 1 .. Baptism (Jan 8–13) lasted ${lengths[0]} days" }
            checkEquals(43, lengths[2]) { "$year: Ash Wednesday .. Holy Wednesday" }
            checkEquals(3, lengths[3]) { "$year: Triduum" }
            checkEquals(50, lengths[4]) { "$year: Easter Sunday .. Pentecost" }
            check(lengths[6] in 22..28) { "$year: Advent lasted ${lengths[6]} days" }
            checkEquals(7, lengths[7]) { "$year: Dec 25 .. Dec 31" }
        }

        /**
         * Migrated from the skeleton's colour sweep: the season colour keeps the skeleton rules, and the day's colour is
         * the celebration's colour when there is one, else the season colour.
         */
        fun checkSeasonColors(year: Int, days: List<LiturgicalDay>) {
            val seasonColor = mapOf(ADVENT to VIOLET, LENT to VIOLET, CHRISTMAS to WHITE, EASTER to WHITE, ORDINARY to GREEN)
            check(days.none { it.color == ROSE || it.seasonColor == ROSE }) { "$year: ROSE is never emitted" }
            checkEquals(listOf(WHITE, RED, VIOLET), days.filter { it.season == TRIDUUM }.map { it.seasonColor }) { "$year: Triduum" }
            for (day in days) {
                if (day.season == TRIDUUM) {
                    checkEquals(day.color, day.seasonColor) { "Triduum has no season colour of its own: ${day.date}" }
                } else {
                    checkEquals(seasonColor.getValue(day.season), day.seasonColor) { "seasonColor of ${day.date}" }
                }
                checkEquals(day.celebration?.color ?: day.seasonColor, day.color) { "color invariant on ${day.date}" }
            }
        }

        /** The skeleton's red days, now carried by the days' own celebrations (Palm Sunday, Good Friday, Pentecost). */
        fun checkEasterCycleRedDays(year: Int, days: List<LiturgicalDay>) {
            val expectedRed = with(LiturgicalCalendar) { listOf(palmSunday(year), goodFriday(year), pentecost(year)) }
            for (red in expectedRed) checkEquals(RED, days[red.dayOfYear - 1].color) { "$year: color of $red" }
        }

        /** Run-length encoding of the seasons of a year: (season, number of consecutive days). */
        private fun seasonRuns(days: List<LiturgicalDay>): List<Pair<LiturgicalSeason, Int>> {
            val runs = mutableListOf<Pair<LiturgicalSeason, Int>>()
            for (day in days) {
                val last = runs.lastOrNull()
                if (last?.first == day.season) runs[runs.lastIndex] = day.season to last.second + 1 else runs += day.season to 1
            }
            return runs
        }
    }
}
