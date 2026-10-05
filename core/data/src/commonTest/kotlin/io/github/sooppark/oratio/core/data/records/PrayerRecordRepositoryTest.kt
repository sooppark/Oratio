package io.github.sooppark.oratio.core.data.records

import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class PrayerRecordRepositoryTest {
    private val database = inMemoryOratioDatabase()
    private val dao = database.prayerCheckDao()
    private var nowMs = 1_000L
    private val repository = RoomPrayerRecordRepository(dao, object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(nowMs)
    })

    private val oct2 = LocalDate(2026, 10, 2)
    private val oct3 = LocalDate(2026, 10, 3)

    @AfterTest
    fun closeDatabase() = database.close()

    @Test
    fun emptyDayHasNoCompletedItems() = runTest {
        assertEquals(emptySet(), repository.completedOn(oct3).first())
    }

    @Test
    fun recordsAreKeptPerPrayerDay() = runTest {
        repository.setCompleted(oct2, ChecklistItem.ANGELUS, true)
        repository.setCompleted(oct3, ChecklistItem.ROSARY, true)
        repository.setCompleted(oct3, ChecklistItem.EXAMEN, true)

        assertEquals(setOf(ChecklistItem.ANGELUS), repository.completedOn(oct2).first())
        assertEquals(setOf(ChecklistItem.ROSARY, ChecklistItem.EXAMEN), repository.completedOn(oct3).first())
        assertEquals(emptySet(), repository.completedOn(LocalDate(2026, 10, 4)).first())
    }

    @Test
    fun checkingTwiceKeepsOneRowWithTheLatestTime() = runTest {
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, true)
        nowMs = 2_000L
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, true)

        assertEquals(listOf("angelus"), dao.itemsOn("2026-10-03").first())
        assertEquals(setOf(ChecklistItem.ANGELUS), repository.completedOn(oct3).first())
    }

    @Test
    fun uncheckDeletesTheRowAndUncheckingAgainIsHarmless() = runTest {
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, true)
        repository.setCompleted(oct3, ChecklistItem.ROSARY, true)

        repository.setCompleted(oct3, ChecklistItem.ANGELUS, false)
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, false)

        assertEquals(listOf("rosary"), dao.itemsOn("2026-10-03").first())
    }

    @Test
    fun storesIsoDayAndStorageIdNotOrdinals() = runTest {
        nowMs = 1_790_000_000_000L
        repository.setCompleted(LocalDate(2026, 1, 5), ChecklistItem.EVENING, true)

        assertEquals(listOf("evening"), dao.itemsOn("2026-01-05").first())
    }

    @Test
    fun flowEmitsEveryChange() = runTest {
        val emissions = Channel<Set<ChecklistItem>>(Channel.UNLIMITED)
        val collector = launch { repository.completedOn(oct3).collect { emissions.send(it) } }

        assertEquals(emptySet(), emissions.receive())
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, true)
        assertEquals(setOf(ChecklistItem.ANGELUS), emissions.receive())
        repository.setCompleted(oct3, ChecklistItem.ROSARY, true)
        assertEquals(setOf(ChecklistItem.ANGELUS, ChecklistItem.ROSARY), emissions.receive())
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, false)
        assertEquals(setOf(ChecklistItem.ROSARY), emissions.receive())

        collector.cancel()
    }

    @Test
    fun unknownItemIdsAreLeftOut() = runTest {
        dao.upsert(PrayerCheckEntity("2026-10-03", "novena:sacred-heart", 1L))
        repository.setCompleted(oct3, ChecklistItem.MORNING, true)

        assertEquals(setOf(ChecklistItem.MORNING), repository.completedOn(oct3).first())
        assertEquals(setOf("novena:sacred-heart", "morning"), dao.itemsOn("2026-10-03").first().toSet())
    }
}
