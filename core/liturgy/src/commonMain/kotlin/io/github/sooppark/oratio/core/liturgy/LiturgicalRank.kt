package io.github.sooppark.oratio.core.liturgy

/**
 * Precedence of liturgical days: the table of UNLY 59 (CBCK '전례력의 이해' 13 levels, docs/04 §7-8).
 * The lower the [level], the higher the precedence. The declaration order is pinned by a test.
 */
enum class LiturgicalRank {
    /** 1 — Paschal Triduum (Holy Thursday to Holy Saturday, whole days; docs/04 §7-4) and Easter Sunday. */
    TRIDUUM,

    /**
     * 2 — Christmas, Epiphany, Ascension, Pentecost; Sundays of Advent, Lent and Easter; Ash Wednesday;
     * Monday to Wednesday of Holy Week; the days within the Easter octave.
     */
    PRINCIPAL,

    /** 3 — solemnities of the General Roman Calendar, and All Souls. */
    SOLEMNITY,

    /** 4 — proper solemnities (Korea: 9/20 Korean Martyrs). */
    PROPER_SOLEMNITY,

    /** 5 — feasts of the Lord of the General Roman Calendar. */
    FEAST_OF_THE_LORD,

    /** 6 — Sundays of the Christmas season and of Ordinary Time. */
    SUNDAY,

    /** 7 — feasts of the Blessed Virgin Mary and of the saints of the General Roman Calendar. */
    FEAST,

    /** 8 — proper feasts (none for Korea in P0). */
    PROPER_FEAST,

    /** 9 — Advent weekdays December 17–24, the days within the Christmas octave, Lent weekdays. */
    PRIVILEGED_WEEKDAY,

    /** 10 — obligatory memorials of the General Roman Calendar. */
    MEMORIAL,

    /** 11 — proper obligatory memorials (Korea: 5/29). */
    PROPER_MEMORIAL,

    /** 12 — optional memorials (P1; not emitted in P0). */
    OPTIONAL_MEMORIAL,

    /** 13 — every other weekday. */
    WEEKDAY,
    ;

    /** Position in the UNLY 59 table, 1 (highest) to 13. */
    val level: Int get() = ordinal + 1

    /**
     * True for levels 1–8 (feasts and above, including the privileged Sundays and days). These days own the
     * theme accent; memorials and weekdays keep the season colour (docs/03 §3-3, docs/04 §7-5).
     */
    val isFeastOrHigher: Boolean get() = level <= PROPER_FEAST.level
}
