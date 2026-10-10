package io.github.sooppark.oratio.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.sooppark.oratio.core.data.novena.NovenaRepository
import io.github.sooppark.oratio.core.data.novena.RoomNovenaRepository
import io.github.sooppark.oratio.core.data.records.OratioDatabase
import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.records.RoomPrayerRecordRepository
import io.github.sooppark.oratio.core.data.rosary.DataStoreRosaryRepository
import io.github.sooppark.oratio.core.data.rosary.RosaryRepository
import io.github.sooppark.oratio.core.data.settings.DataStoreSettingsRepository
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob

/**
 * 저장소를 쓰는 리포지토리 모음. 플랫폼 팩토리(Android는 `createDataComponents(context)`, iOS는
 * `createDataComponents()`)가 프로세스당 한 번 만들고 앱 그래프가 들고 있다. DataStore는 파일당
 * 인스턴스를 하나만 허용하므로 이것을 두 번 만들면 안 된다. 설정과 진행 중인 묵주기도는 별도 파일이다
 * (묵주기도는 탭할 때마다 기록한다).
 */
class DataComponents internal constructor(
    val settings: SettingsRepository,
    val rosary: RosaryRepository,
    val prayerRecords: PrayerRecordRepository,
    val novenas: NovenaRepository,
)

internal fun dataComponents(
    database: OratioDatabase,
    settingsStore: DataStore<Preferences>,
    rosaryStore: DataStore<Preferences>,
): DataComponents =
    DataComponents(
        settings = DataStoreSettingsRepository(settingsStore),
        rosary = DataStoreRosaryRepository(rosaryStore),
        prayerRecords = RoomPrayerRecordRepository(database.prayerCheckDao()),
        novenas = RoomNovenaRepository(database.novenaDao()),
    )

/** 모든 플랫폼에서 같은 드라이버(번들 SQLite)를 쓰고, 쿼리는 메인 스레드 밖에서 돌린다. */
internal fun RoomDatabase.Builder<OratioDatabase>.buildOratioDatabase(): OratioDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

/** 프로세스가 사는 동안 유지한다. 이것이 받쳐 주는 DataStore와 같다. */
internal fun dataStoreScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
