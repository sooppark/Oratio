package io.github.sooppark.oratio.core.liturgy

/** 기원 미사나 신심 미사가 하루에 놓이는 방식: 그날의 전례일을 대체하지 않는다. */
enum class VotiveKind {
    /** 그날의 미사 대신 드릴 수 있다(설 기원 미사, 한가위 수확 감사 미사). */
    OPTIONAL_VOTIVE,

    /** 주교단의 결정으로 장엄하게 드리는 신심 미사(7/5, docs/04 §7-9). */
    DEVOTIONAL,
}

/** 한국 교회의 기원 미사와 신심 미사. [key]는 저장된다. 추가만 하고 이름은 바꾸지 않는다. */
enum class VotiveMassId(val key: String) {
    /** 설(음력 1/1) — 새해 기원 미사. */
    SEOLLAL("seollal"),

    /** 한가위(음력 8/15) — 수확 감사 미사. */
    CHUSEOK("chuseok"),

    /** 7/5 한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 신심 미사 (2019 CBCK 결정, 대축일 아님). */
    ANDREW_KIM_TAEGON_DEVOTIONAL("andrew_kim_taegon_devotional"),
}

/** 그날 고유의 전례 외에 드릴 수 있는(7/5는 드리는) 기원 미사나 신심 미사. */
data class VotiveMass(val id: VotiveMassId, val kind: VotiveKind, val color: LiturgicalColor)
