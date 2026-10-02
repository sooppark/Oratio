package io.github.sooppark.oratio.core.liturgy

/**
 * Season of the liturgical year (전례 시기), resolved per calendar date (docs/04 §7-4).
 *
 * The Easter Triduum is modelled as its own season on a whole-day basis: Holy Thursday to
 * Holy Saturday. Easter Sunday is the first day of [EASTER].
 */
enum class LiturgicalSeason {
    /** 대림 — Advent Sunday I to December 24. */
    ADVENT,

    /** 성탄 — December 25 to the Baptism of the Lord in the following January, inclusive. */
    CHRISTMAS,

    /** 연중 — the day after the Baptism of the Lord to Shrove Tuesday, and Pentecost Monday to the eve of Advent. */
    ORDINARY,

    /** 사순 — Ash Wednesday to Wednesday of Holy Week. */
    LENT,

    /** 파스카 성삼일 — Holy Thursday to Holy Saturday (whole days; see docs/04 §7-4). */
    TRIDUUM,

    /** 부활 — Easter Sunday to Pentecost Sunday, inclusive. */
    EASTER,
}
