package io.github.sooppark.oratio.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import okio.FileSystem
import okio.SYSTEM
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Runs on the real file system in a fresh temporary directory per test (jvm + iOS simulator).
 * okio-fakefilesystem 3.9.1 cannot be used: it is built against `kotlinx.datetime.Clock`, which
 * kotlinx-datetime 0.7+ no longer has (NoSuchMethodError on the JVM).
 */
class SettingsRepositoryTest {
    private val fileSystem = FileSystem.SYSTEM
    private val directory = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "oratio-settings-test-${Random.nextLong().toULong()}"
    private val path = directory / DataStoreSettingsRepository.FILE_NAME

    init {
        fileSystem.createDirectories(directory)
    }

    @AfterTest
    fun deleteDirectory() = fileSystem.deleteRecursively(directory)

    /** A store on the shared fake file; cancel [job] before opening the same file again. */
    private class Store(val dataStore: DataStore<Preferences>, val job: Job) {
        val repository = DataStoreSettingsRepository(dataStore)
    }

    private fun TestScope.openStore(): Store {
        val job = Job()
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler) + job)
        return Store(createSettingsDataStore(fileSystem, path, scope), job)
    }

    private suspend fun Store.writeRaw(block: (MutablePreferences) -> Unit) {
        dataStore.edit { block(it) }
    }

    @Test
    fun noFileGivesDefaults() = runTest {
        val store = openStore()
        val settings = store.repository.settings.first()

        assertEquals(AppSettings(), settings)
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertNull(settings.pinnedAccent)
        assertEquals(100, settings.prayerScalePercent)
        assertEquals(LocalTime(3, 0), settings.prayerDayBoundary)
        assertEquals(setOf(ChecklistItem.ANGELUS, ChecklistItem.ROSARY), settings.enabledChecklist)
        store.job.cancelAndJoin()
    }

    @Test
    fun everyFieldSurvivesReopeningTheFile() = runTest {
        val changed = AppSettings(
            themeMode = ThemeMode.DARK,
            pinnedAccent = PinnedAccent.ROSE,
            highContrast = true,
            prayerScalePercent = 150,
            prayerDayBoundary = LocalTime(4, 30),
            enabledChecklist = setOf(ChecklistItem.MORNING, ChecklistItem.EXAMEN),
        )
        val first = openStore()
        first.repository.update { changed }
        first.job.cancelAndJoin()

        val second = openStore()
        assertEquals(changed, second.repository.settings.first())
        second.job.cancelAndJoin()
    }

    @Test
    fun storesStableStringsAndIntsNotOrdinals() = runTest {
        val store = openStore()
        store.repository.update {
            it.copy(themeMode = ThemeMode.LIGHT, pinnedAccent = PinnedAccent.GOLD, prayerDayBoundary = LocalTime(1, 15))
        }
        val raw = store.dataStore.data.first()

        assertEquals("light", raw[stringPreferencesKey("theme_mode")])
        assertEquals("gold", raw[stringPreferencesKey("pinned_accent")])
        assertEquals(75, raw[intPreferencesKey("prayer_day_boundary_minutes")])
        assertEquals(setOf("angelus", "rosary"), raw[stringSetPreferencesKey("enabled_checklist")])
        store.job.cancelAndJoin()
    }

    @Test
    fun unpinningRemovesTheKey() = runTest {
        val store = openStore()
        store.repository.update { it.copy(pinnedAccent = PinnedAccent.RED) }
        store.repository.update { it.copy(pinnedAccent = null) }

        assertNull(store.dataStore.data.first()[stringPreferencesKey("pinned_accent")])
        assertNull(store.repository.settings.first().pinnedAccent)
        store.job.cancelAndJoin()
    }

    @Test
    fun unknownStoredValuesFallBack() = runTest {
        val store = openStore()
        store.writeRaw {
            it[stringPreferencesKey("theme_mode")] = "sepia"
            it[stringPreferencesKey("pinned_accent")] = "blue"
            it[stringSetPreferencesKey("enabled_checklist")] = setOf("angelus", "novena:sacred-heart", "")
        }
        val settings = store.repository.settings.first()

        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertNull(settings.pinnedAccent)
        assertEquals(setOf(ChecklistItem.ANGELUS), settings.enabledChecklist)
        store.job.cancelAndJoin()
    }

    @Test
    fun emptyChecklistMeansEverythingTurnedOff() = runTest {
        val store = openStore()
        store.repository.update { it.copy(enabledChecklist = emptySet()) }

        assertEquals(emptySet(), store.repository.settings.first().enabledChecklist)
        store.job.cancelAndJoin()
    }

    @Test
    fun outOfRangeStoredNumbersAreClamped() = runTest {
        val store = openStore()
        val cases = listOf(
            // stored scale → read scale, stored boundary minutes → read boundary
            Triple(35, -5, Pair(90, LocalTime(0, 0))),
            Triple(999, 600, Pair(200, LocalTime(5, 0))),
            Triple(95, 299, Pair(100, LocalTime(4, 59))),
            Triple(144, 3_000, Pair(140, LocalTime(5, 0))),
        )
        cases.forEach { (scale, minutes, expected) ->
            store.writeRaw {
                it[intPreferencesKey("prayer_scale_percent")] = scale
                it[intPreferencesKey("prayer_day_boundary_minutes")] = minutes
            }
            val settings = store.repository.settings.first()
            assertEquals(expected.first, settings.prayerScalePercent, "scale $scale")
            assertEquals(expected.second, settings.prayerDayBoundary, "boundary $minutes")
        }
        store.job.cancelAndJoin()
    }

    @Test
    fun updatesAreClampedBeforeStoring() = runTest {
        val store = openStore()
        store.repository.update { it.copy(prayerScalePercent = 250, prayerDayBoundary = LocalTime(7, 0, 30)) }
        val raw = store.dataStore.data.first()

        assertEquals(200, raw[intPreferencesKey("prayer_scale_percent")])
        assertEquals(300, raw[intPreferencesKey("prayer_day_boundary_minutes")])
        store.job.cancelAndJoin()
    }

    @Test
    fun concurrentUpdatesAreAppliedOneAtATime() = runTest {
        val store = openStore()
        store.repository.update { it.copy(prayerScalePercent = 90) }

        val writers = List(11) { launch { store.repository.update { it.copy(prayerScalePercent = it.prayerScalePercent + 10) } } }
        val toggler = launch { store.repository.update { it.copy(highContrast = !it.highContrast) } }
        (writers + toggler).forEach { it.join() }

        val settings = store.repository.settings.first()
        assertEquals(200, settings.prayerScalePercent)
        assertEquals(true, settings.highContrast)
        store.job.cancelAndJoin()
    }

    @Test
    fun corruptFileIsReplacedByDefaults() = runTest {
        fileSystem.write(path) { writeUtf8("not a protobuf \u0000\u0001\u0002") }
        val store = openStore()

        assertEquals(AppSettings(), store.repository.settings.first())
        store.repository.update { it.copy(themeMode = ThemeMode.DARK) }
        assertEquals(ThemeMode.DARK, store.repository.settings.first().themeMode)
        store.job.cancelAndJoin()
    }

    @Test
    fun normalizeSnapsScaleToTheNearestStep() {
        assertEquals(90, AppSettings.normalizePrayerScale(Int.MIN_VALUE))
        assertEquals(90, AppSettings.normalizePrayerScale(94))
        assertEquals(100, AppSettings.normalizePrayerScale(95))
        assertEquals(190, AppSettings.normalizePrayerScale(194))
        assertEquals(200, AppSettings.normalizePrayerScale(195))
        assertEquals(200, AppSettings.normalizePrayerScale(Int.MAX_VALUE))
        (90..200 step 10).forEach { assertEquals(it, AppSettings.normalizePrayerScale(it)) }
    }

    @Test
    fun normalizeKeepsBoundaryMinutesWithinTheWindow() {
        assertEquals(LocalTime(0, 0), AppSettings.normalizeBoundary(LocalTime(0, 0)))
        assertEquals(LocalTime(3, 0), AppSettings.normalizeBoundary(LocalTime(3, 0, 59)))
        assertEquals(LocalTime(5, 0), AppSettings.normalizeBoundary(LocalTime(5, 0)))
        assertEquals(LocalTime(5, 0), AppSettings.normalizeBoundary(LocalTime(5, 1)))
        assertEquals(LocalTime(5, 0), AppSettings.normalizeBoundary(LocalTime(23, 59)))
    }

    @Test
    fun checklistStorageIdsAreStable() {
        assertEquals(
            listOf("angelus", "morning", "evening", "rosary", "examen"),
            ChecklistItem.entries.map { it.storageId },
        )
        ChecklistItem.entries.forEach { assertEquals(it, ChecklistItem.fromStorageId(it.storageId)) }
        assertNull(ChecklistItem.fromStorageId("ANGELUS"))
    }
}
