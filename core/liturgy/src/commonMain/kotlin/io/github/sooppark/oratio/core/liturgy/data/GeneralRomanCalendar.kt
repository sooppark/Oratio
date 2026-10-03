package io.github.sooppark.oratio.core.liturgy.data

import io.github.sooppark.oratio.core.liturgy.CalendarSource.GENERAL_ROMAN
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade
import io.github.sooppark.oratio.core.liturgy.CelebrationId
import io.github.sooppark.oratio.core.liturgy.CelebrationId.*
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.RED
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.VIOLET
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor.WHITE
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank

/**
 * General Roman Calendar (보편 전례력), P0 rows: the fixed solemnities, All Souls, the feasts and the obligatory
 * memorials (Roman Missal 2002/2008 with later decrees up to 2021: Mary Magdalene a feast (2016), Martha, Mary and
 * Lazarus (2021)). Colours per GIRM 346.
 *
 * [oracle] Dates, grades and colours of all 99 rows agree with romcal 3.0.0-dev.140 (general-roman); LitCal API 5.7
 * agrees on 97 — it keeps Mary Magdalene a memorial and 9/20 white (checked 2026-10-03, docs/07 §A).
 * P1 adds the optional memorials as rows with `tier = Tier.P1`.
 */
internal val GeneralRomanCalendar: List<CalendarEntry> = listOf(
    // 1월
    memorial(BASIL_AND_GREGORY, 1, 2, WHITE),
    memorial(ANTHONY_ABBOT, 1, 17, WHITE),
    memorial(AGNES, 1, 21, RED),
    memorial(FRANCIS_DE_SALES, 1, 24, WHITE),
    feast(CONVERSION_OF_PAUL, 1, 25, WHITE),
    memorial(TIMOTHY_AND_TITUS, 1, 26, WHITE),
    memorial(THOMAS_AQUINAS, 1, 28, WHITE),
    memorial(JOHN_BOSCO, 1, 31, WHITE),

    // 2월
    feast(PRESENTATION_OF_THE_LORD, 2, 2, WHITE, Person.LORD),
    memorial(AGATHA, 2, 5, RED),
    memorial(PAUL_MIKI_AND_COMPANIONS, 2, 6, RED),
    memorial(SCHOLASTICA, 2, 10, WHITE),
    memorial(CYRIL_AND_METHODIUS, 2, 14, WHITE),
    feast(CHAIR_OF_PETER, 2, 22, WHITE),
    memorial(POLYCARP, 2, 23, RED),

    // 3월
    memorial(PERPETUA_AND_FELICITY, 3, 7, RED),
    solemnity(JOSEPH, 3, 19, WHITE),
    solemnity(ANNUNCIATION, 3, 25, WHITE, Person.LORD),

    // 4월
    memorial(JOHN_BAPTIST_DE_LA_SALLE, 4, 7, WHITE),
    memorial(STANISLAUS, 4, 11, RED),
    feast(MARK, 4, 25, RED),
    memorial(CATHERINE_OF_SIENA, 4, 29, WHITE),

    // 5월
    memorial(ATHANASIUS, 5, 2, WHITE),
    feast(PHILIP_AND_JAMES, 5, 3, RED),
    feast(MATTHIAS, 5, 14, RED),
    memorial(PHILIP_NERI, 5, 26, WHITE),
    feast(VISITATION, 5, 31, WHITE, Person.MARY),

    // 6월
    memorial(JUSTIN, 6, 1, RED),
    memorial(CHARLES_LWANGA_AND_COMPANIONS, 6, 3, RED),
    memorial(BONIFACE, 6, 5, RED),
    memorial(BARNABAS, 6, 11, RED),
    memorial(ANTHONY_OF_PADUA, 6, 13, WHITE),
    memorial(ALOYSIUS_GONZAGA, 6, 21, WHITE),
    solemnity(NATIVITY_OF_JOHN_THE_BAPTIST, 6, 24, WHITE),
    memorial(IRENAEUS, 6, 28, RED),
    solemnity(PETER_AND_PAUL, 6, 29, RED),

    // 7월
    feast(THOMAS, 7, 3, RED),
    memorial(BENEDICT, 7, 11, WHITE),
    memorial(BONAVENTURE, 7, 15, WHITE),
    feast(MARY_MAGDALENE, 7, 22, WHITE),
    feast(JAMES, 7, 25, RED),
    memorial(JOACHIM_AND_ANNE, 7, 26, WHITE),
    memorial(MARTHA_MARY_AND_LAZARUS, 7, 29, WHITE),
    memorial(IGNATIUS_OF_LOYOLA, 7, 31, WHITE),

    // 8월
    memorial(ALPHONSUS_LIGUORI, 8, 1, WHITE),
    memorial(JOHN_VIANNEY, 8, 4, WHITE),
    feast(TRANSFIGURATION, 8, 6, WHITE, Person.LORD),
    memorial(DOMINIC, 8, 8, WHITE),
    feast(LAWRENCE, 8, 10, RED),
    memorial(CLARE, 8, 11, WHITE),
    memorial(MAXIMILIAN_KOLBE, 8, 14, RED),
    solemnity(ASSUMPTION, 8, 15, WHITE, Person.MARY),
    memorial(BERNARD, 8, 20, WHITE),
    memorial(PIUS_X, 8, 21, WHITE),
    memorial(QUEENSHIP_OF_MARY, 8, 22, WHITE, Person.MARY),
    feast(BARTHOLOMEW, 8, 24, RED),
    memorial(MONICA, 8, 27, WHITE),
    memorial(AUGUSTINE, 8, 28, WHITE),
    memorial(PASSION_OF_JOHN_THE_BAPTIST, 8, 29, RED),

    // 9월
    memorial(GREGORY_THE_GREAT, 9, 3, WHITE),
    feast(NATIVITY_OF_MARY, 9, 8, WHITE, Person.MARY),
    memorial(JOHN_CHRYSOSTOM, 9, 13, WHITE),
    feast(EXALTATION_OF_THE_HOLY_CROSS, 9, 14, RED, Person.LORD),
    memorial(OUR_LADY_OF_SORROWS, 9, 15, WHITE, Person.MARY),
    memorial(CORNELIUS_AND_CYPRIAN, 9, 16, RED),
    memorial(KOREAN_MARTYRS, 9, 20, RED),
    feast(MATTHEW, 9, 21, RED),
    memorial(PIO_OF_PIETRELCINA, 9, 23, WHITE),
    memorial(VINCENT_DE_PAUL, 9, 27, WHITE),
    feast(ARCHANGELS, 9, 29, WHITE),
    memorial(JEROME, 9, 30, WHITE),

    // 10월
    memorial(THERESE_OF_THE_CHILD_JESUS, 10, 1, WHITE),
    memorial(GUARDIAN_ANGELS, 10, 2, WHITE),
    memorial(FRANCIS_OF_ASSISI, 10, 4, WHITE),
    memorial(OUR_LADY_OF_THE_ROSARY, 10, 7, WHITE, Person.MARY),
    memorial(TERESA_OF_AVILA, 10, 15, WHITE),
    memorial(IGNATIUS_OF_ANTIOCH, 10, 17, RED),
    feast(LUKE, 10, 18, RED),
    feast(SIMON_AND_JUDE, 10, 28, RED),

    // 11월
    solemnity(ALL_SAINTS, 11, 1, WHITE),
    CalendarEntry(ALL_SOULS, null, VIOLET, GENERAL_ROMAN, Person.SAINT, DateRule.Fixed(11, 2), rankOverride = LiturgicalRank.SOLEMNITY),
    memorial(CHARLES_BORROMEO, 11, 4, WHITE),
    feast(DEDICATION_OF_THE_LATERAN_BASILICA, 11, 9, WHITE, Person.LORD),
    memorial(LEO_THE_GREAT, 11, 10, WHITE),
    memorial(MARTIN_OF_TOURS, 11, 11, WHITE),
    memorial(JOSAPHAT, 11, 12, RED),
    memorial(ELIZABETH_OF_HUNGARY, 11, 17, WHITE),
    memorial(PRESENTATION_OF_MARY, 11, 21, WHITE, Person.MARY),
    memorial(CECILIA, 11, 22, RED),
    memorial(ANDREW_DUNG_LAC_AND_COMPANIONS, 11, 24, RED),
    feast(ANDREW, 11, 30, RED),

    // 12월
    memorial(FRANCIS_XAVIER, 12, 3, WHITE),
    memorial(AMBROSE, 12, 7, WHITE),
    solemnity(IMMACULATE_CONCEPTION, 12, 8, WHITE, Person.MARY),
    memorial(LUCY, 12, 13, RED),
    memorial(JOHN_OF_THE_CROSS, 12, 14, WHITE),
    feast(STEPHEN, 12, 26, RED),
    feast(JOHN_APOSTLE, 12, 27, WHITE),
    feast(HOLY_INNOCENTS, 12, 28, RED),
)

private fun solemnity(id: CelebrationId, month: Int, day: Int, color: LiturgicalColor, person: Person = Person.SAINT) =
    fixed(id, CelebrationGrade.SOLEMNITY, month, day, color, person)

private fun feast(id: CelebrationId, month: Int, day: Int, color: LiturgicalColor, person: Person = Person.SAINT) =
    fixed(id, CelebrationGrade.FEAST, month, day, color, person)

private fun memorial(id: CelebrationId, month: Int, day: Int, color: LiturgicalColor, person: Person = Person.SAINT) =
    fixed(id, CelebrationGrade.MEMORIAL, month, day, color, person)

private fun fixed(id: CelebrationId, grade: CelebrationGrade, month: Int, day: Int, color: LiturgicalColor, person: Person) =
    CalendarEntry(id, grade, color, GENERAL_ROMAN, person, DateRule.Fixed(month, day))
