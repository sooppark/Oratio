package com.soo.oratio.core.data.novena

import androidx.room3.useReaderConnection
import com.soo.oratio.core.data.records.inMemoryOratioDatabase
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

/** 운영과 같은 드라이버를 쓰는 인메모리 데이터베이스 위에서 [RoomNovenaRepository]를 검증한다(jvm, iOS 시뮬레이터). */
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

    /** 시작일 순으로 정렬해 읽고, 의도·종류·주기·생성 시각이 저장된다. */
    @Test
    fun createAndReadBackOrderedByStart() = runTest {
        // given
        val later = start(prayerDay = "2026-07-10")
        val earlier = start(NovenaDraft(NovenaKind.NINE, MysteryCycle.NONE, intention = " 어머니의 건강 "), "2026-07-03")

        // when
        val all = repository.novenas.first()

        // then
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

    /** 가져오기로 시작하면 이전 날들이 가져온 날로 표시된다. */
    @Test
    fun importMarksEarlierDays() = runTest {
        // when
        val id = start(fiftyFour.copy(todayDay = 23), "2026-07-25")
        val novena = read(id)

        // then
        assertEquals(date("2026-07-03"), novena.startDate)
        assertEquals(22, novena.importedThrough)
        assertEquals(NovenaDayStatus.IMPORTED, novena.status(22, date("2026-07-25")))
        assertEquals(NovenaDayStatus.TODAY, novena.status(23, date("2026-07-25")))
        assertEquals(date("2026-08-25"), novena.endDate)
    }

    /** 진행 중인 기도는 네 개까지이며, 보관하거나 끝내고 답을 정하면 자리가 난다. */
    @Test
    fun limitOfFourActive() = runTest {
        // given
        repeat(4) { start() }

        // when & then
        assertEquals(CreateResult.LimitReached, repository.create(fiftyFour, date("2026-07-03")))

        // given: 보관한 기도는 자리를 비운다.
        val first = repository.novenas.first().first().id

        // when
        assertTrue(repository.archive(first))
        start()

        // then
        assertEquals(CreateResult.LimitReached, repository.create(fiftyFour, date("2026-07-03")))

        // given: 끝난 기도도 자리를 비운다. 2026-09-01에는 07-03에 시작한 54일 기도 넷이 끝났지만, 답하지 않은 구간이 있으면 답할 때까지 진행 중이다.
        assertEquals(CreateResult.LimitReached, repository.create(fiftyFour, date("2026-09-01")))

        // when
        repository.novenas.first().filterNot { it.archived }.forEach { assertTrue(repository.keepMissed(it.id, date("2026-09-01"))) }
        start(prayerDay = "2026-09-01")

        // then
        assertEquals(CreateResult.Invalid(DraftProblem.DAY_OUT_OF_RANGE), repository.create(fiftyFour.copy(todayDay = 55), date("2026-09-01")))
    }

    /** 오늘 기도를 표시하고 되돌릴 수 있으며, 되돌리기를 반복해도 문제없다. */
    @Test
    fun markTodayAndUndo() = runTest {
        // given
        val id = start()

        // when
        assertTrue(repository.markPrayed(id, 1, date("2026-07-03"), RecordKind.ON_DAY))

        // then
        assertEquals(NovenaDayRecord(1, RecordKind.ON_DAY, date("2026-07-03"), Instant.fromEpochMilliseconds(nowMs)), read(id).records[1])

        // when
        repository.clearPrayed(id, 1)

        // then
        assertTrue(read(id).records.isEmpty())

        // when & then: 다시 지워도 문제없다.
        repository.clearPrayed(id, 1)
    }

    /** 읽기와 쓰기 사이에 호출자가 취소되어도 쓰기는 끝까지 마친다. */
    @Test
    fun aWriteFinishesWhenItsCallerIsCancelledBetweenTheReadAndTheWrite() = runTest {
        // given
        val id = start()

        // when: 탭한 직후 화면이 닫혀, 쓰기가 아직 novena를 읽는 동안 그 scope가 취소된다(launch는 읽기가 멈출 때까지 실행되다가 취소된다).
        val tap = launch(start = CoroutineStart.UNDISPATCHED) { repository.markPrayed(id, 1, date("2026-07-03"), RecordKind.ON_DAY) }
        tap.cancel()
        tap.join()

        // then
        assertNotNull(read(id).records[1], "the tap still counts")

        // when
        val created = launch(start = CoroutineStart.UNDISPATCHED) { repository.create(fiftyFour, date("2026-07-03")) }
        created.cancel()
        created.join()

        // then
        assertEquals(2, repository.novenas.first().size)
    }

    /** 지난 날은 그날 바친 것으로, 오늘은 보충으로 기록하며 마음을 바꾸면 기록을 바꾼다. */
    @Test
    fun backfillAndMakeup() = runTest {
        // given
        val id = start()
        val p = date("2026-07-10") // 8일차

        // when
        assertTrue(repository.markPrayed(id, 4, p, RecordKind.ON_DAY)) // 그날 바쳤어요
        assertTrue(repository.markPrayed(id, 5, p, RecordKind.MAKEUP)) // 오늘 보충했어요
        val novena = read(id)

        // then
        assertEquals(date("2026-07-06"), novena.records.getValue(4).prayedOn)
        assertEquals(p, novena.records.getValue(5).prayedOn)
        assertEquals(NovenaDayStatus.DONE, novena.status(4, p))
        assertEquals(NovenaDayStatus.MADE_UP, novena.status(5, p))

        // when: 마음을 바꾸면 기록을 바꾼다.
        assertTrue(repository.markPrayed(id, 5, p, RecordKind.ON_DAY))

        // then
        assertEquals(RecordKind.ON_DAY, read(id).records.getValue(5).kind)
    }

    /** 미래의 날, 가져온 날, 없는 기도에는 표시할 수 없다. */
    @Test
    fun futureAndImportedDaysCannotBeMarked() = runTest {
        // given
        val id = start(fiftyFour.copy(todayDay = 5), "2026-07-07")
        val p = date("2026-07-07")

        // when & then
        assertFalse(repository.markPrayed(id, 6, p, RecordKind.ON_DAY), "tomorrow")
        assertFalse(repository.markPrayed(id, 3, p, RecordKind.ON_DAY), "imported")
        assertFalse(repository.markPrayed(id, 5, p, RecordKind.MAKEUP), "today is not a make-up")
        assertFalse(repository.markPrayed(999, 5, p, RecordKind.ON_DAY), "no such novena")
        assertTrue(read(id).records.isEmpty())
    }

    /** 이어 가면 일정이 밀리고 기록은 그대로 남는다. */
    @Test
    fun continueShiftsTheScheduleAndKeepsHistory() = runTest {
        // given
        val id = start()
        (1..11).forEach { assertTrue(repository.markPrayed(id, it, date("2026-07-13"), RecordKind.ON_DAY)) }
        val p = date("2026-07-17") // 15일차이며 12–14일은 기록이 없다

        // when
        assertTrue(repository.continueMissed(id, p))
        val novena = read(id)

        // then
        assertEquals(listOf(NovenaShift(1, 12, p)), novena.shifts)
        assertEquals(12, novena.dayOn(p))
        assertEquals(date("2026-08-28"), novena.endDate)
        assertEquals((1..11).toSet(), novena.records.keys)
        assertNull(novena.missedRun(p))
        assertFalse(repository.continueMissed(id, p), "nothing left to continue")
    }

    /** 오늘을 먼저 표시한 뒤 이어 가면 그 기록이 옮겨진 날로 이동한다. */
    @Test
    fun continueAfterTickingTodayMovesTheRecord() = runTest {
        // given
        val id = start()
        (1..11).forEach { repository.markPrayed(id, it, date("2026-07-13"), RecordKind.ON_DAY) }
        val p = date("2026-07-17")
        assertTrue(repository.markPrayed(id, 15, p, RecordKind.ON_DAY)) // 오늘을 먼저 표시했다

        // when
        assertTrue(repository.continueMissed(id, p))
        val novena = read(id)

        // then
        assertEquals((1..12).toSet(), novena.records.keys)
        assertEquals(NovenaDayRecord(12, RecordKind.ON_DAY, p, Instant.fromEpochMilliseconds(nowMs)), novena.records[12])
        assertEquals(NovenaDayStatus.DONE, novena.status(12, p))
    }

    /** 이후 날에 기록이 있으면 이어 가기를 거절하고 아무것도 쓰지 않는다. */
    @Test
    fun continueIsRefusedWhenLaterDaysHaveRecords() = runTest {
        // given: 규칙이 쓰지 않을 기록(07-18의 16일차)을 넣는다. 시계를 되돌린 경우와 같다.
        val id = start()
        (1..11).forEach { repository.markPrayed(id, it, date("2026-07-13"), RecordKind.ON_DAY) }
        dao.upsertDay(NovenaDayEntity(id, 16, "on_day", "2026-07-18", 1L))

        // when & then
        assertFalse(repository.continueMissed(id, date("2026-07-17")))
        assertTrue(read(id).shifts.isEmpty())
        assertEquals(0L, count("novena_shift"))
    }

    /** DAO가 다시 확인해 낡았거나 반복된 이어 가기를 거절한다. */
    @Test
    fun theDaoRecheckRefusesAStaleOrRepeatedContinue() = runTest {
        // given
        val id = start()
        val shift = NovenaShiftEntity(id, 1, 12, "2026-07-17", 1L)

        // when & then
        assertTrue(dao.applyContinue(shift, movedFrom = null))

        // when & then: 같은 읽기로 만든 두 번째 탭은 거절되고 아무것도 쓰지 않는다.
        assertFalse(dao.applyContinue(shift, movedFrom = null))
        assertEquals(1L, count("novena_shift"))

        // given: 이후 날에 기록이 생기기 전에 세운 계획이다.
        dao.upsertDay(NovenaDayEntity(id, 20, "on_day", "2026-07-25", 1L))

        // when & then: 거절된다.
        assertFalse(dao.applyContinue(NovenaShiftEntity(id, 2, 13, "2026-07-20", 1L), movedFrom = null))
        assertEquals(1L, count("novena_shift"))
    }

    /** 그대로 두기는 앞으로만 움직인다. */
    @Test
    fun keepMissedOnlyMovesForward() = runTest {
        // given
        val id = start()
        (1..11).forEach { repository.markPrayed(id, it, date("2026-07-13"), RecordKind.ON_DAY) }

        // when
        assertTrue(repository.keepMissed(id, date("2026-07-17"))) // 12–14일 구간

        // then
        assertEquals(14, read(id).missedAcknowledgedThrough)
        assertNull(read(id).missedRun(date("2026-07-17")))
        assertFalse(repository.keepMissed(id, date("2026-07-17")), "nothing left to ask about")

        // when: 더 오래된 확인이 늦게 도착해도 SQL은 큰 값을 유지한다.
        dao.acknowledgeMissed(id, 3)

        // then
        assertEquals(14, read(id).missedAcknowledgedThrough)
        assertEquals(15..15, read(id).missedRun(date("2026-07-18"))?.days)
    }

    /** 의향은 저장하고 다시 읽으며, 알림 열은 읽기만 한다. */
    @Test
    fun intentionRoundTripAndTheReminderColumnIsRead() = runTest {
        // given
        val id = start()

        // when
        repository.setIntention(id, "  아버지의 회복을 위하여\n")

        // then
        assertEquals(Intention("아버지의 회복을 위하여"), read(id).intention)

        // when
        repository.setIntention(id, "   ")

        // then
        assertNull(read(id).intention)

        // given: F5가 reminder_minutes를 쓰고, F3은 읽기만 한다.
        assertNull(read(id).reminderTime)
        val row = assertNotNull(dao.get(id)).novena

        // when
        dao.delete(id)
        dao.insert(row.copy(reminderMinutes = 21 * 60 + 30))

        // then
        assertEquals(LocalTime(21, 30), read(id).reminderTime)
    }

    /** 알림 시각은 분 단위로 저장하고(초는 버림) null로 끈다. 다른 기도의 시각은 그대로다. */
    @Test
    fun reminderTimeIsStoredInMinutesAndCanBeCleared() = runTest {
        // given
        val id = start()
        val other = start()

        // when
        repository.setReminderTime(id, LocalTime(21, 30, 45))

        // then
        assertEquals(LocalTime(21, 30), read(id).reminderTime)
        assertEquals(21 * 60 + 30, assertNotNull(dao.get(id)).novena.reminderMinutes)
        assertNull(read(other).reminderTime)

        // when
        repository.setReminderTime(id, null)

        // then
        assertNull(read(id).reminderTime)
        assertNull(assertNotNull(dao.get(id)).novena.reminderMinutes)
    }

    /** 삭제하면 그 기도의 일정 이동과 날 기록이 함께 지워지고 다른 기도는 남는다. */
    @Test
    fun deleteCascadesToShiftsAndDays() = runTest {
        // given
        val id = start()
        (1..3).forEach { repository.markPrayed(id, it, date("2026-07-05"), RecordKind.ON_DAY) }
        assertTrue(repository.continueMissed(id, date("2026-07-08")))
        val other = start()
        repository.markPrayed(other, 1, date("2026-07-03"), RecordKind.ON_DAY)
        assertEquals(4L, count("novena_day"))
        assertEquals(1L, count("novena_shift"))

        // when
        repository.delete(id)

        // then
        assertNull(repository.novena(id).first())
        assertEquals(1L, count("novena_day"))
        assertEquals(0L, count("novena_shift"))
        assertEquals(listOf(other), repository.novenas.first().map { it.id })
    }

    /** 보관은 되돌릴 수 없고 기록은 남는다. */
    @Test
    fun archiveIsOneWayAndKeepsRecords() = runTest {
        // given
        val id = start()
        repository.markPrayed(id, 1, date("2026-07-03"), RecordKind.ON_DAY)

        // when
        assertTrue(repository.archive(id))
        val archived = read(id)

        // then
        assertTrue(archived.archived)
        assertFalse(archived.isActive(date("2026-07-04")))
        assertEquals(setOf(1), archived.records.keys)
        assertFalse(repository.archive(id), "already archived")
        assertEquals(nowMs, assertNotNull(dao.get(id)).novena.archivedAtMs)
    }

    /** 날짜는 ISO 문자열로, 종류와 주기는 저장용 ID로 저장한다. */
    @Test
    fun storesIsoDatesAndStorageIds() = runTest {
        // given
        val id = start(NovenaDraft(NovenaKind.NINE, MysteryCycle.FOUR_DAY, todayDay = 3), "2026-12-31")

        // when
        repository.markPrayed(id, 3, date("2026-12-31"), RecordKind.ON_DAY)
        repository.markPrayed(id, 4, date("2027-01-02"), RecordKind.MAKEUP)
        val row = assertNotNull(dao.get(id))

        // then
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

    /** 알 수 없는 저장 값은 읽을 때 빼고, 행은 지우지 않는다. */
    @Test
    fun unknownStoredValuesAreLeftOut() = runTest {
        // given
        val good = start()
        val base = assertNotNull(dao.get(good)).novena.copy(id = 0)
        dao.insert(base.copy(kind = "rosary72"))
        dao.insert(base.copy(mysteryCycle = "five"))
        dao.insert(base.copy(mysteryCycle = "none")) // 54일 기도에는 허용되지 않는다
        dao.insert(base.copy(startDate = "2026-02-30"))
        dao.upsertDay(NovenaDayEntity(good, 99, "on_day", "2026-07-03", 1L))
        dao.upsertDay(NovenaDayEntity(good, 2, "skipped", "2026-07-04", 1L))
        dao.upsertDay(NovenaDayEntity(good, 3, "on_day", "07/05/2026", 1L))
        dao.insertShift(NovenaShiftEntity(good, 1, 70, "2026-07-10", 1L))
        dao.insertShift(NovenaShiftEntity(good, 2, 5, "2026-07-01", 1L)) // 거꾸로 가는 이동

        // when
        val all = repository.novenas.first()

        // then
        assertEquals(listOf(good), all.map { it.id })
        assertTrue(all.single().records.isEmpty())
        assertTrue(all.single().shifts.isEmpty())
        // 아무것도 지우지 않았다. 나중 버전이 이 행들을 읽을 수 있다.
        assertEquals(5L, count("novena"))
        assertEquals(3L, count("novena_day"))
        assertEquals(2L, count("novena_shift"))
    }

    /** 변경할 때마다 Flow가 값을 내보낸다. */
    @Test
    fun flowEmitsEveryChange() = runTest {
        // given
        val emissions = Channel<List<Novena>>(Channel.UNLIMITED)
        val collector = launch { repository.novenas.collect { emissions.send(it) } }

        // when & then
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
