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
 * The storage-backed repositories, created once per process by the platform factory
 * (`createDataComponents(context)` on Android, `createDataComponents()` on iOS) and held by the
 * app graph. DataStore allows only one instance per file, so never create this twice. Settings and
 * the rosary in progress are separate files (the rosary is written on every tap).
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

/** Same driver on every platform (bundled SQLite), queries off the main thread. */
internal fun RoomDatabase.Builder<OratioDatabase>.buildOratioDatabase(): OratioDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

/** Lives as long as the process, like the DataStore it serves. */
internal fun dataStoreScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
