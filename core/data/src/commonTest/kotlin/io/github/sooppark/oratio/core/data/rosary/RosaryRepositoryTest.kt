package io.github.sooppark.oratio.core.data.rosary

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.sooppark.oratio.core.data.settings.createSettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okio.FileSystem
import okio.SYSTEM
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * 테스트마다 새 임시 디렉터리의 실제 파일에서 진행 중인 묵주기도를 검증한다(jvm, iOS 시뮬레이터).
 * SettingsRepositoryTest와 같다. 앱을 끄고 다시 열어도 진행 상태가 남아야 한다.
 */
class RosaryRepositoryTest {
    private val fileSystem = FileSystem.SYSTEM
    private val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "oratio-rosary-test-${Random.nextLong().toULong()}"
    private val path = directory / DataStoreRosaryRepository.FILE_NAME

    private val friday = LocalDate(2026, 10, 2)
    private val sunday = LocalDate(2026, 10, 4)
    private val sorrowfulSecondDecade = RosaryProgress(RosaryMystery.SORROWFUL, section = 2, bead = 4, prayerDay = friday)

    init {
        fileSystem.createDirectories(directory)
    }

    @AfterTest
    fun deleteDirectory() = fileSystem.deleteRecursively(directory)

    /** 테스트 파일을 가리키는 저장소다. 같은 파일을 다시 열기 전에 [job]을 취소한다(파일당 인스턴스는 하나). */
    private class Store(val dataStore: DataStore<Preferences>, val job: Job) {
        val repository = DataStoreRosaryRepository(dataStore)
    }

