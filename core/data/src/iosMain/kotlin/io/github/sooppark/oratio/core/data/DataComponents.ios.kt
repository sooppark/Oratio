package io.github.sooppark.oratio.core.data

import androidx.room3.Room
import io.github.sooppark.oratio.core.data.records.OratioDatabase
import io.github.sooppark.oratio.core.data.records.OratioDatabaseConstructor
import io.github.sooppark.oratio.core.data.rosary.DataStoreRosaryRepository
import io.github.sooppark.oratio.core.data.settings.DataStoreSettingsRepository
import io.github.sooppark.oratio.core.data.settings.createSettingsDataStore
import kotlinx.cinterop.ExperimentalForeignApi
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/**
 * Database, settings and the rosary in progress in Library/Application Support (created on first
 * use): private to the app, not shown in the Files app, included in iCloud/device backups
 * (docs/04 §6-3). Call once per process.
 */
fun createDataComponents(): DataComponents {
    val directory = applicationSupportDirectory()
    val database = Room.databaseBuilder(
        name = "$directory/${OratioDatabase.FILE_NAME}",
        factory = OratioDatabaseConstructor::initialize,
    ).buildOratioDatabase()
    val settingsPath = "$directory/${DataStoreSettingsRepository.FILE_NAME}".toPath()
    val rosaryPath = "$directory/${DataStoreRosaryRepository.FILE_NAME}".toPath()
    return dataComponents(
        database,
        createSettingsDataStore(FileSystem.SYSTEM, settingsPath, dataStoreScope()),
        createSettingsDataStore(FileSystem.SYSTEM, rosaryPath, dataStoreScope()),
    )
}

@OptIn(ExperimentalForeignApi::class)
private fun applicationSupportDirectory(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return checkNotNull(url?.path) { "Application Support directory is unavailable" }
}
