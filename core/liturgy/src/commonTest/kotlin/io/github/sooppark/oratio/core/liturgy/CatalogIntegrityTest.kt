package io.github.sooppark.oratio.core.liturgy

import io.github.sooppark.oratio.core.liturgy.CalendarSource.GENERAL_ROMAN
import io.github.sooppark.oratio.core.liturgy.CalendarSource.KOREA
import io.github.sooppark.oratio.core.liturgy.CalendarSource.PROPER_OF_TIME
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade.FEAST
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade.MEMORIAL
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade.SOLEMNITY
import io.github.sooppark.oratio.core.liturgy.CelebrationId.ALL_SOULS
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.RED
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.VIOLET
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.WHITE
import io.github.sooppark.oratio.core.liturgy.data.Catalog
import io.github.sooppark.oratio.core.liturgy.data.DateRule
import io.github.sooppark.oratio.core.liturgy.data.GeneralRomanCalendar
import io.github.sooppark.oratio.core.liturgy.data.KoreaProperCalendar
import io.github.sooppark.oratio.core.liturgy.data.ProperOfTime
import io.github.sooppark.oratio.core.liturgy.data.Tier
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** P0 카탈로그(설계 §2): 시간 전례 + 보편 전례력(대축일·축일·의무 기념일) + 한국 고유 전례일. */
class CatalogIntegrityTest {

    private val catalog = Catalog.KOREA

    /** 모든 id가 항목을 정확히 하나씩 가진다. */
    @Test
    fun everyIdHasExactlyOneEntry() {
        // when & then
        assertEquals(CelebrationId.entries.toSet(), catalog.entries.map { it.id }.toSet())
        assertEquals(CelebrationId.entries.size, catalog.entries.size, "one entry per id")
    }

    /** 항목 수가 설계와 일치한다. */
    @Test
    fun rowCountsMatchTheDesign() {
        // when
        val general = GeneralRomanCalendar.groupingBy { it.grade }.eachCount()

        // then
        assertEquals(19, ProperOfTime.size, "Proper of Time")
        assertEquals(7, general[SOLEMNITY], "fixed solemnities")
        assertEquals(1, general[null], "All Souls (no grade)")
        assertEquals(24, general[FEAST], "feasts")
        assertEquals(67, general[MEMORIAL], "obligatory memorials, 9/20 included")
        assertEquals(2, KoreaProperCalendar.size, "Korea: elevate 9/20, add 5/29")
    }

    /** P0에는 대축일·축일·의무 기념일만 싣는다. */
    @Test
    fun p0ShipsOnlySolemnitiesFeastsAndObligatoryMemorials() {
        // when
        val p0 = catalog.entries.filter { it.tier == Tier.P0 }
        val ungraded = p0.filter { it.grade == null }.map { it.id }.toSet()

        // then
        assertEquals(catalog.entries, p0, "no P1/HELD rows in P0")
        assertEquals(
            setOf(
                CelebrationId.ASH_WEDNESDAY, CelebrationId.PALM_SUNDAY, CelebrationId.HOLY_THURSDAY,
                CelebrationId.GOOD_FRIDAY, CelebrationId.HOLY_SATURDAY, ALL_SOULS,
            ),
            ungraded,
        )
        assertTrue(p0.all { it.grade == null || it.grade in setOf(SOLEMNITY, FEAST, MEMORIAL) })
    }

    /** 고정 날짜는 유효하고 2월 29일이 아니다. */
    @Test
    fun fixedDatesAreValidAndNeverFebruary29() {
        for (entry in catalog.entries) {
            // given
            val rule = entry.date as? DateRule.Fixed ?: continue

            // when & then
            assertTrue(!(rule.month == 2 && rule.day == 29), "${entry.id}")
            LocalDate(2027, rule.month, rule.day) // 평년에 유효하지 않으면 예외가 난다
        }
    }

