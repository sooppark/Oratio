package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.CreateResult
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.NovenaDraft
import io.github.sooppark.oratio.core.data.novena.NovenaLimits
import io.github.sooppark.oratio.core.data.novena.NovenaRepository
import io.github.sooppark.oratio.core.data.novena.NovenaRules
import io.github.sooppark.oratio.core.data.novena.RecordKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * In-memory [NovenaRepository] that decides every write with [NovenaRules], like the Room one.
 * [calls] records what the screens asked for (with the prayer day they passed).
 */
internal class FakeNovenaRepository(private val now: Instant = Instant.fromEpochMilliseconds(1_790_000_000_000L)) : NovenaRepository {
    sealed interface Call {
        data class Create(val draft: NovenaDraft, val prayerDay: LocalDate) : Call
        data class Mark(val id: Long, val day: Int, val prayerDay: LocalDate, val kind: RecordKind) : Call
        data class Clear(val id: Long, val day: Int) : Call
        data class Continue(val id: Long, val prayerDay: LocalDate) : Call
        data class Keep(val id: Long, val prayerDay: LocalDate) : Call
        data class SetIntention(val id: Long, val text: String?) : Call
        data class Archive(val id: Long) : Call
        data class Delete(val id: Long) : Call
    }

    val stored = MutableStateFlow<List<Novena>>(emptyList())
    val calls = mutableListOf<Call>()
    private var nextId = 1L

    override val novenas: Flow<List<Novena>> =
        stored.map { all -> all.sortedWith(compareBy({ it.startDate }, { it.id })) }.distinctUntilChanged()

    override fun novena(id: Long): Flow<Novena?> = stored.map { all -> all.firstOrNull { it.id == id } }.distinctUntilChanged()

    /** Adds [novena] as stored data (test setup), giving it the next id. */
    fun add(novena: Novena): Novena = novena.copy(id = nextId++).also { added -> stored.update { it + added } }

    override suspend fun create(draft: NovenaDraft, prayerDay: LocalDate): CreateResult {
        calls += Call.Create(draft, prayerDay)
        NovenaRules.validate(draft)?.let { return CreateResult.Invalid(it) }
        if (stored.value.count { it.isActive(prayerDay) } >= NovenaLimits.MAX_ACTIVE) return CreateResult.LimitReached
        val novena = add(checkNotNull(NovenaRules.newNovena(draft, prayerDay, id = 0, now = now)))
        return CreateResult.Created(novena.id)
    }

    override suspend fun markPrayed(id: Long, day: Int, prayerDay: LocalDate, kind: RecordKind): Boolean {
        calls += Call.Mark(id, day, prayerDay, kind)
        return change(id) { novena ->
            NovenaRules.recordFor(novena, day, prayerDay, kind, now)?.let { novena.copy(records = novena.records + (day to it)) }
        }
    }

    override suspend fun clearPrayed(id: Long, day: Int) {
        calls += Call.Clear(id, day)
        change(id) { it.copy(records = it.records - day) }
    }

    override suspend fun continueMissed(id: Long, prayerDay: LocalDate): Boolean {
        calls += Call.Continue(id, prayerDay)
        return change(id) { novena -> NovenaRules.continuePlan(novena, prayerDay)?.let { NovenaRules.applyContinue(novena, it) } }
    }

    override suspend fun keepMissed(id: Long, prayerDay: LocalDate): Boolean {
        calls += Call.Keep(id, prayerDay)
        return change(id) { novena ->
            NovenaRules.acknowledgeThrough(novena, prayerDay)?.let { novena.copy(missedAcknowledgedThrough = maxOf(novena.missedAcknowledgedThrough, it)) }
        }
    }

    override suspend fun setIntention(id: Long, text: String?) {
        calls += Call.SetIntention(id, text)
        change(id) { it.copy(intention = NovenaRules.normalizeIntention(text)) }
    }

    override suspend fun archive(id: Long): Boolean {
        calls += Call.Archive(id)
        return change(id) { novena -> if (novena.archived) null else novena.copy(archived = true) }
    }

    override suspend fun delete(id: Long) {
        calls += Call.Delete(id)
        stored.update { all -> all.filterNot { it.id == id } }
    }

    /** Replaces novena [id] by [transform]'s result; false (nothing changed) when it is missing or the result is null. */
    private fun change(id: Long, transform: (Novena) -> Novena?): Boolean {
        val current = stored.value.firstOrNull { it.id == id } ?: return false
        val changed = transform(current) ?: return false
        stored.update { all -> all.map { if (it.id == id) changed else it } }
        return true
    }
}
