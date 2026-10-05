package io.github.sooppark.oratio.core.data

import android.content.Context
import androidx.room3.Room
import io.github.sooppark.oratio.core.data.records.OratioDatabase
import io.github.sooppark.oratio.core.data.records.OratioDatabaseConstructor
import io.github.sooppark.oratio.core.data.rosary.DataStoreRosaryRepository
import io.github.sooppark.oratio.core.data.settings.DataStoreSettingsRepository
import io.github.sooppark.oratio.core.data.settings.createSettingsDataStore
import okio.FileSystem
import okio.Path.Companion.toPath

/**
 * Database in the app's standard database directory, settings and the rosary in progress in
 * `files/datastore/` (where the Jetpack `preferencesDataStoreFile` helper puts them; the rosary file
 * reuses the settings factory). All are covered by Android Auto Backup while the manifest allows
 * backup (docs/04 §6-3). Call once per process.
 */
fun createDataComponents(context: Context): DataComponents {
    val app = context.applicationContext
    val database = Room.databaseBuilder(
        context = app,
        name = app.getDatabasePath(OratioDatabase.FILE_NAME).absolutePath,
        factory = OratioDatabaseConstructor::initialize,
    ).buildOratioDatabase()
    val settingsPath = app.filesDir.resolve("datastore/${DataStoreSettingsRepository.FILE_NAME}").absolutePath.toPath()
    val rosaryPath = app.filesDir.resolve("datastore/${DataStoreRosaryRepository.FILE_NAME}").absolutePath.toPath()
    return dataComponents(
        database,
        createSettingsDataStore(FileSystem.SYSTEM, settingsPath, dataStoreScope()),
        createSettingsDataStore(FileSystem.SYSTEM, rosaryPath, dataStoreScope()),
    )
}
