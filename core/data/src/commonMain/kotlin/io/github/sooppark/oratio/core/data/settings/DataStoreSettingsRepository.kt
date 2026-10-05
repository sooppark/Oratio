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
 * [SettingsRepository] on DataStore Preferences. Values are stored as strings and ints — never
 * enum ordinals — so reordering or adding enum entries cannot corrupt saved settings. A value
 * this version does not understand falls back to its default (or is ignored, for checklist ids).
 */
internal class DataStoreSettingsRepository(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        // An unreadable file must not crash the app: show defaults (the next write replaces it).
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

        /** File name; DataStore Preferences requires the `.preferences_pb` extension. */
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
        // Absent = never edited → defaults. Present but empty = the user turned every item off.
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

// Any stored minute count is first clamped into one day, then normalized into the boundary window.
private const val MAX_BOUNDARY_MINUTES = 24 * 60 - 1

/**
 * Settings DataStore at [path] (a `.preferences_pb` file) on [fileSystem] — `FileSystem.SYSTEM` in
 * the app, a fake one in tests. A corrupt file is replaced by defaults. Exactly one instance per
 * file per process.
 */
internal fun createSettingsDataStore(fileSystem: FileSystem, path: Path, scope: CoroutineScope): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        storage = OkioStorage(fileSystem, PreferencesSerializer) { path },
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
    )
