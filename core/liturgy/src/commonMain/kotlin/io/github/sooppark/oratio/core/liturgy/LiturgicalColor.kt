package io.github.sooppark.oratio.core.liturgy

/**
 * Liturgical colour (전례색) of a day (GIRM 346; docs/04 §7-5).
 *
 * Mapping to a UI accent is the caller's job (`shared`); this module knows nothing about themes.
 */
enum class LiturgicalColor {
    /** 녹색 — Ordinary Time. */
    GREEN,

    /** 자색 — Advent and Lent; provisionally also Holy Saturday (docs/04 §7-5, under review). */
    VIOLET,

    /**
     * 장미색 — optional on Advent III and Lent IV. Never produced by the engine, which uses [VIOLET]
     * on those Sundays (research ③ reports that the CBCK 2026 매일미사 marks Lent IV violet; not yet
     * compared by a person, docs/04 §8-4).
     */
    ROSE,

    /** 백색 — Christmas and Easter seasons, Holy Thursday. */
    WHITE,

    /** 홍색 — Palm Sunday, Good Friday, Pentecost. */
    RED,
}