    /** 순위는 등급·출처·인물을 따른다. */
    @Test
    fun ranksFollowGradeSourceAndPerson() {
        // given
        fun rank(id: CelebrationId) = assertNotNull(catalog.byId[id]).rank

        // when & then
        assertEquals(LiturgicalRank.PROPER_SOLEMNITY, rank(CelebrationId.KOREAN_MARTYRS))
        assertEquals(KOREA, catalog.byId.getValue(CelebrationId.KOREAN_MARTYRS).source)
        assertEquals(SOLEMNITY, catalog.byId.getValue(CelebrationId.KOREAN_MARTYRS).grade)
        assertEquals(LiturgicalRank.PROPER_MEMORIAL, rank(CelebrationId.PAUL_YUN_JI_CHUNG_AND_COMPANIONS))
        assertEquals(LiturgicalRank.SOLEMNITY, rank(ALL_SOULS))
        assertEquals(LiturgicalRank.SOLEMNITY, rank(CelebrationId.IMMACULATE_CONCEPTION)) // 12/8: 한국에서도 순위가 바뀌지 않는다
        for (id in listOf(
            CelebrationId.PRESENTATION_OF_THE_LORD, CelebrationId.TRANSFIGURATION, CelebrationId.EXALTATION_OF_THE_HOLY_CROSS,
            CelebrationId.DEDICATION_OF_THE_LATERAN_BASILICA, CelebrationId.BAPTISM_OF_THE_LORD, CelebrationId.HOLY_FAMILY,
        )) assertEquals(LiturgicalRank.FEAST_OF_THE_LORD, rank(id), "$id")
        for (id in listOf(CelebrationId.CHRISTMAS, CelebrationId.EPIPHANY, CelebrationId.ASCENSION, CelebrationId.PENTECOST,
            CelebrationId.ASH_WEDNESDAY, CelebrationId.PALM_SUNDAY)) assertEquals(LiturgicalRank.PRINCIPAL, rank(id), "$id")
        for (id in listOf(CelebrationId.EASTER, CelebrationId.HOLY_THURSDAY, CelebrationId.GOOD_FRIDAY, CelebrationId.HOLY_SATURDAY)) {
            assertEquals(LiturgicalRank.TRIDUUM, rank(id), "$id")
        }
        assertEquals(LiturgicalRank.MEMORIAL, rank(CelebrationId.MARY_MOTHER_OF_THE_CHURCH))
        assertEquals(LiturgicalRank.MEMORIAL, rank(CelebrationId.IMMACULATE_HEART))
        assertTrue(catalog.entries.filter { it.source == GENERAL_ROMAN && it.grade == FEAST }
            .all { it.rank == LiturgicalRank.FEAST || it.rank == LiturgicalRank.FEAST_OF_THE_LORD })
        assertTrue(catalog.entries.filter { it.source == PROPER_OF_TIME }.all { it.date is DateRule.Movable || it.id in setOf(CelebrationId.CHRISTMAS, CelebrationId.MARY_MOTHER_OF_GOD) })
    }

    /** 색은 GIRM 346을 따른다. */
    @Test
    fun coloursFollowGirm346() {
        // [oracle] romcal 3.0.0-dev.140은 고정 GRC 99개 항목의 날짜·등급·색이 모두 일치한다. LitCal 5.7은 97개가 일치한다.
        // 막달라 마리아를 아직 기념일로 두고(2016 교령부터 축일), 9/20을 백색으로 둔다(순교자는 홍색, GIRM 346; CBCK [홍]).
        // (2026-10-03 확인)
        // given
        val red = setOf(
            // 요한을 뺀 사도와 복음사가, 순교자, 주님 수난, 성 십자가 현양, 성령 강림
            CelebrationId.PETER_AND_PAUL, CelebrationId.MARK, CelebrationId.PHILIP_AND_JAMES, CelebrationId.MATTHIAS,
            CelebrationId.THOMAS, CelebrationId.JAMES, CelebrationId.LAWRENCE, CelebrationId.BARTHOLOMEW,
            CelebrationId.EXALTATION_OF_THE_HOLY_CROSS, CelebrationId.MATTHEW, CelebrationId.LUKE, CelebrationId.SIMON_AND_JUDE,
            CelebrationId.ANDREW, CelebrationId.STEPHEN, CelebrationId.HOLY_INNOCENTS,
            CelebrationId.AGNES, CelebrationId.AGATHA, CelebrationId.PAUL_MIKI_AND_COMPANIONS, CelebrationId.POLYCARP,
            CelebrationId.PERPETUA_AND_FELICITY, CelebrationId.STANISLAUS, CelebrationId.JUSTIN,
            CelebrationId.CHARLES_LWANGA_AND_COMPANIONS, CelebrationId.BONIFACE, CelebrationId.BARNABAS, CelebrationId.IRENAEUS,
            CelebrationId.MAXIMILIAN_KOLBE, CelebrationId.PASSION_OF_JOHN_THE_BAPTIST, CelebrationId.CORNELIUS_AND_CYPRIAN,
            CelebrationId.KOREAN_MARTYRS, CelebrationId.IGNATIUS_OF_ANTIOCH, CelebrationId.JOSAPHAT, CelebrationId.CECILIA,
            CelebrationId.ANDREW_DUNG_LAC_AND_COMPANIONS, CelebrationId.LUCY, CelebrationId.PAUL_YUN_JI_CHUNG_AND_COMPANIONS,
            CelebrationId.PALM_SUNDAY, CelebrationId.GOOD_FRIDAY, CelebrationId.PENTECOST,
        )
        val violet = setOf(CelebrationId.ASH_WEDNESDAY, CelebrationId.HOLY_SATURDAY, ALL_SOULS)
        for (entry in catalog.entries) {
            // given
            val expected = when (entry.id) {
                in red -> RED
                in violet -> VIOLET
                else -> WHITE
            }

            // when & then
            assertEquals(expected, entry.color, "${entry.id}")
        }
    }
}
