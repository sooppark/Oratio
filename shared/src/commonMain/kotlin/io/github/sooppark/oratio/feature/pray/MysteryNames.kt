package io.github.sooppark.oratio.feature.pray

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery

/** The Korean name of a set of mysteries, as both F2 묵주기도 and F3 54일·9일기도 show it. */
internal val RosaryMystery.displayName: String
    get() = when (this) {
        RosaryMystery.JOYFUL -> "환희의 신비"
        RosaryMystery.LUMINOUS -> "빛의 신비"
        RosaryMystery.SORROWFUL -> "고통의 신비"
        RosaryMystery.GLORIOUS -> "영광의 신비"
    }
