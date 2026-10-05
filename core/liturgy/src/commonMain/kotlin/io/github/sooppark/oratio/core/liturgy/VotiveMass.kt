package io.github.sooppark.oratio.core.liturgy

/** How a votive or devotional Mass sits on a day: it never replaces the day's celebration. */
enum class VotiveKind {
    /** May be said instead of the day's Mass (설 기원 미사, 한가위 수확 감사 미사). */
    OPTIONAL_VOTIVE,

    /** A devotional Mass celebrated solemnly by decision of the bishops (7/5, docs/04 §7-9). */
    DEVOTIONAL,
}

/** Votive and devotional Masses of the Church in Korea. [key] is persisted: append-only, never renamed. */
enum class VotiveMassId(val key: String) {
    /** 설 (lunar 1/1) — 새해 기원 미사. */
    SEOLLAL("seollal"),

    /** 한가위 (lunar 8/15) — 수확 감사 미사. */
    CHUSEOK("chuseok"),

    /** 7/5 한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 신심 미사 (2019 CBCK decision; not a solemnity). */
    ANDREW_KIM_TAEGON_DEVOTIONAL("andrew_kim_taegon_devotional"),
}

/** A votive or devotional Mass that may be (or, for 7/5, is) celebrated on a day, besides the day's own liturgy. */
data class VotiveMass(val id: VotiveMassId, val kind: VotiveKind, val color: LiturgicalColor)
