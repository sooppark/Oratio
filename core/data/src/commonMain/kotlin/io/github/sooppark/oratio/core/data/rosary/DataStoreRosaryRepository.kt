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
 * 자체 DataStore Preferences 파일(설정 파일과 별개)에 두는 [RosaryRepository]. 묵주기도는 탭할 때마다
 * 기록하고, 파일이 손상돼도 묵주기도만 초기화된다. 값은 신비의 저장 id, 일반 정수, ISO 날짜이며
 * enum 순서값은 쓰지 않는다.
 */
internal class DataStoreRosaryRepository(private val dataStore: DataStore<Preferences>) : RosaryRepository {

    // 읽을 수 없는 파일이 앱을 죽이면 안 된다. 진행 중인 것은 없고 기본 설정을 쓴다.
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

        /** 없으면 켜짐. */
        val HAPTICS = booleanPreferencesKey("rosary_haptics")

        /** 설정 파일 옆에 두는 파일 이름. DataStore Preferences는 확장자 `.preferences_pb`를 요구한다. */
        const val FILE_NAME = "oratio_rosary.preferences_pb"
    }
}

/** 네 값이 모두 있고 올바를 때만 진행 중인 묵주기도로 본다. */
private fun Preferences.toRosaryProgress(): RosaryProgress? {
    val mystery = this[DataStoreRosaryRepository.MYSTERY]?.let(RosaryMystery::fromStorageId) ?: return null
    val section = this[DataStoreRosaryRepository.SECTION]?.takeIf { it >= 0 } ?: return null
    val bead = this[DataStoreRosaryRepository.BEAD]?.takeIf { it >= 0 } ?: return null
    val prayerDay = this[DataStoreRosaryRepository.PRAYER_DAY]?.let(LocalDate.Formats.ISO::parseOrNull) ?: return null
    return RosaryProgress(mystery, section, bead, prayerDay)
}
