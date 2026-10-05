package io.github.sooppark.oratio.core.data.novena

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

/** Result of [NovenaRepository.create]. */
sealed interface CreateResult {
    data class Created(val id: Long) : CreateResult

    /** [NovenaLimits.MAX_ACTIVE] novenas are already active on that prayer day. */
    data object LimitReached : CreateResult

    data class Invalid(val problem: DraftProblem) : CreateResult
}

/**
 * 54일·9일기도 on the device (docs/02 §8-4, docs/04 §6-2). Every write is decided by [NovenaRules].
 *
 * Every `prayerDay` argument is the prayer day **shown on screen** (03:00 rule), not "now": a tap
 * just after the boundary still belongs to the day the user was looking at. Writes that the rules
 * refuse (a future day, nothing to continue, …) return false and change nothing. A write that
 * has started finishes even when its caller is cancelled (the screen closed right after the tap).
 */
interface NovenaRepository {
    /** Every novena (archived too), oldest start first, then every change. Rows this version cannot read are left out. */
    val novenas: Flow<List<Novena>>

    /** One novena and its changes; null when it does not exist (or cannot be read). */
    fun novena(id: Long): Flow<Novena?>

    /** Starts [draft] so that [prayerDay] is its day [NovenaDraft.todayDay], unless the cap is reached. */
    suspend fun create(draft: NovenaDraft, prayerDay: LocalDate): CreateResult

    /** Records [day] as prayed: on its date ([RecordKind.ON_DAY]) or as a make-up on [prayerDay]. Replaces an earlier record. */
    suspend fun markPrayed(id: Long, day: Int, prayerDay: LocalDate, kind: RecordKind): Boolean

    /** Removes the record of [day] (if any). */
    suspend fun clearPrayed(id: Long, day: Int)

    /** 이어 가기: the unrecorded trailing days start again on [prayerDay]; the end date moves back. */
    suspend fun continueMissed(id: Long, prayerDay: LocalDate): Boolean

    /** 보충하기: keep the dates; the prompt stops asking about the current run (the days stay 미완료). */
    suspend fun keepMissed(id: Long, prayerDay: LocalDate): Boolean

    /** Sets the intention memo (trimmed, at most [NovenaRules.INTENTION_MAX_CHARS]); blank clears it. */
    suspend fun setIntention(id: Long, text: String?)

    /** Moves the novena to 지난 기도, keeping its records. One-way in P0 (review N2). */
    suspend fun archive(id: Long): Boolean

    /** Deletes the novena with its shifts and records. */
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
        // Single user: a race could at worst let a fifth one in, which is harmless.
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

    override suspend fun archive(id: Long): Boolean = write { dao.archive(id, clock.now().toEpochMilliseconds()) > 0 }

    override suspend fun delete(id: Long) = write { dao.delete(id) }

    private suspend fun current(id: Long): Novena? = dao.get(id)?.toDomain()

    /**
     * Runs a write to the end even when the caller is cancelled — between the read the rules decide
     * on and the write itself, a ViewModel cleared right after the tap would otherwise drop it.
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
 * The domain novena, or null when the row cannot be read by this version (unknown kind or cycle,
 * a cycle not allowed for the kind, an unparsable start date). Such rows are left out, never
 * deleted, so a later version can still read them. Unreadable or out-of-range shifts and records
 * are dropped from the model; counters are clamped into range.
 */
internal fun NovenaWithDetails.toDomain(): Novena? {
    val kind = NovenaKind.fromStorageId(novena.kind) ?: return null
    val cycle = MysteryCycle.fromStorageId(novena.mysteryCycle)?.takeIf { it in kind.allowedCycles } ?: return null
    val start = LocalDate.parseOrNull(novena.startDate) ?: return null
    val importedThrough = novena.importedThrough.coerceIn(0, kind.length - 1)

    // Shifts must move forward (later than the day's current date), as 이어 가기 makes them.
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
