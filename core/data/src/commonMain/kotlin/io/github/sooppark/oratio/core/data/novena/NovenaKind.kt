package io.github.sooppark.oratio.core.data.novena

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery

/**
 * The two novenas F3 tracks (docs/02 §8-4, docs/04 §9-2). [storageId] is what the database
 * stores; never the ordinal.
 *
 * @property length number of days.
 * @property phaseLength days of 청원 before 감사 begins, or null when the novena has no phases.
 */
enum class NovenaKind(val storageId: String, val length: Int, val phaseLength: Int?) {
    /** 54일기도: 청원 27일 + 감사 27일, a rosary (5 decades) a day. */
    FIFTY_FOUR("rosary54", 54, 27),

    /** 9일기도: nine days, no phases (provisional P5). */
    NINE("novena9", 9, null),
    ;

    /** Mystery cycles a novena of this kind may use. The 54-day novena is always a rosary. */
    val allowedCycles: List<MysteryCycle>
        get() = when (this) {
            FIFTY_FOUR -> listOf(MysteryCycle.THREE_DAY, MysteryCycle.FOUR_DAY)
            NINE -> listOf(MysteryCycle.NONE, MysteryCycle.THREE_DAY, MysteryCycle.FOUR_DAY)
        }

    /** Preselected cycle: 3일 주기 for the 54-day novena, none for the 9-day one (provisional P4). */
    val defaultCycle: MysteryCycle
        get() = when (this) {
            FIFTY_FOUR -> MysteryCycle.THREE_DAY
            NINE -> MysteryCycle.NONE
        }

    companion object {
        /** The kind stored under [storageId], or null for an id this version does not know. */
        fun fromStorageId(storageId: String): NovenaKind? = entries.firstOrNull { it.storageId == storageId }
    }
}

/**
 * Which set of mysteries is prayed on which day. Chosen when the novena starts and never changed
 * afterwards. The order of [FOUR_DAY] and how it meets the 27/28 boundary have no official rule
 * (docs/02 §8-4): provisional P1–P3, isolated in [NovenaSchedule.mysteryOf].
 */
enum class MysteryCycle(val storageId: String, val sets: List<RosaryMystery>) {
    /** 환희 → 고통 → 영광, the original cycle (27 = 3 × 9). */
    THREE_DAY("three", listOf(RosaryMystery.JOYFUL, RosaryMystery.SORROWFUL, RosaryMystery.GLORIOUS)),

    /** 환희 → 빛 → 고통 → 영광 (provisional P1: the order of the mysteries in the rosary). */
    FOUR_DAY("four", listOf(RosaryMystery.JOYFUL, RosaryMystery.LUMINOUS, RosaryMystery.SORROWFUL, RosaryMystery.GLORIOUS)),

    /** No mystery guidance (a 9-day novena that is not a rosary). */
    NONE("none", emptyList()),
    ;

    companion object {
        /** The cycle stored under [storageId], or null for an id this version does not know. */
        fun fromStorageId(storageId: String): MysteryCycle? = entries.firstOrNull { it.storageId == storageId }
    }
}

/** 청원 (days 1–27) and 감사 (days 28–54) of the 54-day novena. */
enum class NovenaPhase { PETITION, THANKSGIVING }

/**
 * How a day was prayed.
 *
 * - [ON_DAY]: on its planned date — ticked that day, or marked later as "그날 바쳤어요".
 * - [MAKEUP]: 보충 — prayed on a later prayer day, which is stored with the record.
 */
enum class RecordKind(val storageId: String) {
    ON_DAY("on_day"),
    MAKEUP("makeup"),
    ;

    companion object {
        /** The kind stored under [storageId], or null for an id this version does not know. */
        fun fromStorageId(storageId: String): RecordKind? = entries.firstOrNull { it.storageId == storageId }
    }
}

/**
 * What one day of a novena looks like on a given prayer day (docs/02 §8-4: 완료·보충·미완료·예정,
 * plus 가져옴 and 오늘).
 */
enum class NovenaDayStatus {
    /** Prayed on its planned date (완료). */
    DONE,

    /** Prayed later as a make-up (보충). */
    MADE_UP,

    /** Prayed before the novena was brought into the app (가져옴). */
    IMPORTED,

    /** Planned before the prayer day and not recorded (미완료). */
    MISSED,

    /** Planned on the prayer day and not recorded yet (오늘). */
    TODAY,

    /** Planned after the prayer day (예정). */
    UPCOMING,
}
