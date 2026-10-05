package io.github.sooppark.oratio.core.data.novena

import androidx.room3.useReaderConnection
import io.github.sooppark.oratio.core.data.records.inMemoryOratioDatabase
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/** [RoomNovenaRepository] on an in-memory database with the production driver (jvm + iOS simulator). */
class NovenaRepositoryTest {
    private val database = inMemoryOratioDatabase()
    private val dao = database.novenaDao()
    private var nowMs = 1_790_000_000_000L
    private val repository = RoomNovenaRepository(dao, object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(nowMs)
    })

    private val fiftyFour = NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY)

    @AfterTest
    fun closeDatabase() = database.close()

    private suspend fun start(draft: NovenaDraft = fiftyFour, prayerDay: String = "2026-07-03"): Long =
        assertIs<CreateResult.Created>(repository.create(draft, date(prayerDay))).id

    private suspend fun read(id: Long): Novena = assertNotNull(repository.novena(id).first())

    private suspend fun count(table: String): Long = database.useReaderConnection { connection ->
        connection.usePrepared("SELECT COUNT(*) FROM $table") { statement ->
            statement.step()
            statement.getLong(0)
        }
    }

    @Test
    fun createAndReadBackOrderedByStart() = runTest {
        val later = start(prayerDay = "2026-07-10")
        val earlier = start(NovenaDraft(NovenaKind.NINE, MysteryCycle.NONE, intention = " 어머니의 건강 "), "2026-07-03")

        val all = repository.novenas.first()
        assertEquals(listOf(earlier, later), all.map { it.id })
        val nine = all.first()
        assertEquals(NovenaKind.NINE, nine.kind)
        assertEquals(MysteryCycle.NONE, nine.cycle)
        assertEquals(date("2026-07-03"), nine.startDate)
        assertEquals(Intention("어머니의 건강"), nine.intention)
        assertEquals(Instant.fromEpochMilliseconds(nowMs), nine.createdAt)
        assertFalse(nine.archived)
        assertTrue(nine.records.isEmpty() && nine.shifts.isEmpty())
    }

    @Test
    fun importMarksEarlierDays() = runTest {
        val id = start(fiftyFour.copy(todayDay = 23), "2026-07-25")
        val novena = read(id)
        assertEquals(date("2026-07-03"), novena.startDate)
        assertEquals(22, novena.importedThrough)
        assertEquals(NovenaDayStatus.IMPORTED, novena.status(22, date("2026-07-25")))
        assertEquals(NovenaDayStatus.TODAY, novena.status(23, date("2026-07-25")))
        assertEquals(date("2026-08-25"), novena.endDate)
    }

    @Test
    fun limitOfFourActive() = runTest {
        repeat(4) { start() }
        assertEquals(CreateResult.LimitReached, repository.create(fiftyFour, date("2026-07-03")))

        // An archived novena frees its slot.
        val first = repository.novenas.first().first().id
        assertTrue(repository.archive(first))
        start()
        assertEquals(CreateResult.LimitReached, repository.create(fiftyFour, date("2026-07-03")))

        // So does a finished one: on 2026-09-01 the four 54-day novenas from 07-03 have ended, but
        // their unanswered runs keep them active until answered.
        assertEquals(CreateResult.LimitReached, repository.create(fiftyFour, date("2026-09-01")))
        repository.novenas.first().filterNot { it.archived }.forEach { assertTrue(repository.keepMissed(it.id, date("2026-09-01"))) }
        start(prayerDay = "2026-09-01")
        assertEquals(CreateResult.Invalid(DraftProblem.DAY_OUT_OF_RANGE), repository.create(fiftyFour.copy(todayDay = 55), date("2026-09-01")))
    }

    @Test
    fun markTodayAndUndo() = runTest {
        val id = start()
        assertTrue(repository.markPrayed(id, 1, date("2026-07-03"), RecordKind.ON_DAY))
        assertEquals(NovenaDayRecord(1, RecordKind.ON_DAY, date("2026-07-03"), Instant.fromEpochMilliseconds(nowMs)), read(id).records[1])

        repository.clearPrayed(id, 1)
        assertTrue(read(id).records.isEmpty())
        repository.clearPrayed(id, 1) // harmless
    }

    @Test
    fun aWriteFinishesWhenItsCallerIsCancelledBetweenTheReadAndTheWrite() = runTest {
        val id = start()
        // The screen is closed right after the tap: its scope is cancelled while the write is still
        // reading the novena (the launch runs until that read suspends, then is cancelled).
        val tap = launch(start = CoroutineStart.UNDISPATCHED) { repository.markPrayed(id, 1, date("2026-07-03"), RecordKind.ON_DAY) }
        tap.cancel()
        tap.join()
        assertNotNull(read(id).records[1], "the tap still counts")

        val created = launch(start = CoroutineStart.UNDISPATCHED) { repository.create(fiftyFour, date("2026-07-03")) }
        created.cancel()
        created.join()
        assertEquals(2, repository.novenas.first().size)
    }

    @Test
    fun backfillAndMakeup() = runTest {
        val id = start()
        val p = date("2026-07-10") // day 8
        assertTrue(repository.markPrayed(id, 4, p, RecordKind.ON_DAY)) // 그날 바쳤어요
        assertTrue(repository.markPrayed(id, 5, p, RecordKind.MAKEUP)) // 오늘 보충했어요
        val novena = read(id)
        assertEquals(date("2026-07-06"), novena.records.getValue(4).prayedOn)
        assertEquals(p, novena.records.getValue(5).prayedOn)
        assertEquals(NovenaDayStatus.DONE, novena.status(4, p))
        assertEquals(NovenaDayStatus.MADE_UP, novena.status(5, p))

        // Changing one's mind replaces the record.
        assertTrue(repository.markPrayed(id, 5, p, RecordKind.ON_DAY))
        assertEquals(RecordKind.ON_DAY, read(id).records.getValue(5).kind)
    }

    @Test
    fun futureAndImportedDaysCannotBeMarked() = runTest {
        val id = start(fiftyFour.copy(todayDay = 5), "2026-07-07")
        val p = date("2026-07-07")
        assertFalse(repository.markPrayed(id, 6, p, RecordKind.ON_DAY), "tomorrow")
        assertFalse(repository.markPrayed(id, 3, p, RecordKind.ON_DAY), "imported")
        assertFalse(repository.markPrayed(id, 5, p, RecordKind.MAKEUP), "today is not a make-up")
        assertFalse(repository.markPrayed(999, 5, p, RecordKind.ON_DAY), "no such novena")
        assertTrue(read(id).records.isEmpty())
    }

    @Test
    fun continueShiftsTheScheduleAndKeepsHistory() = runTest {
        val id = start()
        (1..11).forEach { assertTrue(repository.markPrayed(id, it, date("2026-07-13"), RecordKind.ON_DAY)) }
        val p = date("2026-07-17") // day 15; 12–14 not recorded

        assertTrue(repository.continueMissed(id, p))
        val novena = read(id)
        assertEquals(listOf(NovenaShift(1, 12, p)), novena.shifts)
        assertEquals(12, novena.dayOn(p))
        assertEquals(date("2026-08-28"), novena.endDate)
        assertEquals((1..11).toSet(), novena.records.keys)
        assertNull(novena.missedRun(p))
        assertFalse(repository.continueMissed(id, p), "nothing left to continue")
    }

    @Test
    fun continueAfterTickingTodayMovesTheRecord() = runTest {
        val id = start()
        (1..11).forEach { repository.markPrayed(id, it, date("2026-07-13"), RecordKind.ON_DAY) }
        val p = date("2026-07-17")
        assertTrue(repository.markPrayed(id, 15, p, RecordKind.ON_DAY)) // ticked today first

        assertTrue(repository.continueMissed(id, p))
        val novena = read(id)
        assertEquals((1..12).toSet(), novena.records.keys)
        assertEquals(NovenaDayRecord(12, RecordKind.ON_DAY, p, Instant.fromEpochMilliseconds(nowMs)), novena.records[12])
        assertEquals(NovenaDayStatus.DONE, novena.status(12, p))
    }

    @Test
    fun continueIsRefusedWhenLaterDaysHaveRecords() = runTest {
        val id = start()
        (1..11).forEach { repository.markPrayed(id, it, date("2026-07-13"), RecordKind.ON_DAY) }
        // A record the rules would never write (day 16 on 07-18), as if the clock had been moved back.
        dao.upsertDay(NovenaDayEntity(id, 16, "on_day", "2026-07-18", 1L))

        assertFalse(repository.continueMissed(id, date("2026-07-17")))
        assertTrue(read(id).shifts.isEmpty())
        assertEquals(0L, count("novena_shift"))
    }

    @Test
    fun theDaoRecheckRefusesAStaleOrRepeatedContinue() = runTest {
        val id = start()
        val shift = NovenaShiftEntity(id, 1, 12, "2026-07-17", 1L)
        assertTrue(dao.applyContinue(shift, movedFrom = null))
        // A second tap built from the same read: refused, nothing written.
        assertFalse(dao.applyContinue(shift, movedFrom = null))
        assertEquals(1L, count("novena_shift"))
        // A plan made before a record appeared on a later day: refused.
        dao.upsertDay(NovenaDayEntity(id, 20, "on_day", "2026-07-25", 1L))
        assertFalse(dao.applyContinue(NovenaShiftEntity(id, 2, 13, "2026-07-20", 1L), movedFrom = null))
        assertEquals(1L, count("novena_shift"))
    }

    @Test
    fun keepMissedOnlyMovesForward() = runTest {
        val id = start()
        (1..11).forEach { repository.markPrayed(id, it, date("2026-07-13"), RecordKind.ON_DAY) }
        assertTrue(repository.keepMissed(id, date("2026-07-17"))) // run 12–14
        assertEquals(14, read(id).missedAcknowledgedThrough)
        assertNull(read(id).missedRun(date("2026-07-17")))
        assertFalse(repository.keepMissed(id, date("2026-07-17")), "nothing left to ask about")

        // The SQL keeps the larger value even if an older acknowledgement arrives late.
        dao.acknowledgeMissed(id, 3)
        assertEquals(14, read(id).missedAcknowledgedThrough)
        assertEquals(15..15, read(id).missedRun(date("2026-07-18"))?.days)
    }

    @Test
    fun intentionRoundTripAndTheReminderColumnIsRead() = runTest {
        val id = start()
        repository.setIntention(id, "  아버지의 회복을 위하여\n")
        assertEquals(Intention("아버지의 회복을 위하여"), read(id).intention)
        repository.setIntention(id, "   ")
        assertNull(read(id).intention)

        // F5 will write reminder_minutes; F3 only reads it.
        assertNull(read(id).reminderTime)
        val row = assertNotNull(dao.get(id)).novena
        dao.delete(id)
        dao.insert(row.copy(reminderMinutes = 21 * 60 + 30))
        assertEquals(LocalTime(21, 30), read(id).reminderTime)
    }

    @Test
    fun deleteCascadesToShiftsAndDays() = runTest {
        val id = start()
        (1..3).forEach { repository.markPrayed(id, it, date("2026-07-05"), RecordKind.ON_DAY) }
        assertTrue(repository.continueMissed(id, date("2026-07-08")))
        val other = start()
        repository.markPrayed(other, 1, date("2026-07-03"), RecordKind.ON_DAY)
        assertEquals(4L, count("novena_day"))
        assertEquals(1L, count("novena_shift"))

        repository.delete(id)
        assertNull(repository.novena(id).first())
        assertEquals(1L, count("novena_day"))
        assertEquals(0L, count("novena_shift"))
        assertEquals(listOf(other), repository.novenas.first().map { it.id })
    }

    @Test
    fun archiveIsOneWayAndKeepsRecords() = runTest {
        val id = start()
        repository.markPrayed(id, 1, date("2026-07-03"), RecordKind.ON_DAY)
        assertTrue(repository.archive(id))
        val archived = read(id)
        assertTrue(archived.archived)
        assertFalse(archived.isActive(date("2026-07-04")))
        assertEquals(setOf(1), archived.records.keys)
        assertFalse(repository.archive(id), "already archived")
        assertEquals(nowMs, assertNotNull(dao.get(id)).novena.archivedAtMs)
    }

    @Test
    fun storesIsoDatesAndStorageIds() = runTest {
        val id = start(NovenaDraft(NovenaKind.NINE, MysteryCycle.FOUR_DAY, todayDay = 3), "2026-12-31")
        repository.markPrayed(id, 3, date("2026-12-31"), RecordKind.ON_DAY)
        repository.markPrayed(id, 4, date("2027-01-02"), RecordKind.MAKEUP)
        val row = assertNotNull(dao.get(id))
        assertEquals("novena9", row.novena.kind)
        assertEquals("2026-12-29", row.novena.startDate)
        assertEquals("four", row.novena.mysteryCycle)
        assertEquals(2, row.novena.importedThrough)
        assertEquals(nowMs, row.novena.createdAtMs)
        assertEquals(
            listOf(
                NovenaDayEntity(id, 3, "on_day", "2026-12-31", nowMs),
                NovenaDayEntity(id, 4, "makeup", "2027-01-02", nowMs),
            ),
            row.days.sortedBy { it.day },
        )
    }

    @Test
    fun unknownStoredValuesAreLeftOut() = runTest {
        val good = start()
        val base = assertNotNull(dao.get(good)).novena.copy(id = 0)
        dao.insert(base.copy(kind = "rosary72"))
        dao.insert(base.copy(mysteryCycle = "five"))
        dao.insert(base.copy(mysteryCycle = "none")) // not allowed for the 54-day novena
        dao.insert(base.copy(startDate = "2026-02-30"))
        dao.upsertDay(NovenaDayEntity(good, 99, "on_day", "2026-07-03", 1L))
        dao.upsertDay(NovenaDayEntity(good, 2, "skipped", "2026-07-04", 1L))
        dao.upsertDay(NovenaDayEntity(good, 3, "on_day", "07/05/2026", 1L))
        dao.insertShift(NovenaShiftEntity(good, 1, 70, "2026-07-10", 1L))
        dao.insertShift(NovenaShiftEntity(good, 2, 5, "2026-07-01", 1L)) // backwards

        val all = repository.novenas.first()
        assertEquals(listOf(good), all.map { it.id })
        assertTrue(all.single().records.isEmpty())
        assertTrue(all.single().shifts.isEmpty())
        // Nothing was deleted: a later version may still read these rows.
        assertEquals(5L, count("novena"))
        assertEquals(3L, count("novena_day"))
        assertEquals(2L, count("novena_shift"))
    }

    @Test
    fun flowEmitsEveryChange() = runTest {
        val emissions = Channel<List<Novena>>(Channel.UNLIMITED)
        val collector = launch { repository.novenas.collect { emissions.send(it) } }

        assertEquals(emptyList(), emissions.receive())
        val id = start()
        assertEquals(listOf(id), emissions.receive().map { it.id })
        repository.markPrayed(id, 1, date("2026-07-03"), RecordKind.ON_DAY)
        assertEquals(setOf(1), emissions.receive().single().records.keys)
        repository.setIntention(id, "감사")
        assertEquals(Intention("감사"), emissions.receive().single().intention)
        repository.delete(id)
        assertEquals(emptyList(), emissions.receive())

        collector.cancel()
    }
}
