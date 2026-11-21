package com.soo.oratio.core.data.settings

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
 * 테스트마다 새 임시 디렉터리의 실제 파일 시스템에서 실행한다(jvm, iOS 시뮬레이터).
 * okio-fakefilesystem 3.9.1은 쓸 수 없다. kotlinx-datetime 0.7 이상에 없는 `kotlinx.datetime.Clock`을 기준으로 빌드되어 있다(JVM에서 NoSuchMethodError).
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

    /** 같은 파일을 가리키는 저장소다. 같은 파일을 다시 열기 전에 [job]을 취소한다. */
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

    /** 파일이 없으면 기본값을 준다. */
    @Test
    fun noFileGivesDefaults() = runTest {
        // given
        val store = openStore()

        // when
        val settings = store.repository.settings.first()

        // then
        assertEquals(AppSettings(), settings)
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(100, settings.prayerScalePercent)
        assertEquals(LocalTime(3, 0), settings.prayerDayBoundary)
        assertEquals(setOf(ChecklistItem.ANGELUS, ChecklistItem.ROSARY), settings.enabledChecklist)
        store.job.cancelAndJoin()
    }

    /** 파일을 다시 열어도 모든 필드가 유지된다. */
    @Test
    fun everyFieldSurvivesReopeningTheFile() = runTest {
        // given
        val changed = AppSettings(
            themeMode = ThemeMode.DARK,
            highContrast = true,
            prayerScalePercent = 150,
            prayerDayBoundary = LocalTime(4, 30),
            enabledChecklist = setOf(ChecklistItem.MORNING, ChecklistItem.EXAMEN),
        )
        val first = openStore()
        first.repository.update { changed }
        first.job.cancelAndJoin()

        // when
        val second = openStore()

        // then
        assertEquals(changed, second.repository.settings.first())
        second.job.cancelAndJoin()
    }

    /** 서수가 아니라 바뀌지 않는 문자열과 정수로 저장한다. */
    @Test
    fun storesStableStringsAndIntsNotOrdinals() = runTest {
        // given
        val store = openStore()

        // when
        store.repository.update {
            it.copy(themeMode = ThemeMode.LIGHT, prayerDayBoundary = LocalTime(1, 15))
        }
        val raw = store.dataStore.data.first()

        // then
        assertEquals("light", raw[stringPreferencesKey("theme_mode")])
        assertEquals(75, raw[intPreferencesKey("prayer_day_boundary_minutes")])
        assertEquals(setOf("angelus", "rosary"), raw[stringSetPreferencesKey("enabled_checklist")])
        store.job.cancelAndJoin()
    }

    /** 없앤 "테마 색 고정"의 옛 값은 다음 저장 때 지워진다(2026-10-11). */
    @Test
    fun legacyPinnedAccentIsRemovedOnNextWrite() = runTest {
        // given
        val store = openStore()
        store.writeRaw { it[stringPreferencesKey("pinned_accent")] = "gold" }

        // when
        store.repository.update { it.copy(highContrast = true) }

        // then
        assertNull(store.dataStore.data.first()[stringPreferencesKey("pinned_accent")])
        store.job.cancelAndJoin()
    }

    /** 알 수 없는 저장 값은 기본값으로 되돌려 읽는다. */
    @Test
    fun unknownStoredValuesFallBack() = runTest {
        // given
        val store = openStore()
        store.writeRaw {
            it[stringPreferencesKey("theme_mode")] = "sepia"
            it[stringSetPreferencesKey("enabled_checklist")] = setOf("angelus", "novena:sacred-heart", "")
        }

        // when
        val settings = store.repository.settings.first()

        // then
        assertEquals(ThemeMode.SYSTEM, settings.themeMode)
        assertEquals(setOf(ChecklistItem.ANGELUS), settings.enabledChecklist)
        store.job.cancelAndJoin()
    }

    /** 체크리스트가 비어 있으면 전부 끈 것이다. */
    @Test
    fun emptyChecklistMeansEverythingTurnedOff() = runTest {
        // given
        val store = openStore()

        // when
        store.repository.update { it.copy(enabledChecklist = emptySet()) }

        // then
        assertEquals(emptySet(), store.repository.settings.first().enabledChecklist)
        store.job.cancelAndJoin()
    }

    /** 범위를 벗어난 저장 숫자는 범위 안으로 맞춰 읽는다. */
    @Test
    fun outOfRangeStoredNumbersAreClamped() = runTest {
        // given
        val store = openStore()
        val cases = listOf(
            // 저장한 배율 → 읽은 배율, 저장한 경계 분 → 읽은 경계
            Triple(35, -5, Pair(90, LocalTime(0, 0))),
            Triple(999, 600, Pair(200, LocalTime(5, 0))),
            Triple(95, 299, Pair(100, LocalTime(4, 59))),
            Triple(144, 3_000, Pair(140, LocalTime(5, 0))),
        )
        cases.forEach { (scale, minutes, expected) ->
            // given
            store.writeRaw {
                it[intPreferencesKey("prayer_scale_percent")] = scale
                it[intPreferencesKey("prayer_day_boundary_minutes")] = minutes
            }

            // when
            val settings = store.repository.settings.first()

            // then
            assertEquals(expected.first, settings.prayerScalePercent, "scale $scale")
            assertEquals(expected.second, settings.prayerDayBoundary, "boundary $minutes")
        }
        store.job.cancelAndJoin()
    }

    /** 저장하기 전에 값을 범위 안으로 맞춘다. */
    @Test
    fun updatesAreClampedBeforeStoring() = runTest {
        // given
        val store = openStore()

        // when
        store.repository.update { it.copy(prayerScalePercent = 250, prayerDayBoundary = LocalTime(7, 0, 30)) }
        val raw = store.dataStore.data.first()

        // then
        assertEquals(200, raw[intPreferencesKey("prayer_scale_percent")])
        assertEquals(300, raw[intPreferencesKey("prayer_day_boundary_minutes")])
        store.job.cancelAndJoin()
    }

    /** 동시에 들어온 갱신은 하나씩 차례로 적용된다. */
    @Test
    fun concurrentUpdatesAreAppliedOneAtATime() = runTest {
        // given
        val store = openStore()
        store.repository.update { it.copy(prayerScalePercent = 90) }

        // when
        val writers = List(11) { launch { store.repository.update { it.copy(prayerScalePercent = it.prayerScalePercent + 10) } } }
        val toggler = launch { store.repository.update { it.copy(highContrast = !it.highContrast) } }
        (writers + toggler).forEach { it.join() }

        // then
        val settings = store.repository.settings.first()
        assertEquals(200, settings.prayerScalePercent)
        assertEquals(true, settings.highContrast)
        store.job.cancelAndJoin()
    }

    /** 깨진 파일은 기본값으로 바뀌고 이후 갱신이 동작한다. */
    @Test
    fun corruptFileIsReplacedByDefaults() = runTest {
        // given
        fileSystem.write(path) { writeUtf8("not a protobuf \u0000\u0001\u0002") }
        val store = openStore()

        // when & then
        assertEquals(AppSettings(), store.repository.settings.first())

        // when
        store.repository.update { it.copy(themeMode = ThemeMode.DARK) }

        // then
        assertEquals(ThemeMode.DARK, store.repository.settings.first().themeMode)
        store.job.cancelAndJoin()
    }

    /** 배율은 가장 가까운 단계로 맞춘다. */
    @Test
    fun normalizeSnapsScaleToTheNearestStep() {
        // when & then
        assertEquals(90, AppSettings.normalizePrayerScale(Int.MIN_VALUE))
        assertEquals(90, AppSettings.normalizePrayerScale(94))
        assertEquals(100, AppSettings.normalizePrayerScale(95))
        assertEquals(190, AppSettings.normalizePrayerScale(194))
        assertEquals(200, AppSettings.normalizePrayerScale(195))
        assertEquals(200, AppSettings.normalizePrayerScale(Int.MAX_VALUE))
        (90..200 step 10).forEach { assertEquals(it, AppSettings.normalizePrayerScale(it)) }
    }

    /** 경계 시각은 허용 범위 안의 분 단위로 맞춘다. */
    @Test
    fun normalizeKeepsBoundaryMinutesWithinTheWindow() {
        // when & then
        assertEquals(LocalTime(0, 0), AppSettings.normalizeBoundary(LocalTime(0, 0)))
        assertEquals(LocalTime(3, 0), AppSettings.normalizeBoundary(LocalTime(3, 0, 59)))
        assertEquals(LocalTime(5, 0), AppSettings.normalizeBoundary(LocalTime(5, 0)))
        assertEquals(LocalTime(5, 0), AppSettings.normalizeBoundary(LocalTime(5, 1)))
        assertEquals(LocalTime(5, 0), AppSettings.normalizeBoundary(LocalTime(23, 59)))
    }

    /** 체크리스트 항목의 저장 ID는 바뀌지 않는다. */
    @Test
    fun checklistStorageIdsAreStable() {
        // when & then
        assertEquals(
            listOf("angelus", "morning", "evening", "rosary", "examen"),
            ChecklistItem.entries.map { it.storageId },
        )
        ChecklistItem.entries.forEach { assertEquals(it, ChecklistItem.fromStorageId(it.storageId)) }
        assertNull(ChecklistItem.fromStorageId("ANGELUS"))
    }

    /** 알림은 모두 꺼진 채로 시작한다. 그래야 첫 실행에 알림 권한을 묻지 않는다. */
    @Test
    fun remindersAreOffByDefault() = runTest {
        // given
        val store = openStore()

        // when
        val settings = store.repository.settings.first()

        // then
        assertEquals(emptySet(), settings.angelusReminders)
        assertNull(settings.rosaryReminder)
        store.job.cancelAndJoin()
    }

    /** 알림 설정은 파일을 다시 열어도 유지된다. */
    @Test
    fun reminderSettingsSurviveReopeningTheFile() = runTest {
        // given
        val changed = AppSettings(
            angelusReminders = setOf(AngelusSlot.MORNING, AngelusSlot.EVENING),
            rosaryReminder = LocalTime(20, 30),
        )
        val first = openStore()
        first.repository.update { changed }
        first.job.cancelAndJoin()

        // when
        val second = openStore()

        // then
        assertEquals(changed, second.repository.settings.first())
        second.job.cancelAndJoin()
    }

    /** 슬롯은 바뀌지 않는 문자열로, 시각은 하루 안의 분 정수로 저장하고 끄면 키를 지운다. */
    @Test
    fun reminderSettingsAreStoredAsStableValues() = runTest {
        // given
        val store = openStore()

        // when
        store.repository.update { it.copy(angelusReminders = setOf(AngelusSlot.MORNING, AngelusSlot.EVENING), rosaryReminder = LocalTime(20, 30, 45)) }
        val raw = store.dataStore.data.first()

        // then
        assertEquals(setOf("06", "18"), raw[stringSetPreferencesKey("angelus_reminders")])
        assertEquals(20 * 60 + 30, raw[intPreferencesKey("rosary_reminder_minutes")])

        // when
        store.repository.update { it.copy(rosaryReminder = null) }

        // then
        assertNull(store.dataStore.data.first()[intPreferencesKey("rosary_reminder_minutes")])
        store.job.cancelAndJoin()
    }

    /** 이 버전이 모르는 삼종기도 슬롯은 무시한다. */
    @Test
    fun unknownAngelusSlotsAreIgnored() = runTest {
        // given
        val store = openStore()
        store.writeRaw { it[stringSetPreferencesKey("angelus_reminders")] = setOf("06", "07", "noon", "") }

        // when
        val settings = store.repository.settings.first()

        // then
        assertEquals(setOf(AngelusSlot.MORNING), settings.angelusReminders)
        store.job.cancelAndJoin()
    }

    /** 범위 밖의 묵주기도 알림 분은 알림을 끈 것으로 읽는다. */
    @Test
    fun outOfRangeRosaryReminderMinutesTurnTheReminderOff() = runTest {
        // given
        val store = openStore()
        listOf(-1, 1_440, 99_999).forEach { minutes ->
            store.writeRaw { it[intPreferencesKey("rosary_reminder_minutes")] = minutes }

            // when
            val settings = store.repository.settings.first()

            // then
            assertNull(settings.rosaryReminder, "minutes $minutes")
        }
        store.job.cancelAndJoin()
    }

    /** 삼종기도 슬롯의 저장 ID와 시각은 바뀌지 않는다. */
    @Test
    fun angelusSlotStorageIdsAndHoursAreStable() {
        // when & then
        assertEquals(listOf("06", "12", "18"), AngelusSlot.entries.map { it.storageId })
        assertEquals(listOf(6, 12, 18), AngelusSlot.entries.map { it.hour })
        AngelusSlot.entries.forEach { assertEquals(it, AngelusSlot.fromStorageId(it.storageId)) }
        assertNull(AngelusSlot.fromStorageId("MORNING"))
    }
}
