package io.github.sooppark.oratio.core.liturgy

/**
 * 한국 교회의 성월(docs/04 §7-10). 글과 권하는 기도문에만 쓰며, 전례색이나 테마는 바꾸지 않는다(docs/03 §3-4).
 */
enum class DevotionMonth(internal val month: Int) {
    /** 3월 성 요셉 성월. */
    ST_JOSEPH(3),

    /** 5월 성모 성월. */
    MARY(5),

    /** 6월 예수 성심 성월. */
    SACRED_HEART(6),

    /** 9월 순교자 성월. */
    MARTYRS(9),

    /** 10월 묵주 기도 성월. */
    ROSARY(10),

    /** 11월 위령 성월. */
    HOLY_SOULS(11),
    ;

    internal companion object {
        fun of(month: Int): DevotionMonth? = entries.firstOrNull { it.month == month }
    }
}
