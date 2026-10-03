package io.github.sooppark.oratio.core.data.records

import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** Which checklist items were prayed on which prayer day (docs/04 §6-2). Stored on the device only. */
interface PrayerRecordRepository {
    /** Items completed on [prayerDay], then every change. Ids this version does not know are left out. */
    fun completedOn(prayerDay: LocalDate): Flow<Set<ChecklistItem>>

    /**
     * Marks [item] done or not done on [prayerDay]. Pass the prayer day the user was looking at,
     * not "today": a check made just after the boundary still belongs to the list on screen.
     */
    suspend fun setCompleted(prayerDay: LocalDate, item: ChecklistItem, done: Boolean)
}

internal class RoomPrayerRecordRepository(
    private val dao: PrayerCheckDao,
    private val clock: Clock = Clock.System,
) : PrayerRecordRepository {

    override fun completedOn(prayerDay: LocalDate): Flow<Set<ChecklistItem>> =
        dao.itemsOn(prayerDay.toString())
            .map { ids -> ids.mapNotNullTo(mutableSetOf()) { ChecklistItem.fromStorageId(it) } }
            .distinctUntilChanged()

    override suspend fun setCompleted(prayerDay: LocalDate, item: ChecklistItem, done: Boolean) {
        if (done) {
            dao.upsert(PrayerCheckEntity(prayerDay.toString(), item.storageId, clock.now().toEpochMilliseconds()))
        } else {
            dao.delete(prayerDay.toString(), item.storageId)
        }
    }
}
