package com.soo.oratio.core.data.novena

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.parseOrNull
import kotlin.time.Clock
import kotlin.time.Instant

/** [NovenaRepository.create]의 결과. */
sealed interface CreateResult {
    data class Created(val id: Long) : CreateResult

    /** 그 기도일에 이미 [NovenaLimits.MAX_ACTIVE]개가 활성이다. */
    data object LimitReached : CreateResult

    data class Invalid(val problem: DraftProblem) : CreateResult
}

/**
 * 기기 안의 54일·9일기도(docs/02 §8-4, docs/04 §6-2). 모든 쓰기는 [NovenaRules]가 결정한다.
 *
 * `prayerDay` 인자는 모두 화면에 **보이는** 기도일(03:00 규칙)이며 "지금"이 아니다. 경계 직후의 탭도
 * 사용자가 보던 날에 속한다. 규칙이 거절하는 쓰기(미래의 날, 이어 갈 것이 없음 등)는 false를 돌려주고
 * 아무것도 바꾸지 않는다. 시작된 쓰기는 호출자가 취소돼도(탭 직후 화면이 닫혀도) 끝까지 마친다.
 */
interface NovenaRepository {
    /** 모든 기도(보관한 것 포함)를 시작이 오래된 순으로, 이후 모든 변경과 함께. 이 버전이 읽을 수 없는 행은 뺀다. */
    val novenas: Flow<List<Novena>>

    /** 기도 하나와 그 변경. 없거나 읽을 수 없으면 null. */
    fun novena(id: Long): Flow<Novena?>

    /** [prayerDay]가 [draft]의 [NovenaDraft.todayDay]일째가 되도록 [draft]를 시작한다. 상한에 이르렀으면 하지 않는다. */
    suspend fun create(draft: NovenaDraft, prayerDay: LocalDate): CreateResult

    /** [day]를 기도한 것으로 기록한다: 그 날짜에([RecordKind.ON_DAY]) 또는 [prayerDay]의 보충으로. 이전 기록을 대체한다. */
    suspend fun markPrayed(id: Long, day: Int, prayerDay: LocalDate, kind: RecordKind): Boolean

    /** [day]의 기록이 있으면 지운다. */
    suspend fun clearPrayed(id: Long, day: Int)

    /** 이어 가기: 기록이 없는 끝부분의 날들이 [prayerDay]에서 다시 시작하고 끝 날짜가 뒤로 밀린다. */
    suspend fun continueMissed(id: Long, prayerDay: LocalDate): Boolean

    /** 보충하기: 날짜는 그대로 두고, 안내가 현재 구간을 더 묻지 않는다(날들은 미완료로 남는다). */
    suspend fun keepMissed(id: Long, prayerDay: LocalDate): Boolean

    /** 지향 메모를 설정한다(앞뒤 공백 제거, 최대 [NovenaRules.INTENTION_MAX_CHARS]자). 비어 있으면 지운다. */
    suspend fun setIntention(id: Long, text: String?)

    /** 알림 시각을 정한다(분 단위, 초는 버린다). null이면 알림을 끈다. 읽는 쪽은 F5의 알림 계획이다. */
    suspend fun setReminderTime(id: Long, time: LocalTime?)

    /** 기도를 지난 기도로 옮기고 기록은 둔다. P0에서는 되돌릴 수 없다(review N2). */
    suspend fun archive(id: Long): Boolean

    /** 기도를 이동과 기록까지 함께 지운다. */
    suspend fun delete(id: Long)
}

