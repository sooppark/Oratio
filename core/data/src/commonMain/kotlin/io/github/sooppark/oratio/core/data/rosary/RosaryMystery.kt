package io.github.sooppark.oratio.core.data.rosary

import kotlinx.datetime.DayOfWeek

/**
 * The four sets of mysteries of the rosary. Shared by F2 묵주기도 (today's set by weekday) and
 * F3 54일·9일기도 (a set per day of the novena's cycle). [storageId] is what settings and records
 * store; never the ordinal.
 */
enum class RosaryMystery(val storageId: String) {
    JOYFUL("joyful"),
    LUMINOUS("luminous"),
    SORROWFUL("sorrowful"),
    GLORIOUS("glorious"),
    ;

    companion object {
        /**
         * The set usually prayed on [day] (Rosarium Virginis Mariae 38, docs/02 §8-3):
         * 월·토 환희, 화·금 고통, 수·일 영광, 목 빛.
         */
        fun forWeekday(day: DayOfWeek): RosaryMystery = when (day) {
            DayOfWeek.MONDAY, DayOfWeek.SATURDAY -> JOYFUL
            DayOfWeek.TUESDAY, DayOfWeek.FRIDAY -> SORROWFUL
            DayOfWeek.WEDNESDAY, DayOfWeek.SUNDAY -> GLORIOUS
            DayOfWeek.THURSDAY -> LUMINOUS
        }

        /** The set stored under [storageId], or null for an id this version does not know. */
        fun fromStorageId(storageId: String): RosaryMystery? = entries.firstOrNull { it.storageId == storageId }
    }
}
