package io.github.sooppark.oratio.feature.pray

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery

/** 신비 묶음의 한국어 이름. F2 묵주기도와 F3 54일·9일기도가 같은 이름으로 보인다. */
internal val RosaryMystery.displayName: String
    get() = when (this) {
        RosaryMystery.JOYFUL -> "환희의 신비"
        RosaryMystery.LUMINOUS -> "빛의 신비"
        RosaryMystery.SORROWFUL -> "고통의 신비"
        RosaryMystery.GLORIOUS -> "영광의 신비"
    }
