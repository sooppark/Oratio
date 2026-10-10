package io.github.sooppark.oratio.core.data.novena

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery

/**
 * F3이 추적하는 두 가지 기도(docs/02 §8-4, docs/04 §9-2). [storageId]가 데이터베이스에 저장되는 값이며
 * 순서값(ordinal)은 저장하지 않는다.
 *
 * @property length 일수.
 * @property phaseLength 감사가 시작되기 전 청원의 일수. 단계가 없으면 null.
 */
enum class NovenaKind(val storageId: String, val length: Int, val phaseLength: Int?) {
    /** 54일기도: 청원 27일 + 감사 27일, 하루에 묵주기도(5단) 한 번. */
    FIFTY_FOUR("rosary54", 54, 27),

    /** 9일기도: 9일, 단계 없음(잠정 P5). */
    NINE("novena9", 9, null),
    ;

    /** 이 종류의 기도가 쓸 수 있는 신비 주기. 54일기도는 항상 묵주기도다. */
    val allowedCycles: List<MysteryCycle>
        get() = when (this) {
            FIFTY_FOUR -> listOf(MysteryCycle.THREE_DAY, MysteryCycle.FOUR_DAY)
            NINE -> listOf(MysteryCycle.NONE, MysteryCycle.THREE_DAY, MysteryCycle.FOUR_DAY)
        }

    /** 미리 선택되는 주기: 54일기도는 3일 주기, 9일기도는 없음(잠정 P4). */
    val defaultCycle: MysteryCycle
        get() = when (this) {
            FIFTY_FOUR -> MysteryCycle.THREE_DAY
            NINE -> MysteryCycle.NONE
        }

    companion object {
        /** [storageId]로 저장된 종류. 이 버전이 모르는 id이면 null. */
        fun fromStorageId(storageId: String): NovenaKind? = entries.firstOrNull { it.storageId == storageId }
    }
}

/**
 * 어느 날 어느 신비 묶음을 바치는지. 기도를 시작할 때 고르며 이후 바꾸지 않는다. [FOUR_DAY]의 순서와
 * 27/28일 경계에서 이어지는 방식에는 공식 규칙이 없다(docs/02 §8-4). 잠정 P1–P3이며
 * [NovenaSchedule.mysteryOf]에 격리돼 있다.
 */
enum class MysteryCycle(val storageId: String, val sets: List<RosaryMystery>) {
    /** 환희 → 고통 → 영광, 원래의 주기(27 = 3 × 9). */
    THREE_DAY("three", listOf(RosaryMystery.JOYFUL, RosaryMystery.SORROWFUL, RosaryMystery.GLORIOUS)),

    /** 환희 → 빛 → 고통 → 영광(잠정 P1: 묵주기도에서 신비의 순서). */
    FOUR_DAY("four", listOf(RosaryMystery.JOYFUL, RosaryMystery.LUMINOUS, RosaryMystery.SORROWFUL, RosaryMystery.GLORIOUS)),

    /** 신비 안내 없음(묵주기도가 아닌 9일기도). */
    NONE("none", emptyList()),
    ;

    companion object {
        /** [storageId]로 저장된 주기. 이 버전이 모르는 id이면 null. */
        fun fromStorageId(storageId: String): MysteryCycle? = entries.firstOrNull { it.storageId == storageId }
    }
}

/** 54일기도의 청원(1–27일)과 감사(28–54일). */
enum class NovenaPhase { PETITION, THANKSGIVING }

/**
 * 하루를 어떻게 기도했는지.
 *
 * - [ON_DAY]: 계획된 날짜에 했다. 그날 체크했거나 나중에 "그날 바쳤어요"로 표시했다.
 * - [MAKEUP]: 보충. 나중의 기도일에 했으며, 그 날짜를 기록과 함께 저장한다.
 */
enum class RecordKind(val storageId: String) {
    ON_DAY("on_day"),
    MAKEUP("makeup"),
    ;

    companion object {
        /** [storageId]로 저장된 종류. 이 버전이 모르는 id이면 null. */
        fun fromStorageId(storageId: String): RecordKind? = entries.firstOrNull { it.storageId == storageId }
    }
}

/**
 * 기도일 기준으로 9일·54일기도의 하루가 어떻게 보이는지(docs/02 §8-4: 완료·보충·미완료·예정,
 * 그리고 가져옴과 오늘).
 */
enum class NovenaDayStatus {
    /** 계획된 날짜에 기도했다(완료). */
    DONE,

    /** 나중에 보충으로 기도했다(보충). */
    MADE_UP,

    /** 기도를 앱으로 가져오기 전에 기도했다(가져옴). */
    IMPORTED,

    /** 기도일 이전에 계획됐고 기록이 없다(미완료). */
    MISSED,

    /** 기도일에 계획됐고 아직 기록이 없다(오늘). */
    TODAY,

    /** 기도일 이후에 계획됐다(예정). */
    UPCOMING,
}