internal class RoomNovenaRepository(
    private val dao: NovenaDao,
    private val clock: Clock = Clock.System,
) : NovenaRepository {

    override val novenas: Flow<List<Novena>> = dao.observeAll()
        .map { rows -> rows.mapNotNull { it.toDomain() } }
        .distinctUntilChanged()

    override fun novena(id: Long): Flow<Novena?> = dao.observe(id).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun create(draft: NovenaDraft, prayerDay: LocalDate): CreateResult = write {
        NovenaRules.validate(draft)?.let { return@write CreateResult.Invalid(it) }
        // 사용자는 한 명이다. 경합이 생겨도 기껏해야 다섯 번째가 하나 들어갈 뿐이라 해롭지 않다.
        if (novenas.first().count { it.isActive(prayerDay) } >= NovenaLimits.MAX_ACTIVE) return@write CreateResult.LimitReached
        val novena = checkNotNull(NovenaRules.newNovena(draft, prayerDay, id = 0, now = clock.now()))
        CreateResult.Created(dao.insert(novena.toEntity()))
    }

    override suspend fun markPrayed(id: Long, day: Int, prayerDay: LocalDate, kind: RecordKind): Boolean = write {
        val novena = current(id) ?: return@write false
        val record = NovenaRules.recordFor(novena, day, prayerDay, kind, clock.now()) ?: return@write false
        dao.upsertDay(record.toEntity(id))
        true
    }

    override suspend fun clearPrayed(id: Long, day: Int) = write { dao.deleteDay(id, day) }

    override suspend fun continueMissed(id: Long, prayerDay: LocalDate): Boolean = write {
        val novena = current(id) ?: return@write false
        val plan = NovenaRules.continuePlan(novena, prayerDay) ?: return@write false
        val shift = plan.shift
        dao.applyContinue(
            NovenaShiftEntity(id, shift.seq, shift.fromDay, shift.newDate.toString(), clock.now().toEpochMilliseconds()),
            plan.movedFrom,
        )
    }

    override suspend fun keepMissed(id: Long, prayerDay: LocalDate): Boolean = write {
        val novena = current(id) ?: return@write false
        val through = NovenaRules.acknowledgeThrough(novena, prayerDay) ?: return@write false
        dao.acknowledgeMissed(id, through)
        true
    }

    override suspend fun setIntention(id: Long, text: String?) = write { dao.setIntention(id, NovenaRules.normalizeIntention(text)?.text) }

    override suspend fun setReminderTime(id: Long, time: LocalTime?) =
        write { dao.setReminderMinutes(id, time?.let { it.hour * 60 + it.minute }) }

    override suspend fun archive(id: Long): Boolean = write { dao.archive(id, clock.now().toEpochMilliseconds()) > 0 }

    override suspend fun delete(id: Long) = write { dao.delete(id) }

    private suspend fun current(id: Long): Novena? = dao.get(id)?.toDomain()

    /**
     * 호출자가 취소돼도 쓰기를 끝까지 실행한다. 규칙이 판단한 읽기와 쓰기 사이에 ViewModel이 탭 직후 정리되면
     * 그 쓰기가 사라지기 때문이다.
     */
    private suspend fun <T> write(block: suspend () -> T): T = withContext(NonCancellable) { block() }
}

private fun Novena.toEntity() = NovenaEntity(
    kind = kind.storageId,
    startDate = startDate.toString(),
    mysteryCycle = cycle.storageId,
    importedThrough = importedThrough,
    intention = intention?.text,
    reminderMinutes = reminderTime?.let { it.hour * 60 + it.minute },
    missedAckThrough = missedAcknowledgedThrough,
    archivedAtMs = null,
    createdAtMs = createdAt.toEpochMilliseconds(),
)

private fun NovenaDayRecord.toEntity(novenaId: Long) =
    NovenaDayEntity(novenaId, day, kind.storageId, prayedOn.toString(), checkedAt.toEpochMilliseconds())

/**
 * 도메인 기도. 이 버전이 행을 읽을 수 없으면 null(알 수 없는 종류나 주기, 종류에 허용되지 않는 주기,
 * 해석할 수 없는 시작 날짜). 그런 행은 지우지 않고 빼 두어 나중 버전이 읽을 수 있게 한다. 읽을 수 없거나
 * 범위를 벗어난 이동과 기록은 모델에서 버리고, 카운터는 범위로 맞춘다.
 */
internal fun NovenaWithDetails.toDomain(): Novena? {
    val kind = NovenaKind.fromStorageId(novena.kind) ?: return null
    val cycle = MysteryCycle.fromStorageId(novena.mysteryCycle)?.takeIf { it in kind.allowedCycles } ?: return null
    val start = LocalDate.parseOrNull(novena.startDate) ?: return null
    val importedThrough = novena.importedThrough.coerceIn(0, kind.length - 1)

    // 이동은 앞으로 가야 한다(그날의 현재 날짜보다 늦어야 한다). 이어 가기가 그렇게 만든다.
    val validShifts = mutableListOf<NovenaShift>()
    shifts.sortedBy { it.seq }.forEach { row ->
        val newDate = LocalDate.parseOrNull(row.newDate) ?: return@forEach
        if (row.fromDay !in 1..kind.length) return@forEach
        if (newDate > NovenaSchedule.plannedDate(start, validShifts, row.fromDay)) {
            validShifts += NovenaShift(row.seq, row.fromDay, newDate)
        }
    }
    val records = days.mapNotNull { row ->
        val recordKind = RecordKind.fromStorageId(row.kind) ?: return@mapNotNull null
        val prayedOn = LocalDate.parseOrNull(row.prayedOn) ?: return@mapNotNull null
        if (row.day <= importedThrough || row.day > kind.length) return@mapNotNull null
        NovenaDayRecord(row.day, recordKind, prayedOn, Instant.fromEpochMilliseconds(row.checkedAtMs))
    }.associateBy { it.day }

    return Novena(
        id = novena.id,
        kind = kind,
        startDate = start,
        cycle = cycle,
        importedThrough = importedThrough,
        intention = novena.intention?.takeIf { it.isNotBlank() }?.let(::Intention),
        reminderTime = novena.reminderMinutes?.takeIf { it in 0 until MINUTES_PER_DAY }?.let { LocalTime(it / 60, it % 60) },
        missedAcknowledgedThrough = novena.missedAckThrough.coerceIn(0, kind.length),
        archived = novena.archivedAtMs != null,
        createdAt = Instant.fromEpochMilliseconds(novena.createdAtMs),
        shifts = validShifts,
        records = records,
    )
}

private const val MINUTES_PER_DAY = 24 * 60
