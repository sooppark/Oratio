package io.github.sooppark.oratio.core.liturgy.data

import io.github.sooppark.oratio.core.liturgy.CalendarSource.PROPER_OF_TIME
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade.FEAST
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade.MEMORIAL
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade.SOLEMNITY
import io.github.sooppark.oratio.core.liturgy.CelebrationId
import io.github.sooppark.oratio.core.liturgy.CelebrationId.*
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.RED
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.VIOLET
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.WHITE
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank.PRINCIPAL
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank.TRIDUUM
import io.github.sooppark.oratio.core.liturgy.internal.YearAnchors
import io.github.sooppark.oratio.core.liturgy.internal.plusDays
import kotlinx.datetime.LocalDate

/**
 * Celebrations of the Proper of Time (시간 전례), Korean rules (Epiphany, Ascension, Corpus Christi on Sundays).
 * Dates per docs/04 §7-3.
 *
 * Holy Saturday has no daytime Mass and docs/04 §7-5 leaves its colour open. Provisional value: violet, keeping the
 * day sober and counting the white Easter Vigil with Easter Sunday (whole-day rule, docs/04 §7-4). To be checked
 * against the CBCK 2026 매일미사 (docs/07 §F).
 */
internal val ProperOfTime: List<CalendarEntry> = listOf(
    pot(CHRISTMAS, SOLEMNITY, WHITE, Person.LORD, DateRule.Fixed(12, 25), PRINCIPAL),
    pot(MARY_MOTHER_OF_GOD, SOLEMNITY, WHITE, Person.MARY, DateRule.Fixed(1, 1)),
    pot(EPIPHANY, SOLEMNITY, WHITE, Person.LORD, movable("1/2–8 사이 주일") { it.epiphany }, PRINCIPAL),
    pot(BAPTISM_OF_THE_LORD, FEAST, WHITE, Person.LORD, movable("공현 다음 주일 (공현이 1/7·1/8이면 다음 월요일)") { it.baptism }),
    pot(HOLY_FAMILY, FEAST, WHITE, Person.LORD, movable("성탄 팔일 축제 안 주일 (없으면 12/30)") { LiturgicalCalendar.holyFamily(it.year) }),
    pot(ASH_WEDNESDAY, null, VIOLET, Person.LORD, easter("부활 − 46일", YearAnchors.ASH_WEDNESDAY), PRINCIPAL),
    pot(PALM_SUNDAY, null, RED, Person.LORD, easter("부활 − 7일", YearAnchors.PALM_SUNDAY), PRINCIPAL),
    pot(HOLY_THURSDAY, null, WHITE, Person.LORD, easter("부활 − 3일", YearAnchors.HOLY_THURSDAY), TRIDUUM),
    pot(GOOD_FRIDAY, null, RED, Person.LORD, easter("부활 − 2일", YearAnchors.GOOD_FRIDAY), TRIDUUM),
    pot(HOLY_SATURDAY, null, VIOLET, Person.LORD, easter("부활 − 1일", YearAnchors.HOLY_SATURDAY), TRIDUUM),
    pot(EASTER, SOLEMNITY, WHITE, Person.LORD, easter("부활 (Meeus/Jones/Butcher)", 0), TRIDUUM),
    pot(ASCENSION, SOLEMNITY, WHITE, Person.LORD, easter("부활 + 42일 (한국: 주일)", YearAnchors.ASCENSION), PRINCIPAL),
    pot(PENTECOST, SOLEMNITY, RED, Person.LORD, easter("부활 + 49일", YearAnchors.PENTECOST), PRINCIPAL),
    pot(MARY_MOTHER_OF_THE_CHURCH, MEMORIAL, WHITE, Person.MARY, easter("부활 + 50일 (성령 강림 다음 월요일)", YearAnchors.MARY_MOTHER_OF_THE_CHURCH)),
    pot(TRINITY, SOLEMNITY, WHITE, Person.LORD, easter("부활 + 56일", YearAnchors.TRINITY)),
    pot(CORPUS_CHRISTI, SOLEMNITY, WHITE, Person.LORD, easter("부활 + 63일 (한국: 주일)", YearAnchors.CORPUS_CHRISTI)),
    pot(SACRED_HEART, SOLEMNITY, WHITE, Person.LORD, easter("부활 + 68일", YearAnchors.SACRED_HEART)),
    pot(IMMACULATE_HEART, MEMORIAL, WHITE, Person.MARY, easter("부활 + 69일", YearAnchors.IMMACULATE_HEART)),
    pot(CHRIST_THE_KING, SOLEMNITY, WHITE, Person.LORD, movable("대림 제1주일 − 7일") { it.advent1.plusDays(-7) }),
)

private fun pot(
    id: CelebrationId,
    grade: CelebrationGrade?,
    color: LiturgicalColor,
    person: Person,
    date: DateRule,
    rankOverride: LiturgicalRank? = null,
) = CalendarEntry(id, grade, color, PROPER_OF_TIME, person, date, rankOverride)

private fun movable(rule: String, compute: (YearAnchors) -> LocalDate) = DateRule.Movable(rule, compute)

private fun easter(rule: String, offset: Int) = DateRule.Movable(rule) { it.easter.plusDays(offset) }
