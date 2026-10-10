package io.github.sooppark.oratio.core.data.time

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus

/**
 * 기도일 규칙(docs/04 §6-2): 경계(기본 03:00) 전에 한 기도는 전날에 속한다.
 */
object PrayerDay {
    /**
     * 현지 벽시계 [dateTime]의 기도일. 순간에서 시간을 빼지 않고 현지 시각을 비교하므로 서머타임 전환이
     * 기도를 엉뚱한 날로 옮기지 않는다: 02:59 → 전날, 03:00 → 그날(경계 03:00).
     */
    fun of(dateTime: LocalDateTime, boundary: LocalTime): LocalDate =
        if (dateTime.time < boundary) dateTime.date.minus(ONE_DAY) else dateTime.date

    private val ONE_DAY = DatePeriod(days = 1)
}
