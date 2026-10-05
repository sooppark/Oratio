package io.github.sooppark.oratio.core.data.rosary

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import okio.IOException

/**
 * [RosaryRepository] on its own DataStore Preferences file (not the settings file): the rosary is
 * written on every tap, and a corrupt file then resets only the rosary. Values are the mystery's
 * storage id, plain ints and the ISO day — never enum ordinals.
 */
internal class DataStoreRosaryRepository(private val dataStore: DataStore<Preferences>) : RosaryRepository {

    // An unreadable file must not crash the app: nothing in progress, default preferences.
    private val stored: Flow<Preferences> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }

    override val progress: Flow<RosaryProgress?> = stored.map { it.toRosaryProgress() }.distinctUntilChanged()

    override val preferences: Flow<RosaryPreferences> =
        stored.map { RosaryPreferences(hapticsEnabled = it[HAPTICS] ?: true) }.distinctUntilChanged()

    override suspend fun save(progress: RosaryProgress) {
        dataStore.edit { preferences ->
            preferences[MYSTERY] = progress.mystery.storageId
            preferences[SECTION] = progress.section
            preferences[BEAD] = progress.bead
            preferences[PRAYER_DAY] = progress.prayerDay.toString()
        }
    }

    override suspend fun redate(prayerDay: LocalDate) {
        dataStore.edit { preferences ->
            if (preferences.toRosaryProgress() != null) preferences[PRAYER_DAY] = prayerDay.toString()
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(MYSTERY)
            preferences.remove(SECTION)
            preferences.remove(BEAD)
            preferences.remove(PRAYER_DAY)
        }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[HAPTICS] = enabled }
    }

    internal companion object Keys {
        val MYSTERY = stringPreferencesKey("rosary_mystery")
        val SECTION = intPreferencesKey("rosary_section")
        val BEAD = intPreferencesKey("rosary_bead")
        val PRAYER_DAY = stringPreferencesKey("rosary_prayer_day")

        /** Absent = on. */
        val HAPTICS = booleanPreferencesKey("rosary_haptics")

        /** File name, next to the settings file; DataStore Preferences requires the `.preferences_pb` extension. */
        const val FILE_NAME = "oratio_rosary.preferences_pb"
    }
}

/** A rosary in progress only when all four values are present and valid. */
private fun Preferences.toRosaryProgress(): RosaryProgress? {
    val mystery = this[DataStoreRosaryRepository.MYSTERY]?.let(RosaryMystery::fromStorageId) ?: return null
    val section = this[DataStoreRosaryRepository.SECTION]?.takeIf { it >= 0 } ?: return null
    val bead = this[DataStoreRosaryRepository.BEAD]?.takeIf { it >= 0 } ?: return null
    val prayerDay = this[DataStoreRosaryRepository.PRAYER_DAY]?.let(LocalDate.Formats.ISO::parseOrNull) ?: return null
    return RosaryProgress(mystery, section, bead, prayerDay)
}
