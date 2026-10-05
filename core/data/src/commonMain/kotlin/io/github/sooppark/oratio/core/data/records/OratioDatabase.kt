package io.github.sooppark.oratio.core.data.records

import androidx.room3.ColumnInfo
import androidx.room3.ConstructedBy
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * One checked prayer on one prayer day (docs/04 §6-2). Unchecking deletes the row.
 *
 * Plain text columns, no type converters: `prayer_day` is ISO `yyyy-MM-dd`, `item_id` is the
 * checklist item's storage id ("angelus", …) and leaves room for other ids later (e.g. `novena:{id}`).
 */
@Entity(tableName = "prayer_check", primaryKeys = ["prayer_day", "item_id"])
internal data class PrayerCheckEntity(
    @ColumnInfo(name = "prayer_day") val prayerDay: String,
    @ColumnInfo(name = "item_id") val itemId: String,
    @ColumnInfo(name = "checked_at_ms") val checkedAtMs: Long,
)

@Dao
internal interface PrayerCheckDao {
    @Query("SELECT item_id FROM prayer_check WHERE prayer_day = :prayerDay")
    fun itemsOn(prayerDay: String): Flow<List<String>>

    @Upsert
    suspend fun upsert(check: PrayerCheckEntity)

    @Query("DELETE FROM prayer_check WHERE prayer_day = :prayerDay AND item_id = :itemId")
    suspend fun delete(prayerDay: String, itemId: String)
}

@Database(entities = [PrayerCheckEntity::class], version = 1, exportSchema = true)
@ConstructedBy(OratioDatabaseConstructor::class)
internal abstract class OratioDatabase : RoomDatabase() {
    abstract fun prayerCheckDao(): PrayerCheckDao

    companion object {
        const val FILE_NAME = "oratio.db"
    }
}

// Room's KSP processor generates the `actual` for every target.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
internal expect object OratioDatabaseConstructor : RoomDatabaseConstructor<OratioDatabase> {
    override fun initialize(): OratioDatabase
}
