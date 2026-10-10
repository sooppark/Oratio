package io.github.sooppark.oratio.core.data.novena

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * 이어 가기(continue): 지금부터 [fromDay]일째가 [newDate]에 놓이고, 이후의 모든 날이 하루씩 뒤따른다.
 * [seq]는 한 기도의 이동 순서를 정한다(나중 이동이 이긴다).
 */
data class NovenaShift(val seq: Int, val fromDay: Int, val newDate: LocalDate)

/**
 * F3의 유일한 날짜·신비 계산. 순수 함수다.
 *
 * S에 시작하는 기도의 n일째는 S + (n − 1)일에 놓인다. 이동은 `fromDay`일째와 그 뒤 모두를 옮기고,
 * 그 앞의 날들은 날짜를 그대로 둔다. 단계와 신비는 날짜가 아니라 일차에만 달려 있으므로, 이동해도
 * 신비의 순서는 유지된다.
 */
object NovenaSchedule {

    /** [shifts]를 적용한 1..[length]일째 모든 날의 계획 날짜(인덱스 0 = 1일째). */
    fun plannedDates(start: LocalDate, shifts: List<NovenaShift>, length: Int): List<LocalDate> {
        require(length > 0) { "length must be positive: $length" }
        return List(length) { index -> plannedDate(start, shifts, index + 1) }
    }

    /**
     * [day](1부터)의 계획 날짜: 시작 + (day − 1)일. 이동이 그 날에 미치면 `fromDay` ≤ [day]인 가장 나중
     * 이동([NovenaShift.seq]가 가장 높은 것)의 날짜에서 이어 센다.
     */
    fun plannedDate(start: LocalDate, shifts: List<NovenaShift>, day: Int): LocalDate {
        require(day >= 1) { "day must be at least 1: $day" }
        val shift = shifts.filter { it.fromDay <= day }.maxByOrNull { it.seq }
        return if (shift == null) {
            start.plus(day - 1, DateTimeUnit.DAY)
        } else {
            shift.newDate.plus(day - shift.fromDay, DateTimeUnit.DAY)
        }
    }

    /**
     * 계획 날짜가 [date]인 날. 시작 전이거나 끝난 뒤이거나 이동으로 비게 된 날짜이면 null.
     * [plannedDates]는 엄격하게 증가해야 한다(구성상 그렇다).
     */
    fun dayOn(plannedDates: List<LocalDate>, date: LocalDate): Int? {
        val index = plannedDates.binarySearch(date)
        return if (index >= 0) index + 1 else null
    }

    /** [day]의 청원 또는 감사. 단계가 없는 기도는 null. */
    fun phaseOf(kind: NovenaKind, day: Int): NovenaPhase? = kind.phaseLength?.let { petitionDays ->
        if (day <= petitionDays) NovenaPhase.PETITION else NovenaPhase.THANKSGIVING
    }

    /**
     * [day]의 신비 묶음. [MysteryCycle.NONE]이면 null.
     *
     * 잠정(P1–P3, 영적 지도자의 확인 필요): 1일째는 요일과 상관없이 주기의 첫 묶음이며, 주기는 27/28일
     * 경계를 넘어 이어진다. 대안인 28일째 재시작은 여기서 한 줄이면 된다. 경계 뒤의 위치 = day − phaseLength − 1.
     * [kind]를 매개변수로 두는 까닭이다.
     */
    @Suppress("UNUSED_PARAMETER")
    fun mysteryOf(kind: NovenaKind, cycle: MysteryCycle, day: Int): RosaryMystery? {
        if (cycle.sets.isEmpty()) return null
        return cycle.sets[(day - 1) % cycle.sets.size]
    }

    /** 가져오기: [prayerDay]를 [todayDay]일째로 만드는 시작 날짜. */
    fun startForToday(prayerDay: LocalDate, todayDay: Int): LocalDate = prayerDay.minus(todayDay - 1, DateTimeUnit.DAY)

    /** 가져오기: [start]에 시작한 기도에서 [prayerDay]의 일차(시작일이 1). */
    fun dayNumber(start: LocalDate, prayerDay: LocalDate): Int = start.daysUntil(prayerDay) + 1

    /**
     * 시작 날짜(월·일만)로 가져오기: [prayerDay] 이전(당일 포함)에서 가장 늦은 그 날짜. 가져오기가 거슬러
     * 갈 수 있는 53일 안에서는 월·일이 날짜를 유일하게 정하므로 연도는 묻지 않는다. 올해와 작년에 그런
     * 날짜가 없으면 null(예: 13월, 두 해 모두 윤년이 아닐 때의 2월 29일).
     */
    fun latestOnOrBefore(prayerDay: LocalDate, month: Int, dayOfMonth: Int): LocalDate? =
        listOf(prayerDay.year, prayerDay.year - 1)
            .firstNotNullOfOrNull { year -> LocalDate.orNull(year, month, dayOfMonth)?.takeIf { it <= prayerDay } }
}
