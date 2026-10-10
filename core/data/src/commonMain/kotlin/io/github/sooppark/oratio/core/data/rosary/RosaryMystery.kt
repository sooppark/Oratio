package io.github.sooppark.oratio.core.data.rosary

import kotlinx.datetime.DayOfWeek

/**
 * 묵주기도의 네 신비 묶음. F2 묵주기도(요일별 오늘의 묶음)와 F3 54일·9일기도(기도 주기의 날마다 한 묶음)가
 * 함께 쓴다. [storageId]가 설정과 기록에 저장되는 값이며 순서값(ordinal)은 저장하지 않는다.
 */
enum class RosaryMystery(val storageId: String) {
    JOYFUL("joyful"),
    LUMINOUS("luminous"),
    SORROWFUL("sorrowful"),
    GLORIOUS("glorious"),
    ;

    companion object {
        /**
         * [day]에 보통 바치는 묶음(Rosarium Virginis Mariae 38, docs/02 §8-3):
         * 월·토 환희, 화·금 고통, 수·일 영광, 목 빛.
         */
        fun forWeekday(day: DayOfWeek): RosaryMystery = when (day) {
            DayOfWeek.MONDAY, DayOfWeek.SATURDAY -> JOYFUL
            DayOfWeek.TUESDAY, DayOfWeek.FRIDAY -> SORROWFUL
            DayOfWeek.WEDNESDAY, DayOfWeek.SUNDAY -> GLORIOUS
            DayOfWeek.THURSDAY -> LUMINOUS
        }

        /** [storageId]로 저장된 묶음. 이 버전이 모르는 id이면 null. */
        fun fromStorageId(storageId: String): RosaryMystery? = entries.firstOrNull { it.storageId == storageId }
    }
}
