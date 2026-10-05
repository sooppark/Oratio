package io.github.sooppark.oratio.core.data.records

import androidx.room3.AutoMigration
import androidx.room3.ColumnInfo
import androidx.room3.ConstructedBy
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.Upsert
import io.github.sooppark.oratio.core.data.novena.NovenaDao
import io.github.sooppark.oratio.core.data.novena.NovenaDayEntity
import io.github.sooppark.oratio.core.data.novena.NovenaEntity
import io.github.sooppark.oratio.core.data.novena.NovenaShiftEntity
import kotlinx.coroutines.flow.Flow

/**
 * One checked prayer on one prayer day (docs/04 §6-2). Unchecking deletes the row.
 *
 * Plain text columns, no type converters: `prayer_day` is ISO `yyyy-MM-dd`, `item_id` is the
 * checklist item's storage id ("angelus", …). Ids this version does not know are kept and ignored.
 * 54일·9일기도 days are not stored here: their own tables (`novena_day`) are the single source.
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

/**
 * `oratio.db`. v1: `prayer_check` (F1). v2: + `novena`, `novena_shift`, `novena_day` (F3), added
 * by an automatic migration that only creates tables. Exported schemas in `core/data/schemas/` are
 * the migration baseline. Never add a destructive fallback: a missing migration must fail the
 * migration test, not wipe prayer history.
 */
@Database(
    entities = [PrayerCheckEntity::class, NovenaEntity::class, NovenaShiftEntity::class, NovenaDayEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@ConstructedBy(OratioDatabaseConstructor::class)
internal abstract class OratioDatabase : RoomDatabase() {
    abstract fun prayerCheckDao(): PrayerCheckDao

    abstract fun novenaDao(): NovenaDao

    companion object {
        const val FILE_NAME = "oratio.db"
    }
}

// Room's KSP processor generates the `actual` for every target.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
internal expect object OratioDatabaseConstructor : RoomDatabaseConstructor<OratioDatabase> {
    override fun initialize(): OratioDatabase
}
