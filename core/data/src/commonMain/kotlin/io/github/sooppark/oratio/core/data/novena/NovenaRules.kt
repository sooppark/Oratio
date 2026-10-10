package io.github.sooppark.oratio.core.data.novena

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * 사용자가 시작하려는 것.
 *
 * @property todayDay 화면에 보이는 기도일이 갖는 일차: 새 기도는 1, 다른 곳에서 이미 기도한 것을 가져올 때는
 *   2..length(그 앞의 날들은 가져옴이 된다).
 */
data class NovenaDraft(
    val kind: NovenaKind,
    val cycle: MysteryCycle,
    val todayDay: Int = 1,
    val intention: String? = null,
)

/** [NovenaDraft]를 시작할 수 없는 이유. */
enum class DraftProblem {
    /** [NovenaDraft.todayDay]가 1..length 밖이다. */
    DAY_OUT_OF_RANGE,

    /** 주기가 그 종류의 [NovenaKind.allowedCycles]에 없다. */
    CYCLE_NOT_ALLOWED,
}

/**
 * 쓰기로서의 이어 가기: [shift]를 넣는다. 오늘의 일차가 이미 체크돼 있으면 그 기록을 [movedFrom]일에서
 * 이동 첫날로 옮긴다(review S1). 그래서 오늘을 체크해도 이어 가기가 사라지지 않는다.
 */
data class ContinuePlan(val shift: NovenaShift, val movedFrom: Int?)

/**
 * F3의 모든 쓰기를 순수 함수로 결정한다. Room 리포지토리와 메모리 테스트 가짜가 모두 이것을 부르므로
 * 규칙은 한 번만 테스트한다(NovenaRulesTest, NovenaInvariantsTest).
 */
object NovenaRules {
    /** 보관하는 지향 메모의 최대 길이(글자 수). */
    const val INTENTION_MAX_CHARS: Int = 500

    fun validate(draft: NovenaDraft): DraftProblem? = when {
        draft.todayDay !in 1..draft.kind.length -> DraftProblem.DAY_OUT_OF_RANGE
        draft.cycle !in draft.kind.allowedCycles -> DraftProblem.CYCLE_NOT_ALLOWED
        else -> null
    }

    /** 앞뒤 공백을 지우고 최대 [INTENTION_MAX_CHARS]자(서로게이트 쌍은 쪼개지 않는다). 비어 있으면 null. */
    fun normalizeIntention(text: String?): Intention? {
        val trimmed = text?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        var end = minOf(trimmed.length, INTENTION_MAX_CHARS)
        if (end < trimmed.length && trimmed[end - 1].isHighSurrogate()) end--
        return Intention(trimmed.substring(0, end).trimEnd())
    }

    /**
     * [draft]가 [prayerDay](보이는 기도일)에 시작하는 기도: [NovenaDraft.todayDay]일째가 그날이고 그 앞의
     * 날들은 가져온 것이다. 초안이 올바르지 않으면 null.
     */
    fun newNovena(draft: NovenaDraft, prayerDay: LocalDate, id: Long, now: Instant): Novena? {
        if (validate(draft) != null) return null
        return Novena(
            id = id,
            kind = draft.kind,
            startDate = NovenaSchedule.startForToday(prayerDay, draft.todayDay),
            cycle = draft.cycle,
            importedThrough = draft.todayDay - 1,
            intention = normalizeIntention(draft.intention),
            reminderTime = null,
            missedAcknowledgedThrough = 0,
            archived = false,
            createdAt = now,
            shifts = emptyList(),
            records = emptyMap(),
        )
    }

    /**
     * [day]에 저장할 기록. 허용되지 않으면 null: 범위 밖, 가져온 날, 미래, 아직 지나지 않은 날의 보충.
     * - [RecordKind.ON_DAY]: 그날의 계획 날짜가 오늘이거나 지났다. `prayedOn` = 계획 날짜.
     * - [RecordKind.MAKEUP]: 계획 날짜가 지났다. `prayedOn` = [prayerDay].
     */
    fun recordFor(novena: Novena, day: Int, prayerDay: LocalDate, kind: RecordKind, now: Instant): NovenaDayRecord? {
        if (day !in 1..novena.length || day <= novena.importedThrough) return null
        val planned = novena.plannedDate(day)
        return when (kind) {
            RecordKind.ON_DAY -> if (planned <= prayerDay) NovenaDayRecord(day, kind, planned, now) else null
            RecordKind.MAKEUP -> if (planned < prayerDay) NovenaDayRecord(day, kind, prayerDay, now) else null
        }
    }

    /**
     * [prayerDay]의 이어 가기: 끝부분 구간의 첫날이 [prayerDay]로 옮겨지고 나머지가 뒤따른다(끝 날짜는
     * 같은 일수만큼 뒤로 밀린다). 구간이 없거나 뒤의 날에 기록이 있으면 null.
     */
    fun continuePlan(novena: Novena, prayerDay: LocalDate): ContinuePlan? {
        val run = novena.missedRun(prayerDay)?.takeIf { it.canContinue } ?: return null
        val seq = (novena.shifts.maxOfOrNull { it.seq } ?: 0) + 1
        val today = novena.dayOn(prayerDay)
        val movedFrom = today?.takeIf { novena.records[it]?.kind == RecordKind.ON_DAY }
        return ContinuePlan(NovenaShift(seq, run.days.first, prayerDay), movedFrom)
    }

    /** [plan] 뒤의 [novena]: 이동이 더해지고 오늘의 기록(있으면)이 이동 첫날로 옮겨진다. */
    fun applyContinue(novena: Novena, plan: ContinuePlan): Novena {
        val records = novena.records.toMutableMap()
        plan.movedFrom?.let { from ->
            records.remove(from)?.let { moved -> records[plan.shift.fromDay] = moved.copy(day = plan.shift.fromDay) }
        }
        return novena.copy(shifts = novena.shifts + plan.shift, records = records)
    }

    /** [prayerDay]의 보충하기: 안내에 답한 날까지(구간의 마지막 날). 구간이 없으면 null. */
    fun acknowledgeThrough(novena: Novena, prayerDay: LocalDate): Int? = novena.missedRun(prayerDay)?.days?.last
}
