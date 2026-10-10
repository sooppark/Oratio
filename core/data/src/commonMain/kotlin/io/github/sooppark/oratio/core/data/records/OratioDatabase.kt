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
 * 기도일 하나의 체크된 기도 하나(docs/04 §6-2). 체크를 해제하면 행을 지운다.
 *
 * 일반 텍스트 열만 쓰고 타입 변환기는 없다. `prayer_day`는 ISO `yyyy-MM-dd`, `item_id`는 체크리스트
 * 항목의 저장 id("angelus" 등)다. 이 버전이 모르는 id는 보관하되 무시한다.
 * 54일·9일기도의 날은 여기에 저장하지 않는다. 그 전용 테이블(`novena_day`)이 유일한 원천이다.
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
 * `oratio.db`. v1: `prayer_check`(F1). v2: + `novena`, `novena_shift`, `novena_day`(F3). 테이블만 만드는
 * 자동 마이그레이션으로 추가했다. `core/data/schemas/`에 내보낸 스키마가 마이그레이션의 기준선이다.
 * 파괴적 폴백은 절대 추가하지 않는다. 마이그레이션이 빠지면 기도 기록을 지우지 말고 마이그레이션
 * 테스트가 실패해야 한다.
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

// Room의 KSP 프로세서가 모든 대상의 `actual`을 생성한다.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
internal expect object OratioDatabaseConstructor : RoomDatabaseConstructor<OratioDatabase> {
    override fun initialize(): OratioDatabase
}
