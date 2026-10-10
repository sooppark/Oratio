package io.github.sooppark.oratio.core.data.records

import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** 어느 기도일에 어떤 체크리스트 항목을 기도했는지(docs/04 §6-2). 기기에만 저장한다. */
interface PrayerRecordRepository {
    /** [prayerDay]에 완료한 항목, 이후 모든 변경과 함께. 이 버전이 모르는 id는 뺀다. */
    fun completedOn(prayerDay: LocalDate): Flow<Set<ChecklistItem>>

    /**
     * [prayerDay]에 [item]을 했음 또는 안 했음으로 표시한다. 사용자가 보던 기도일을 넘긴다. "오늘"이 아니다.
     * 경계 직후의 체크도 화면에 있던 목록에 속한다.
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
