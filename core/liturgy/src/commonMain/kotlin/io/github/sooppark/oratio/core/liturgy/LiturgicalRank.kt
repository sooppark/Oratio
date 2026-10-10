package io.github.sooppark.oratio.core.liturgy

/**
 * 전례일의 우선 순위: UNLY 59의 표(CBCK '전례력의 이해' 13단계, docs/04 §7-8).
 * [level]이 낮을수록 우선한다. 선언 순서는 테스트로 고정한다.
 */
enum class LiturgicalRank {
    /** 1 — 파스카 성삼일(성목요일~성토요일, 하루 전체, docs/04 §7-4)과 부활 주일. */
    TRIDUUM,

    /**
     * 2 — 성탄, 공현, 승천, 성령 강림. 대림·사순·부활 시기의 주일. 재의 수요일.
     * 성주간 월~수요일. 부활 팔일 축제 안의 날.
     */
    PRINCIPAL,

    /** 3 — 보편 전례력의 대축일과 위령의 날. */
    SOLEMNITY,

    /** 4 — 고유 대축일(한국: 9/20 한국 순교 성인). */
    PROPER_SOLEMNITY,

    /** 5 — 보편 전례력의 주님 축일. */
    FEAST_OF_THE_LORD,

    /** 6 — 성탄 시기와 연중 시기의 주일. */
    SUNDAY,

    /** 7 — 보편 전례력의 성모 마리아와 성인 축일. */
    FEAST,

    /** 8 — 고유 축일(P0에서 한국은 없음). */
    PROPER_FEAST,

    /** 9 — 12월 17~24일의 대림 평일, 성탄 팔일 축제 안의 날, 사순 평일. */
    PRIVILEGED_WEEKDAY,

    /** 10 — 보편 전례력의 의무 기념일. */
    MEMORIAL,

    /** 11 — 고유 의무 기념일(한국: 5/29). */
    PROPER_MEMORIAL,

    /** 12 — 선택 기념일(P1, P0에서는 내지 않는다). */
    OPTIONAL_MEMORIAL,

    /** 13 — 그 밖의 모든 평일. */
    WEEKDAY,
    ;

    /** UNLY 59 표에서의 위치. 1(가장 높음)에서 13까지. */
    val level: Int get() = ordinal + 1

    /**
     * 1~8단계(축일 이상, 우선 주일과 우선일 포함)이면 true다. 이런 날이 테마 강조색을 가지며,
     * 기념일과 평일은 시기 색을 유지한다(docs/03 §3-3, docs/04 §7-5).
     */
    val isFeastOrHigher: Boolean get() = level <= PROPER_FEAST.level
}
