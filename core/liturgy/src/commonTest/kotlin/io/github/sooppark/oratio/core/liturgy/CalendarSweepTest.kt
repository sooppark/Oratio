package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.CelebrationId.ALL_SAINTS
import io.github.sooppark.oratio.core.liturgy.CelebrationId.ALL_SOULS
import io.github.sooppark.oratio.core.liturgy.CelebrationId.ANNUNCIATION
import io.github.sooppark.oratio.core.liturgy.CelebrationId.ASSUMPTION
import io.github.sooppark.oratio.core.liturgy.CelebrationId.IMMACULATE_CONCEPTION
import io.github.sooppark.oratio.core.liturgy.CelebrationId.JOSEPH
import io.github.sooppark.oratio.core.liturgy.CelebrationId.KOREAN_MARTYRS
import io.github.sooppark.oratio.core.liturgy.CelebrationId.NATIVITY_OF_JOHN_THE_BAPTIST
import io.github.sooppark.oratio.core.liturgy.CelebrationId.PETER_AND_PAUL
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.math.abs
import kotlin.test.Test

/**
 * 지원하는 모든 해에 대한 불변식(design §8.4). 전체 범위 검사는 해마다 `daysIn` 하나를 공유해 네이티브 대상도
 * 빠르게 돌고, 클래스별 테스트는 같은 검사를 짧은 범위에서 돌린다.
 */
class CalendarSweepTest {

    private val sanctoralSolemnities = mapOf(
        JOSEPH to (3 to 19), ANNUNCIATION to (3 to 25), NATIVITY_OF_JOHN_THE_BAPTIST to (6 to 24), PETER_AND_PAUL to (6 to 29),
        ASSUMPTION to (8 to 15), KOREAN_MARTYRS to (9 to 20), ALL_SAINTS to (11 to 1), ALL_SOULS to (11 to 2),
        IMMACULATE_CONCEPTION to (12 to 8),
    )

    /** 항상 지켜지는 시간 전례 전례일(성모 기념일 두 개는 밀릴 수 있다). */
    private val alwaysKept = CelebrationId.entries.take(19) -
        setOf(CelebrationId.MARY_MOTHER_OF_THE_CHURCH, CelebrationId.IMMACULATE_HEART)

    /** 지원하는 모든 해의 모든 날이 시기·색·주·독서 주기·전례일 불변식을 지킨다. */
    @Test
    fun everyDayOfEverySupportedYear() {
        for (year in LiturgicalCalendar.supportedYears) {
            // given
            val days = LiturgicalCalendar.daysIn(year)

            // when & then
            SeasonBoundaryTest.checkSeasonOrder(year, days)
            SeasonBoundaryTest.checkSeasonColors(year, days)
            SeasonBoundaryTest.checkEasterCycleRedDays(year, days)
            TemporalDayTest.checkWeeks(year, days)
            LectionaryCycleTest.checkCycles(days)
            val kept = mutableMapOf<CelebrationId, MutableList<LiturgicalDay>>()
            for (day in days) {
                day.celebration?.let { kept.getOrPut(it.id) { mutableListOf() } += day }

                day.celebration?.let { checkEquals(it.rank, day.rank) { "rank is the celebration's on ${day.date}" } }
                if (day.commemorations.isNotEmpty()) {
                    checkEquals(LiturgicalRank.PRIVILEGED_WEEKDAY, day.rank) { "commemorations only on level-9 days: ${day.date}" }
                }
                check(day.optionalMemorials.isEmpty()) { "P0 ships no optional memorial: ${day.date}" }
            }

            for (id in alwaysKept) checkEquals(1, kept[id]?.size) { "$year: $id kept exactly once" }
            for ((id, monthDay) in sanctoralSolemnities) {
                val observed = kept[id]
                checkEquals(1, observed?.size) { "$year: $id kept exactly once" }
                val day = observed!!.single()
                val natural = LocalDate(year, monthDay.first, monthDay.second)
                val shift = natural.daysUntil(day.date)
                checkEquals(if (shift == 0) null else natural, day.celebration!!.transferredFrom) { "$year: $id transferredFrom" }
                check(abs(shift) <= 15) { "$year: $id moved $shift days" }
                check(day.date.year == year) { "$year: $id stays in the civil year" }
            }
        }
    }

    /** 1900~2200년의 모든 날에서 dayOf가 daysIn과 같은 결과를 낸다. */
    @Test
    fun dayOfAgreesWithDaysInEveryDay1900To2200() {
        for (year in 1900..2200) {
            // given
            val days = LiturgicalCalendar.daysIn(year)
            for ((i, date) in daysOf(year).withIndex()) {
                // when
                val result = LiturgicalCalendar.dayOf(date)

                // then
                checkEquals(days[i], result) { "dayOf($date)" }
            }
        }
    }
}
