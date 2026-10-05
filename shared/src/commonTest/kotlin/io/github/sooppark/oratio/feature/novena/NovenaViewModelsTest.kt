package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.NovenaDraft
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.time.TodayProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The F3 ViewModels against the in-memory repository, on a virtual clock in Seoul. */
@OptIn(ExperimentalCoroutinesApi::class) // test dispatchers, advanceTimeBy, runCurrent
class NovenaViewModelsTest {
    private val seoul = TimeZone.of("Asia/Seoul")

    private class SchedulerClock(private val scheduler: TestCoroutineScheduler, private val start: Instant) : Clock {
        override fun now(): Instant = start + scheduler.currentTime.milliseconds
    }

    private fun TestScope.today(start: String): TodayProvider =
        TodayProvider(SchedulerClock(testScheduler, LocalDateTime.parse(start).toInstant(seoul)), { seoul }, flowOf(LocalTime(3, 0)))

    /** Collects [flow] like a screen does, so `WhileSubscribed` state flows run. */
    private fun TestScope.collect(flow: Flow<*>) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }
        runCurrent()
    }

    private fun TestScope.advance(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    @Test
    fun createOpensTheNewNovenaOrReportsTheCap() = runTest {
        val repository = FakeNovenaRepository()
        val today = today("2026-07-25T12:00:00")
        val form = NovenaFormViewModel(today, repository, scope = backgroundScope)
        collect(form.context)
        val prayerDay = assertNotNull(form.context.value).snapshot.prayerDay
        assertEquals(day("2026-07-25"), prayerDay)

        val draft = NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY, todayDay = 23, intention = " 감사 ")
        form.submit(draft, prayerDay)
        form.submit(draft, prayerDay) // a second tap while saving
        runCurrent()
        assertEquals(FormOutcome.Created(1), form.outcome.value)
        assertEquals(1, repository.calls.count { it is FakeNovenaRepository.Call.Create })
        val created = repository.stored.value.single()
        assertEquals(day("2026-07-03"), created.startDate)
        assertEquals("감사", created.intention?.text)

        repeat(3) { repository.create(NovenaDraft(NovenaKind.NINE, MysteryCycle.NONE), prayerDay) }
        val second = NovenaFormViewModel(today, repository, scope = backgroundScope)
        collect(second.context)
        assertEquals(true, second.context.value?.atCap)
        second.submit(NovenaDraft(NovenaKind.NINE, MysteryCycle.NONE), prayerDay)
        runCurrent()
        assertEquals(FormOutcome.LimitReached, second.outcome.value)
        assertEquals(4, repository.stored.value.size)
    }

    @Test
    fun intentionIsTrimmedAndCanBeCleared() = runTest {
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(intention = "옛 메모")).id
        val memo = NovenaIntentionViewModel(repository, id, scope = backgroundScope)
        runCurrent()
        assertEquals("옛 메모", memo.initialText.value)

        memo.save("  어머니의 건강을 위하여 \n")
        runCurrent()
        assertTrue(memo.saved.value)
        assertEquals("어머니의 건강을 위하여", repository.stored.value.single().intention?.text)

        memo.save(null)
        runCurrent()
        assertNull(repository.stored.value.single().intention)
    }

    @Test
    fun listActionsUseTheShownPrayerDay() = runTest {
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(onDay = 1..11)).id
        // 02:59 on 07-18: the prayer day is still 07-17 (day 15); days 12–14 have no record.
        val list = NovenaListViewModel(today("2026-07-18T02:59:00"), repository, scope = backgroundScope)
        collect(list.state)
        val shown = assertNotNull(list.state.value)
        assertEquals(day("2026-07-17"), shown.prayerDay)
        assertNotNull(shown.active.single().prompt)

        advance(1.minutes) // 03:00: the screen turns to 07-18 …
        assertEquals(day("2026-07-18"), list.state.value?.prayerDay)
        // … but the tap belongs to the prompt the user was reading.
        list.continueMissed(id, shown.prayerDay)
        runCurrent()
        assertEquals(FakeNovenaRepository.Call.Continue(id, day("2026-07-17")), repository.calls.last())
        assertEquals(day("2026-07-17"), repository.stored.value.single().plannedDate(12))

        list.keepMissed(id, day("2026-07-18"))
        runCurrent()
        assertEquals(FakeNovenaRepository.Call.Keep(id, day("2026-07-18")), repository.calls.last())
    }

    @Test
    fun detailMarksTheShownPrayerDayAt0259() = runTest {
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(onDay = 1..26)).id
        // 2026-07-30 02:59: the prayer day is still 07-29, day 27 (청원's last day).
        val detail = NovenaDetailViewModel(today("2026-07-30T02:59:00"), repository, id, scope = backgroundScope)
        collect(detail.content)
        val shown = assertNotNull(detail.content.value as? NovenaDetailContent.Shown).state
        assertEquals(27, shown.today.day)
        assertEquals("27일째 · 청원", shown.today.title)

        advance(1.minutes) // the clock passes 03:00 before the tap lands
        detail.setDone(27, done = true, prayerDay = shown.prayerDay)
        runCurrent()
        assertEquals(FakeNovenaRepository.Call.Mark(id, 27, day("2026-07-29"), RecordKind.ON_DAY), repository.calls.last())
        assertEquals(day("2026-07-29"), repository.stored.value.single().records.getValue(27).prayedOn)
        // The screen has turned to day 28 (감사), not ticked.
        val turned = assertNotNull(detail.content.value as? NovenaDetailContent.Shown).state.today
        assertEquals(28, turned.day)
        assertEquals("28일째 · 감사", turned.title)
        assertEquals(false, turned.done)
    }

    @Test
    fun detailActionsReachTheRepository() = runTest {
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(onDay = 1..11)).id
        val detail = NovenaDetailViewModel(today("2026-07-17T20:00:00"), repository, id, scope = backgroundScope)
        collect(detail.content)
        val p = day("2026-07-17")

        detail.mark(12, RecordKind.MAKEUP, p)
        detail.keepMissed(p)
        detail.clear(12)
        detail.continueMissed(p)
        detail.archive()
        runCurrent()
        assertEquals(
            listOf(
                FakeNovenaRepository.Call.Mark(id, 12, p, RecordKind.MAKEUP),
                FakeNovenaRepository.Call.Keep(id, p),
                FakeNovenaRepository.Call.Clear(id, 12),
                FakeNovenaRepository.Call.Continue(id, p),
                FakeNovenaRepository.Call.Archive(id),
            ),
            repository.calls,
        )
        assertTrue(repository.stored.value.single().archived)

        detail.delete()
        runCurrent()
        assertEquals(NovenaDetailContent.Gone, detail.content.value)
    }
}

