package io.github.sooppark.oratio.core.liturgy

/**
 * 하루의 전례색(GIRM 346; docs/04 §7-5).
 *
 * UI 강조색으로 바꾸는 일은 호출하는 쪽(`shared`)이 한다. 이 모듈은 테마를 모른다.
 */
enum class LiturgicalColor {
    /** 녹색 — 연중 시기. */
    GREEN,

    /** 자색 — 대림 시기와 사순 시기. 임시로 성토요일도 포함한다(docs/04 §7-5, 검토 중). */
    VIOLET,

    /**
     * 장미색 — 대림 제3주일과 사순 제4주일에 선택할 수 있다. 엔진은 이 색을 내지 않고 그 주일에 [VIOLET]을 쓴다
     * (research ③은 CBCK 2026 매일미사가 사순 제4주일을 자색으로 표시한다고 보고한다. 사람이 아직
     * 대조하지 않았다, docs/04 §8-4).
     */
    ROSE,

    /** 백색 — 성탄 시기와 부활 시기, 성목요일. */
    WHITE,

    /** 홍색 — 성지 주일, 성금요일, 성령 강림 대축일. */
    RED,
}
