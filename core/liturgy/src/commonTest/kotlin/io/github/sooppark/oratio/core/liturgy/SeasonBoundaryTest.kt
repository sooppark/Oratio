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

/** 시기 전환(docs/04 §7-4)을 경계 양쪽에서 확인하고, 한 해 전체를 훑어 본다. */
class SeasonBoundaryTest {

    /** 연도별 기준일. 엔진과 따로 구했다(Oudin 부활 계산 + 달력 산술). */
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

    /** 주님 세례 축일로 성탄 시기가 끝나고 다음 날부터 연중 시기다. */
    @Test
    fun christmasEndsWithTheBaptismOfTheLord() {
        for (a in anchors) {
            // when & then
            assertDay(a.baptism, CHRISTMAS, WHITE)
            assertDay(a.baptism.plusDays(1), ORDINARY, GREEN)
        }
    }

    /** 재의 수요일부터 사순 시기가 시작된다. */
    @Test
    fun lentBeginsOnAshWednesday() {
        for (a in anchors) {
            // when & then
            assertDay(a.ashWednesday.minusDays(1), ORDINARY, GREEN) // 재의 수요일 전날(참회 화요일)
            assertDay(a.ashWednesday, LENT, VIOLET)
        }
    }

    /** 성지 주일은 사순 시기 안에서 홍색이다. */
    @Test
    fun palmSundayIsRedInsideLent() {
        for (a in anchors) {
            // when & then
            assertDay(a.palmSunday.minusDays(1), LENT, VIOLET)
            assertDay(a.palmSunday, LENT, RED)
            assertDay(a.palmSunday.plusDays(1), LENT, VIOLET)
        }
    }

    /** 성목요일부터 성삼일이 시작된다. */
    @Test
    fun triduumBeginsOnHolyThursday() {
        for (a in anchors) {
            // when & then
            assertDay(a.holyThursday.minusDays(1), LENT, VIOLET) // 성주간 수요일
            assertDay(a.holyThursday, TRIDUUM, WHITE)
        }
    }

    /** 부활 대축일부터 부활 시기가 시작된다. */
    @Test
    fun easterSeasonBeginsOnEasterSunday() {
        for (a in anchors) {
            // when & then
            assertDay(a.goodFriday, TRIDUUM, RED)
            assertDay(a.holySaturday, TRIDUUM, VIOLET) // 임시 색(docs/04 §7-5)
            assertDay(a.easter, EASTER, WHITE)
        }
    }

    /** 성령 강림 대축일로 부활 시기가 끝난다. */
    @Test
    fun easterSeasonEndsWithPentecost() {
        for (a in anchors) {
            // when & then
            assertDay(a.pentecost.minusDays(1), EASTER, WHITE)
            assertDay(a.pentecost, EASTER, RED)
            // 성령 강림 다음 월요일은 교회의 어머니 복되신 동정 마리아 기념일(백색)이라 시기 색은 녹색이다.
            assertSeason(a.pentecost.plusDays(1), ORDINARY, GREEN)
            assertDay(a.pentecost.plusDays(1), ORDINARY, WHITE)
        }
    }

    /** 대림 시기는 대림 제1주일에 시작한다. */
    @Test
    fun adventBeginsOnItsFirstSunday() {
        for (a in anchors) {
            // when & then
            // 전날이 축일일 수 있다(2024-11-30 성 안드레아, 홍색). 여기서는 시기 색이 바뀐다.
            assertSeason(a.advent1.minusDays(1), ORDINARY, GREEN)
            assertDay(a.advent1, ADVENT, VIOLET)
        }
        // when & then
        assertDay("2024-11-30", ORDINARY, RED) // 성 안드레아
    }

    /** 성탄 시기는 12월 25일에 시작한다. */
    @Test
    fun christmasBeginsOnDecember25() {
        for (a in anchors) {
            // when & then
            assertDay(LocalDate(a.year, 12, 24), ADVENT, VIOLET)
            assertDay(LocalDate(a.year, 12, 25), CHRISTMAS, WHITE)
        }
    }

    /** 성탄 시기는 해를 넘겨 이어진다. */
    @Test
    fun christmasSeasonSpansTheYearBoundary() {
        // 1월 1일부터 세례 축일까지는 전년 12월 25일에 시작한 성탄 시기에 속한다.
        for (a in anchors) {
            // given
            val christmas = LocalDate(a.year - 1, 12, 25)

            // when & then
            assertDay(christmas.minusDays(1), ADVENT, VIOLET)
            // 시기 색은 내내 백색이고, 그날의 색만 성 스테파노와 영아 순교자 축일에 홍색이 된다.
            for (day in christmas..a.baptism) assertSeason(day, CHRISTMAS, WHITE)
            assertDay(a.baptism.plusDays(1), ORDINARY, GREEN)
        }
        // when & then
        assertDay("2023-12-26", CHRISTMAS, RED) // 성 스테파노
        assertDay("2023-12-28", CHRISTMAS, RED) // 영아 순교자
        assertDay("2023-12-27", CHRISTMAS, WHITE) // 성 요한
    }

    // 아래 검사는 CalendarSweepTest에서 지원하는 모든 연도에 돌린다(모든 훑기가 연도당 daysIn 한 번을 공유한다).
    // 여기서는 짧은 구간에만 돌려서 실패 시 이 클래스를 가리키게 한다.

    /** 매년 시기가 정해진 순서대로 이어진다. */
    @Test
    fun everyYearRunsThroughTheSeasonsInOrder() {
        for (year in SAMPLE_YEARS) {
            // given
            val days = LiturgicalCalendar.daysIn(year)

            // when & then
            checkSeasonOrder(year, days)
        }
    }

    /** 모든 날이 시기·색 규칙(골격)을 따른다. */
    @Test
    fun everyDayFollowsTheSkeletonSeasonColorRules() {
        for (year in SAMPLE_YEARS) {
            // given
            val days = LiturgicalCalendar.daysIn(year)

            // when & then
            checkSeasonColors(year, days)
        }
    }

    /** 부활 주기의 홍색 날이 유지된다. */
    @Test
    fun theEasterCycleKeepsItsRedDays() {
        for (year in SAMPLE_YEARS) {
            // given
            val days = LiturgicalCalendar.daysIn(year)

            // when & then
            checkEasterCycleRedDays(year, days)
        }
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
         * 골격의 색 훑기에서 옮겨 왔다. 시기 색은 골격 규칙을 따르고, 그날의 색은 전례일이 있으면 그 색, 없으면 시기 색이다.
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

        /** 골격의 홍색 날. 이제 각 날의 전례일이 색을 가진다(성지 주일, 성금요일, 성령 강림). */
        fun checkEasterCycleRedDays(year: Int, days: List<LiturgicalDay>) {
            val expectedRed = with(LiturgicalCalendar) { listOf(palmSunday(year), goodFriday(year), pentecost(year)) }
            for (red in expectedRed) checkEquals(RED, days[red.dayOfYear - 1].color) { "$year: color of $red" }
        }

        /** 한 해의 시기를 연속 구간으로 묶는다: (시기, 이어진 날 수). */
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
