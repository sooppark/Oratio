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
 * 데이터베이스, 설정, 진행 중인 묵주기도를 Library/Application Support에 둔다(처음 쓸 때 만든다). 앱 전용이며
 * 파일 앱에는 보이지 않고 iCloud·기기 백업에 포함된다(docs/04 §6-3). 프로세스당 한 번만 부른다.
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
