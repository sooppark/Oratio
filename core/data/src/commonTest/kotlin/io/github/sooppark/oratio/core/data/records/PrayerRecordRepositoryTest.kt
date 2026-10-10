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

/** 인메모리 데이터베이스 위에서 [RoomPrayerRecordRepository]의 날짜별 체크 기록을 검증한다. */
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

    /** 기록이 없는 날은 완료한 항목이 없다. */
    @Test
    fun emptyDayHasNoCompletedItems() = runTest {
        // when & then
        assertEquals(emptySet(), repository.completedOn(oct3).first())
    }

    /** 기록은 기도일마다 따로 보관한다. */
    @Test
    fun recordsAreKeptPerPrayerDay() = runTest {
        // given
        repository.setCompleted(oct2, ChecklistItem.ANGELUS, true)
        repository.setCompleted(oct3, ChecklistItem.ROSARY, true)
        repository.setCompleted(oct3, ChecklistItem.EXAMEN, true)

        // when & then
        assertEquals(setOf(ChecklistItem.ANGELUS), repository.completedOn(oct2).first())
        assertEquals(setOf(ChecklistItem.ROSARY, ChecklistItem.EXAMEN), repository.completedOn(oct3).first())
        assertEquals(emptySet(), repository.completedOn(LocalDate(2026, 10, 4)).first())
    }

    /** 두 번 체크해도 행은 하나이고 가장 최근 시각을 쓴다. */
    @Test
    fun checkingTwiceKeepsOneRowWithTheLatestTime() = runTest {
        // given
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, true)
        nowMs = 2_000L

        // when
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, true)

        // then
        assertEquals(listOf("angelus"), dao.itemsOn("2026-10-03").first())
        assertEquals(setOf(ChecklistItem.ANGELUS), repository.completedOn(oct3).first())
    }

    /** 체크를 풀면 행이 지워지고, 다시 풀어도 문제없다. */
    @Test
    fun uncheckDeletesTheRowAndUncheckingAgainIsHarmless() = runTest {
        // given
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, true)
        repository.setCompleted(oct3, ChecklistItem.ROSARY, true)

        // when
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, false)
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, false)

        // then
        assertEquals(listOf("rosary"), dao.itemsOn("2026-10-03").first())
    }

    /** 서수가 아니라 ISO 날짜와 저장용 ID로 저장한다. */
    @Test
    fun storesIsoDayAndStorageIdNotOrdinals() = runTest {
        // given
        nowMs = 1_790_000_000_000L

        // when
        repository.setCompleted(LocalDate(2026, 1, 5), ChecklistItem.EVENING, true)

        // then
        assertEquals(listOf("evening"), dao.itemsOn("2026-01-05").first())
    }

    /** 변경할 때마다 Flow가 값을 내보낸다. */
    @Test
    fun flowEmitsEveryChange() = runTest {
        // given
        val emissions = Channel<Set<ChecklistItem>>(Channel.UNLIMITED)
        val collector = launch { repository.completedOn(oct3).collect { emissions.send(it) } }

        // when & then
        assertEquals(emptySet(), emissions.receive())
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, true)
        assertEquals(setOf(ChecklistItem.ANGELUS), emissions.receive())
        repository.setCompleted(oct3, ChecklistItem.ROSARY, true)
        assertEquals(setOf(ChecklistItem.ANGELUS, ChecklistItem.ROSARY), emissions.receive())
        repository.setCompleted(oct3, ChecklistItem.ANGELUS, false)
        assertEquals(setOf(ChecklistItem.ROSARY), emissions.receive())

        collector.cancel()
    }

    /** 알 수 없는 항목 ID는 읽을 때 빼고 행은 남긴다. */
    @Test
    fun unknownItemIdsAreLeftOut() = runTest {
        // given
        dao.upsert(PrayerCheckEntity("2026-10-03", "novena:sacred-heart", 1L))

        // when
        repository.setCompleted(oct3, ChecklistItem.MORNING, true)

        // then
        assertEquals(setOf(ChecklistItem.MORNING), repository.completedOn(oct3).first())
        assertEquals(setOf("novena:sacred-heart", "morning"), dao.itemsOn("2026-10-03").first().toSet())
    }
}
