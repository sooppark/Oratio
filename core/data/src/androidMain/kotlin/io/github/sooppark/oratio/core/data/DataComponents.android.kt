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
 * 데이터베이스는 앱 표준 데이터베이스 디렉터리에, 설정과 진행 중인 묵주기도는 `files/datastore/`에 둔다
 * (Jetpack `preferencesDataStoreFile` 도우미가 쓰는 위치이며, 묵주기도 파일은 설정 팩토리를 재사용한다).
 * 매니페스트가 백업을 허용하는 동안 모두 Android Auto Backup 대상이다(docs/04 §6-3). 프로세스당 한 번만 부른다.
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
