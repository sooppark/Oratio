package io.github.sooppark.oratio.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalTime
import okio.FileSystem
import okio.IOException
import okio.Path

/**
 * DataStore Preferences 위의 [SettingsRepository]. 값은 문자열과 정수로 저장하며 enum 순서값은 쓰지 않으므로
 * enum 항목의 순서를 바꾸거나 추가해도 저장된 설정이 망가지지 않는다. 이 버전이 이해하지 못하는 값은
 * 기본값으로 되돌린다(체크리스트 id는 무시한다).
 */
internal class DataStoreSettingsRepository(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        // 읽을 수 없는 파일이 앱을 죽이면 안 된다. 기본값을 보여 준다(다음 쓰기가 파일을 대체한다).
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toAppSettings() }
        .distinctUntilChanged()

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { preferences ->
            preferences.write(transform(preferences.toAppSettings()).normalized())
        }
    }

    internal companion object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PINNED_ACCENT = stringPreferencesKey("pinned_accent")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val PRAYER_SCALE_PERCENT = intPreferencesKey("prayer_scale_percent")
        val PRAYER_DAY_BOUNDARY_MINUTES = intPreferencesKey("prayer_day_boundary_minutes")
        val ENABLED_CHECKLIST = stringSetPreferencesKey("enabled_checklist")

        /** 파일 이름. DataStore Preferences는 확장자 `.preferences_pb`를 요구한다. */
        const val FILE_NAME = "oratio_settings.preferences_pb"
    }
}

internal fun Preferences.toAppSettings(): AppSettings {
    val defaults = AppSettings()
    return AppSettings(
        themeMode = this[DataStoreSettingsRepository.THEME_MODE]
            ?.let { id -> ThemeMode.entries.firstOrNull { it.storageId == id } }
            ?: defaults.themeMode,
        pinnedAccent = this[DataStoreSettingsRepository.PINNED_ACCENT]
            ?.let { id -> PinnedAccent.entries.firstOrNull { it.storageId == id } },
        highContrast = this[DataStoreSettingsRepository.HIGH_CONTRAST] ?: defaults.highContrast,
        prayerScalePercent = this[DataStoreSettingsRepository.PRAYER_SCALE_PERCENT] ?: defaults.prayerScalePercent,
        prayerDayBoundary = this[DataStoreSettingsRepository.PRAYER_DAY_BOUNDARY_MINUTES]
            ?.let { minutes -> minutes.coerceIn(0, MAX_BOUNDARY_MINUTES).let { LocalTime(it / 60, it % 60) } }
            ?: defaults.prayerDayBoundary,
        // 없음 = 편집한 적 없음 → 기본값. 있으나 비어 있음 = 사용자가 모든 항목을 껐다.
        enabledChecklist = this[DataStoreSettingsRepository.ENABLED_CHECKLIST]
            ?.mapNotNullTo(mutableSetOf()) { ChecklistItem.fromStorageId(it) }
            ?: defaults.enabledChecklist,
    ).normalized()
}

private fun MutablePreferences.write(settings: AppSettings) {
    this[DataStoreSettingsRepository.THEME_MODE] = settings.themeMode.storageId
    val pinned = settings.pinnedAccent
    if (pinned == null) {
        remove(DataStoreSettingsRepository.PINNED_ACCENT)
    } else {
        this[DataStoreSettingsRepository.PINNED_ACCENT] = pinned.storageId
    }
    this[DataStoreSettingsRepository.HIGH_CONTRAST] = settings.highContrast
    this[DataStoreSettingsRepository.PRAYER_SCALE_PERCENT] = settings.prayerScalePercent
    this[DataStoreSettingsRepository.PRAYER_DAY_BOUNDARY_MINUTES] =
        settings.prayerDayBoundary.hour * 60 + settings.prayerDayBoundary.minute
    this[DataStoreSettingsRepository.ENABLED_CHECKLIST] = settings.enabledChecklist.mapTo(mutableSetOf()) { it.storageId }
}

// 저장된 분 값은 먼저 하루 안으로 맞춘 뒤 경계 구간으로 정규화한다.
private const val MAX_BOUNDARY_MINUTES = 24 * 60 - 1

/**
 * [fileSystem]의 [path](`.preferences_pb` 파일)에 있는 설정 DataStore. 앱에서는 `FileSystem.SYSTEM`,
 * 테스트에서는 가짜를 쓴다. 손상된 파일은 기본값으로 대체한다. 파일당 프로세스당 인스턴스는 정확히 하나다.
 */
internal fun createSettingsDataStore(fileSystem: FileSystem, path: Path, scope: CoroutineScope): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        storage = OkioStorage(fileSystem, PreferencesSerializer) { path },
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
    )
