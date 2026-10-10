package io.github.sooppark.oratio.core.data.novena

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.jvm.JvmInline
import kotlin.time.Instant

/**
 * 9일·54일기도의 지향 메모. 기기에만 저장하고 어디로도 보내지 않는다(docs/02 §8-4, docs/04 §6-3).
 * [toString]은 본문을 숨겨 로그로 새지 않게 한다.
 */
@JvmInline
value class Intention(val text: String) {
    override fun toString(): String = "Intention(…)"
}

/**
 * 기도한 하루.
 *
 * @property prayedOn 기도한 기도일: [RecordKind.ON_DAY]는 계획된 날짜,
 *   [RecordKind.MAKEUP]은 나중의 기도일이다.
 */
data class NovenaDayRecord(val day: Int, val kind: RecordKind, val prayedOn: LocalDate, val checkedAt: Instant)

/**
 * 기도일 이전에 계획됐지만 기록이 없고 보충하기로 제쳐 두지도 않은 끝부분의 날들.
 * "기록이 없는 날" 안내가 보충하기 또는 이어 가기를 권하는 대상이다(docs/02 §8-4).
 *
 * @property canContinue 이어 가기가 가능한지: 오늘 이후의 날에 기록이 없다(규칙 몰래 데이터를 바꾸지 않았다면
 *   항상 참). 오늘 날짜 자체의 기록은 막지 않는다. 이어 가기가 그 기록을 이어 가는 첫날로 옮긴다(review S1).
 * @property endDateIfContinued 이어 가기 뒤 마지막 날의 날짜.
 */
data class MissedRun(val days: IntRange, val canContinue: Boolean, val endDateIfContinued: LocalDate)

/**
 * 54일 또는 9일기도와 그 전체 기록. 불변이며 나머지는 모두 여기서 계산한다.
 *
 * `prayerDay`를 받는 함수는 모두 **화면에 보이는** 기도일(03:00 규칙, docs/02 §8-4)을 받으며, "지금"이 아니다.
 *
 * @property startDate 이동 전의 1일째 날짜.
 * @property importedThrough 1..importedThrough일은 다른 곳에서 이미 기도했다(가져옴). 0은 없음.
 * @property reminderTime F5 훅(F3에는 UI 없음). null이면 알림 없음.
 * @property missedAcknowledgedThrough 이 날까지는 보충하기를 골랐다. 다시 묻지 않는다.
 * @property shifts 이어 가기 이벤트. [NovenaShift.seq] 순서다.
 * @property records 일차별 기록.
 */
data class Novena(
    val id: Long,
    val kind: NovenaKind,
    val startDate: LocalDate,
    val cycle: MysteryCycle,
    val importedThrough: Int,
    val intention: Intention?,
    val reminderTime: LocalTime?,
    val missedAcknowledgedThrough: Int,
    val archived: Boolean,
    val createdAt: Instant,
    val shifts: List<NovenaShift>,
    val records: Map<Int, NovenaDayRecord>,
) {
    val length: Int get() = kind.length

    /** 모든 날의 계획 날짜(인덱스 0 = 1일째). 엄격하게 증가한다. */
    val plannedDates: List<LocalDate> = NovenaSchedule.plannedDates(startDate, shifts, kind.length)

    /** 마지막 날의 계획 날짜. */
    val endDate: LocalDate get() = plannedDates.last()

    fun plannedDate(day: Int): LocalDate = plannedDates[day - 1]

    /** [prayerDay]에 계획된 날. 시작 전이거나 끝난 뒤이거나 이동으로 비게 된 날짜이면 null. */
    fun dayOn(prayerDay: LocalDate): Int? = NovenaSchedule.dayOn(plannedDates, prayerDay)

    fun phase(day: Int): NovenaPhase? = NovenaSchedule.phaseOf(kind, day)

    fun mystery(day: Int): RosaryMystery? = NovenaSchedule.mysteryOf(kind, cycle, day)

    fun status(day: Int, prayerDay: LocalDate): NovenaDayStatus {
        val planned = plannedDate(day)
        return when {
            day <= importedThrough -> NovenaDayStatus.IMPORTED
            records[day]?.kind == RecordKind.ON_DAY -> NovenaDayStatus.DONE
            records[day]?.kind == RecordKind.MAKEUP -> NovenaDayStatus.MADE_UP
            planned < prayerDay -> NovenaDayStatus.MISSED
            planned == prayerDay -> NovenaDayStatus.TODAY
            else -> NovenaDayStatus.UPCOMING
        }
    }

    /**
     * [prayerDay]에 물어볼 날들, 없으면 null. **끝부분** 구간만 센다. [prayerDay] 이전에 계획된 마지막 날부터
     * 거슬러 가며 기록이 없고(가져온 날도 아닌) 날들에서 이미 보충하기로 제쳐 둔 날을 뺀다.
     * 그 앞의 빈 날은 미완료로 남으며 언제든 채울 수 있다.
     */
    fun missedRun(prayerDay: LocalDate): MissedRun? {
        val last = (length downTo 1).firstOrNull { plannedDate(it) < prayerDay } ?: return null
        var first = last + 1
        while (first - 1 >= 1 && first - 1 > importedThrough && (first - 1) !in records) first--
        val from = maxOf(first, missedAcknowledgedThrough + 1)
        if (from > last) return null
        val today = dayOn(prayerDay)
        val canContinue = records.values.none { record ->
            record.day >= from && !(record.day == today && record.kind == RecordKind.ON_DAY && record.prayedOn == prayerDay)
        }
        return MissedRun(
            days = from..last,
            canContinue = canContinue,
            endDateIfContinued = prayerDay.plus(length - from, DateTimeUnit.DAY),
        )
    }

    /**
     * 진행 중에 보이며 [NovenaLimits.MAX_ACTIVE] 칸 중 하나를 차지한다. 보관하지 않았고, 아직 끝나지 않았거나
     * 끝났어도 끝부분 구간에 답이 없는 경우다(사용자가 아직 이어 가기를 할 수 있다).
     */
    fun isActive(prayerDay: LocalDate): Boolean = !archived && (endDate >= prayerDay || missedRun(prayerDay) != null)

    /** [prayerDay] 기준으로 상태별 날 수(날이 없는 상태는 빠진다). */
    fun counts(prayerDay: LocalDate): Map<NovenaDayStatus, Int> = (1..length).groupingBy { status(it, prayerDay) }.eachCount()

    /** 지금까지 기도한 날: 완료 + 보충 + 가져옴. */
    fun prayedDays(): Int = importedThrough + records.keys.count { it > importedThrough }
}