    private fun TestScope.openStore(): Store {
        val job = Job()
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler) + job)
        return Store(createSettingsDataStore(fileSystem, path, scope), job)
    }

    /** 파일이 없으면 진행 중인 묵주기도는 없고 진동은 켜져 있다. */
    @Test
    fun noFileMeansNoRosaryInProgressAndHapticsOn() = runTest {
        // given
        val store = openStore()

        // when & then
        assertNull(store.repository.progress.first())
        assertEquals(RosaryPreferences(hapticsEnabled = true), store.repository.preferences.first())
        store.job.cancelAndJoin()
    }

    /** 파일을 다시 열어도 진행 상태가 남는다. */
    @Test
    fun progressSurvivesReopeningTheFile() = runTest {
        // given
        val first = openStore()
        first.repository.save(sorrowfulSecondDecade)
        first.job.cancelAndJoin()

        // when
        val second = openStore()

        // then
        assertEquals(sorrowfulSecondDecade, second.repository.progress.first())
        second.job.cancelAndJoin()
    }

    /** 서수가 아니라 저장용 ID와 ISO 날짜로 저장한다. */
    @Test
    fun storesStorageIdAndIsoDayNotOrdinals() = runTest {
        // given
        val store = openStore()

        // when
        store.repository.save(sorrowfulSecondDecade)
        val raw = store.dataStore.data.first()

        // then
        assertEquals("sorrowful", raw[stringPreferencesKey("rosary_mystery")])
        assertEquals(2, raw[intPreferencesKey("rosary_section")])
        assertEquals(4, raw[intPreferencesKey("rosary_bead")])
        assertEquals("2026-10-02", raw[stringPreferencesKey("rosary_prayer_day")])
        store.job.cancelAndJoin()
    }

    /** clear는 진행 상태만 지우고 진동 선택은 남긴다. */
    @Test
    fun clearRemovesTheProgressButKeepsTheHapticsChoice() = runTest {
        // given
        val store = openStore()
        store.repository.setHapticsEnabled(false)
        store.repository.save(sorrowfulSecondDecade)

        // when
        store.repository.clear()

        // then
        assertNull(store.repository.progress.first())
        assertEquals(RosaryPreferences(hapticsEnabled = false), store.repository.preferences.first())
        val raw = store.dataStore.data.first()
        assertEquals(listOf("rosary_haptics"), raw.asMap().keys.map { it.name })
        store.job.cancelAndJoin()
    }

    /** 빠졌거나 알 수 없는 저장 값이 있으면 진행 상태가 없는 것으로 본다. */
    @Test
    fun incompleteOrUnknownStoredValuesMeanNoProgress() = runTest {
        // given
        val store = openStore()
        val cases: List<(MutablePreferences) -> Unit> = listOf(
            { it[stringPreferencesKey("rosary_mystery")] = "sorrowful-v2" },
            { it.remove(stringPreferencesKey("rosary_prayer_day")) },
            { it[stringPreferencesKey("rosary_prayer_day")] = "2026-13-40" },
            { it[intPreferencesKey("rosary_bead")] = -1 },
            { it[intPreferencesKey("rosary_section")] = -2 },
        )
        cases.forEachIndexed { case, damage ->
            // given
            store.repository.save(sorrowfulSecondDecade)

            // when
            store.dataStore.edit { damage(it) }

            // then
            assertNull(store.repository.progress.first(), "case $case")
        }
        store.job.cancelAndJoin()
    }

    /** 깨진 파일은 진행 상태가 없는 것으로 보고, 다음 저장은 동작한다. */
    @Test
    fun corruptFileMeansNoProgressAndTheNextSaveWorks() = runTest {
        // given
        fileSystem.write(path) { writeUtf8("not a protobuf \u0000\u0001\u0002") }
        val store = openStore()

        // when & then
        assertNull(store.repository.progress.first())
        assertEquals(RosaryPreferences(), store.repository.preferences.first())

        // when
        store.repository.save(sorrowfulSecondDecade)

        // then
        assertEquals(sorrowfulSecondDecade, store.repository.progress.first())
        store.job.cancelAndJoin()
    }

    /** 읽을 수 없는 파일은 진행 상태가 없고 진동은 켜진 것으로 본다. */
    @Test
    fun unreadableFileMeansNoProgressAndHapticsOn() = runTest {
        // given: 파일이 있어야 할 자리에 디렉터리가 있어서, 읽을 때 (깨진 파일이 아니라) IOException이 난다.
        fileSystem.createDirectory(path)
        val store = openStore()

        // when & then
        assertNull(store.repository.progress.first())
        assertEquals(RosaryPreferences(hapticsEnabled = true), store.repository.preferences.first())
        store.job.cancelAndJoin()
    }

    /** 진동 선택은 다시 열어도 남는다. */
    @Test
    fun hapticsChoiceSurvivesReopening() = runTest {
        // given
        val first = openStore()
        first.repository.setHapticsEnabled(false)
        first.job.cancelAndJoin()

        // when
        val second = openStore()

        // then
        assertFalse(second.repository.preferences.first().hapticsEnabled)
        second.job.cancelAndJoin()
    }

    /** 여러 번 저장하면 마지막 저장이 남는다. */
    @Test
    fun theLastOfSeveralSavesWins() = runTest {
        // given
        val store = openStore()

        // when
        (0..10).forEach { bead -> store.repository.save(sorrowfulSecondDecade.copy(bead = bead)) }

        // then
        assertEquals(10, store.repository.progress.first()?.bead)
        store.job.cancelAndJoin()
    }

    /** redate는 날짜만 바꾼다. */
    @Test
    fun redateTouchesOnlyTheDay() = runTest {
        // given
        val store = openStore()

        // when: 진행 중인 것이 없으면 옮길 것도 없고, 반쯤 쓴 진행 상태도 생기지 않는다.
        store.repository.redate(sunday)

        // then
        assertNull(store.repository.progress.first())
        assertNull(store.dataStore.data.first()[stringPreferencesKey("rosary_prayer_day")])

        // given
        store.repository.save(sorrowfulSecondDecade)

        // when
        store.repository.redate(sunday)

        // then
        assertEquals(sorrowfulSecondDecade.copy(prayerDay = sunday), store.repository.progress.first())
        store.job.cancelAndJoin()
    }
}
