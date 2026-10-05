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
 * The rosary in progress on a real file in a fresh temporary directory per test (jvm + iOS
 * simulator), like SettingsRepositoryTest: it must survive the app being killed and reopened.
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

    /** A store on the test file; cancel [job] before opening the same file again (one instance per file). */
    private class Store(val dataStore: DataStore<Preferences>, val job: Job) {
        val repository = DataStoreRosaryRepository(dataStore)
    }

    private fun TestScope.openStore(): Store {
        val job = Job()
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler) + job)
        return Store(createSettingsDataStore(fileSystem, path, scope), job)
    }

    @Test
    fun noFileMeansNoRosaryInProgressAndHapticsOn() = runTest {
        val store = openStore()
        assertNull(store.repository.progress.first())
        assertEquals(RosaryPreferences(hapticsEnabled = true), store.repository.preferences.first())
        store.job.cancelAndJoin()
    }

    @Test
    fun progressSurvivesReopeningTheFile() = runTest {
        val first = openStore()
        first.repository.save(sorrowfulSecondDecade)
        first.job.cancelAndJoin()

        val second = openStore()
        assertEquals(sorrowfulSecondDecade, second.repository.progress.first())
        second.job.cancelAndJoin()
    }

    @Test
    fun storesStorageIdAndIsoDayNotOrdinals() = runTest {
        val store = openStore()
        store.repository.save(sorrowfulSecondDecade)
        val raw = store.dataStore.data.first()

        assertEquals("sorrowful", raw[stringPreferencesKey("rosary_mystery")])
        assertEquals(2, raw[intPreferencesKey("rosary_section")])
        assertEquals(4, raw[intPreferencesKey("rosary_bead")])
        assertEquals("2026-10-02", raw[stringPreferencesKey("rosary_prayer_day")])
        store.job.cancelAndJoin()
    }

    @Test
    fun clearRemovesTheProgressButKeepsTheHapticsChoice() = runTest {
        val store = openStore()
        store.repository.setHapticsEnabled(false)
        store.repository.save(sorrowfulSecondDecade)
        store.repository.clear()

        assertNull(store.repository.progress.first())
        assertEquals(RosaryPreferences(hapticsEnabled = false), store.repository.preferences.first())
        val raw = store.dataStore.data.first()
        assertEquals(listOf("rosary_haptics"), raw.asMap().keys.map { it.name })
        store.job.cancelAndJoin()
    }

    @Test
    fun incompleteOrUnknownStoredValuesMeanNoProgress() = runTest {
        val store = openStore()
        val cases: List<(MutablePreferences) -> Unit> = listOf(
            { it[stringPreferencesKey("rosary_mystery")] = "sorrowful-v2" },
            { it.remove(stringPreferencesKey("rosary_prayer_day")) },
            { it[stringPreferencesKey("rosary_prayer_day")] = "2026-13-40" },
            { it[intPreferencesKey("rosary_bead")] = -1 },
            { it[intPreferencesKey("rosary_section")] = -2 },
        )
        cases.forEachIndexed { case, damage ->
            store.repository.save(sorrowfulSecondDecade)
            store.dataStore.edit { damage(it) }
            assertNull(store.repository.progress.first(), "case $case")
        }
        store.job.cancelAndJoin()
    }

    @Test
    fun corruptFileMeansNoProgressAndTheNextSaveWorks() = runTest {
        fileSystem.write(path) { writeUtf8("not a protobuf \u0000\u0001\u0002") }
        val store = openStore()

        assertNull(store.repository.progress.first())
        assertEquals(RosaryPreferences(), store.repository.preferences.first())
        store.repository.save(sorrowfulSecondDecade)
        assertEquals(sorrowfulSecondDecade, store.repository.progress.first())
        store.job.cancelAndJoin()
    }

    @Test
    fun unreadableFileMeansNoProgressAndHapticsOn() = runTest {
        // A directory where the file should be: reading fails with an IOException (not a corrupt file).
        fileSystem.createDirectory(path)
        val store = openStore()

        assertNull(store.repository.progress.first())
        assertEquals(RosaryPreferences(hapticsEnabled = true), store.repository.preferences.first())
        store.job.cancelAndJoin()
    }

    @Test
    fun hapticsChoiceSurvivesReopening() = runTest {
        val first = openStore()
        first.repository.setHapticsEnabled(false)
        first.job.cancelAndJoin()

        val second = openStore()
        assertFalse(second.repository.preferences.first().hapticsEnabled)
        second.job.cancelAndJoin()
    }

    @Test
    fun theLastOfSeveralSavesWins() = runTest {
        val store = openStore()
        (0..10).forEach { bead -> store.repository.save(sorrowfulSecondDecade.copy(bead = bead)) }
        assertEquals(10, store.repository.progress.first()?.bead)
        store.job.cancelAndJoin()
    }

    @Test
    fun redateTouchesOnlyTheDay() = runTest {
        val store = openStore()
        // Nothing in progress: nothing to move, and no half-written progress appears.
        store.repository.redate(sunday)
        assertNull(store.repository.progress.first())
        assertNull(store.dataStore.data.first()[stringPreferencesKey("rosary_prayer_day")])

        store.repository.save(sorrowfulSecondDecade)
        store.repository.redate(sunday)
        assertEquals(sorrowfulSecondDecade.copy(prayerDay = sunday), store.repository.progress.first())
        store.job.cancelAndJoin()
    }
}
