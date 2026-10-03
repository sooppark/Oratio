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

/** P0 catalog (design §2): Proper of Time + General Roman Calendar (solemnities, feasts, obligatory memorials) + Korea. */
class CatalogIntegrityTest {

    private val catalog = Catalog.KOREA

    @Test
    fun everyIdHasExactlyOneEntry() {
        assertEquals(CelebrationId.entries.toSet(), catalog.entries.map { it.id }.toSet())
        assertEquals(CelebrationId.entries.size, catalog.entries.size, "one entry per id")
    }

    @Test
    fun rowCountsMatchTheDesign() {
        assertEquals(19, ProperOfTime.size, "Proper of Time")
        val general = GeneralRomanCalendar.groupingBy { it.grade }.eachCount()
        assertEquals(7, general[SOLEMNITY], "fixed solemnities")
        assertEquals(1, general[null], "All Souls (no grade)")
        assertEquals(24, general[FEAST], "feasts")
        assertEquals(67, general[MEMORIAL], "obligatory memorials, 9/20 included")
        assertEquals(2, KoreaProperCalendar.size, "Korea: elevate 9/20, add 5/29")
    }

    @Test
    fun p0ShipsOnlySolemnitiesFeastsAndObligatoryMemorials() {
        val p0 = catalog.entries.filter { it.tier == Tier.P0 }
        assertEquals(catalog.entries, p0, "no P1/HELD rows in P0")
        val ungraded = p0.filter { it.grade == null }.map { it.id }.toSet()
        assertEquals(
            setOf(
                CelebrationId.ASH_WEDNESDAY, CelebrationId.PALM_SUNDAY, CelebrationId.HOLY_THURSDAY,
                CelebrationId.GOOD_FRIDAY, CelebrationId.HOLY_SATURDAY, ALL_SOULS,
            ),
            ungraded,
        )
        assertTrue(p0.all { it.grade == null || it.grade in setOf(SOLEMNITY, FEAST, MEMORIAL) })
    }

    @Test
    fun fixedDatesAreValidAndNeverFebruary29() {
        for (entry in catalog.entries) {
            val rule = entry.date as? DateRule.Fixed ?: continue
            assertTrue(!(rule.month == 2 && rule.day == 29), "${entry.id}")
            LocalDate(2027, rule.month, rule.day) // throws when invalid in a common year
        }
    }

    @Test
    fun ranksFollowGradeSourceAndPerson() {
        fun rank(id: CelebrationId) = assertNotNull(catalog.byId[id]).rank
        assertEquals(LiturgicalRank.PROPER_SOLEMNITY, rank(CelebrationId.KOREAN_MARTYRS))
        assertEquals(KOREA, catalog.byId.getValue(CelebrationId.KOREAN_MARTYRS).source)
        assertEquals(SOLEMNITY, catalog.byId.getValue(CelebrationId.KOREAN_MARTYRS).grade)
        assertEquals(LiturgicalRank.PROPER_MEMORIAL, rank(CelebrationId.PAUL_YUN_JI_CHUNG_AND_COMPANIONS))
        assertEquals(LiturgicalRank.SOLEMNITY, rank(ALL_SOULS))
        assertEquals(LiturgicalRank.SOLEMNITY, rank(CelebrationId.IMMACULATE_CONCEPTION)) // 12/8: no rank change in Korea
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

    @Test
    fun coloursFollowGirm346() {
        // [oracle] romcal 3.0.0-dev.140 agrees on date, grade and colour of all 99 fixed GRC rows; LitCal 5.7 agrees on
        // 97 — it still has Mary Magdalene as a memorial (feast since the 2016 decree) and 9/20 in white (martyrs are
        // red, GIRM 346; CBCK [홍]) (checked 2026-10-03).
        val red = setOf(
            // apostles and evangelists except John, martyrs, Passion, Exaltation, Pentecost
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
            val expected = when (entry.id) {
                in red -> RED
                in violet -> VIOLET
                else -> WHITE
            }
            assertEquals(expected, entry.color, "${entry.id}")
        }
    }
}
