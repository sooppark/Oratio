package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.app.navigation.NovenaFormMode
import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.NovenaDraft
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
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

    /** Collects the effects of a ViewModel like its Route does; the list fills as they arrive. */
    private fun <E> TestScope.effectsOf(effects: Flow<E>): List<E> {
        val received = mutableListOf<E>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { effects.collect { received += it } }
        runCurrent()
        return received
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
        collect(form.state)
        val created = effectsOf(form.effects)
        val prayerDay = assertNotNull(form.state.value).snapshot.prayerDay
        assertEquals(day("2026-07-25"), prayerDay)

        val draft = NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY, todayDay = 23, intention = " 감사 ")
        form.onIntent(NovenaFormIntent.Submitted(draft, prayerDay))
        form.onIntent(NovenaFormIntent.Submitted(draft, prayerDay)) // a second tap while saving
        runCurrent()
        assertEquals(listOf<NovenaFormEffect>(NovenaFormEffect.Created(1)), created)
        form.onIntent(NovenaFormIntent.Submitted(draft, prayerDay)) // …and one after it was created
        runCurrent()
        assertEquals(1, repository.calls.count { it is FakeNovenaRepository.Call.Create })
        val stored = repository.stored.value.single()
        assertEquals(day("2026-07-03"), stored.startDate)
        assertEquals("감사", stored.intention?.text)

        repeat(3) { repository.create(NovenaDraft(NovenaKind.NINE, MysteryCycle.NONE), prayerDay) }
        val second = NovenaFormViewModel(today, repository, scope = backgroundScope)
        collect(second.state)
        val notCreated = effectsOf(second.effects)
        assertEquals(true, second.state.value?.atCap)
        second.onIntent(NovenaFormIntent.Submitted(NovenaDraft(NovenaKind.NINE, MysteryCycle.NONE), prayerDay))
        runCurrent()
        assertEquals(true, second.state.value?.limitReached)
        assertEquals(emptyList(), notCreated)
        assertEquals(4, repository.stored.value.size)
    }

    @Test
    fun intentionIsTrimmedAndCanBeCleared() = runTest {
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(intention = "옛 메모")).id
        val memo = NovenaIntentionViewModel(repository, id, scope = backgroundScope)
        runCurrent()
        val effects = effectsOf(memo.effects)
        assertEquals("옛 메모", memo.state.value.initialText)
        assertEquals(emptyList(), effects)

        memo.onIntent(NovenaIntentionIntent.SaveClicked("  어머니의 건강을 위하여 \n"))
        runCurrent()
        assertEquals(listOf<NovenaIntentionEffect>(NovenaIntentionEffect.Saved), effects)
        assertEquals("어머니의 건강을 위하여", repository.stored.value.single().intention?.text)

        memo.onIntent(NovenaIntentionIntent.SaveClicked(null))
        runCurrent()
        assertNull(repository.stored.value.single().intention)
        assertEquals(2, effects.size)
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
        list.onIntent(NovenaListIntent.ContinueMissedClicked(id, shown.prayerDay))
        runCurrent()
        assertEquals(FakeNovenaRepository.Call.Continue(id, day("2026-07-17")), repository.calls.last())
        assertEquals(day("2026-07-17"), repository.stored.value.single().plannedDate(12))

        list.onIntent(NovenaListIntent.KeepMissedClicked(id, day("2026-07-18")))
        runCurrent()
        assertEquals(FakeNovenaRepository.Call.Keep(id, day("2026-07-18")), repository.calls.last())
    }

    @Test
    fun detailMarksTheShownPrayerDayAt0259() = runTest {
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(onDay = 1..26)).id
        // 2026-07-30 02:59: the prayer day is still 07-29, day 27 (청원's last day).
        val detail = NovenaDetailViewModel(today("2026-07-30T02:59:00"), repository, id, scope = backgroundScope)
        collect(detail.state)
        val shown = assertNotNull(detail.state.value as? NovenaDetailContent.Shown).state
        assertEquals(27, shown.today.day)
        assertEquals("27일째 · 청원", shown.today.title)

        advance(1.minutes) // the clock passes 03:00 before the tap lands
        detail.onIntent(NovenaDetailIntent.DayChecked(27, done = true, prayerDay = shown.prayerDay))
        runCurrent()
        assertEquals(FakeNovenaRepository.Call.Mark(id, 27, day("2026-07-29"), RecordKind.ON_DAY), repository.calls.last())
        assertEquals(day("2026-07-29"), repository.stored.value.single().records.getValue(27).prayedOn)
        // The screen has turned to day 28 (감사), not ticked.
        val turned = assertNotNull(detail.state.value as? NovenaDetailContent.Shown).state.today
        assertEquals(28, turned.day)
        assertEquals("28일째 · 감사", turned.title)
        assertEquals(false, turned.done)
    }

    @Test
    fun detailActionsReachTheRepository() = runTest {
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(onDay = 1..11)).id
        val detail = NovenaDetailViewModel(today("2026-07-17T20:00:00"), repository, id, scope = backgroundScope)
        collect(detail.state)
        val effects = effectsOf(detail.effects)
        val p = day("2026-07-17")

        val makeup = DayAction(DayAction.Kind.MAKEUP, "보충하기", hint = null)
        val clear = DayAction(DayAction.Kind.CLEAR, "기록 지우기", hint = null)
        detail.onIntent(NovenaDetailIntent.DayActionChosen(12, makeup, p))
        detail.onIntent(NovenaDetailIntent.KeepMissedClicked(p))
        detail.onIntent(NovenaDetailIntent.DayActionChosen(12, clear, p))
        detail.onIntent(NovenaDetailIntent.ContinueMissedClicked(p))
        detail.onIntent(NovenaDetailIntent.ArchiveConfirmed)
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

        assertEquals(emptyList(), effects) // archived, not gone

        detail.onIntent(NovenaDetailIntent.DeleteConfirmed)
        runCurrent()
        assertEquals(NovenaDetailContent.Gone, detail.state.value)
        assertEquals(listOf<NovenaDetailEffect>(NovenaDetailEffect.Gone), effects)
    }

    @Test
    fun aNovenaThatNeverExistedSendsGoneOnce() = runTest {
        val detail = NovenaDetailViewModel(today("2026-07-17T20:00:00"), FakeNovenaRepository(), novenaId = 99, scope = backgroundScope)
        collect(detail.state)
        val effects = effectsOf(detail.effects)

        assertEquals(NovenaDetailContent.Gone, detail.state.value)
        assertEquals(listOf<NovenaDetailEffect>(NovenaDetailEffect.Gone), effects)
    }

    @Test
    fun navigationIntentsAreEffectsAndWriteNothing() = runTest {
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(onDay = 1..11)).id
        val today = today("2026-07-17T20:00:00")

        val list = NovenaListViewModel(today, repository, scope = backgroundScope)
        val listEffects = effectsOf(list.effects)
        list.onIntent(NovenaListIntent.NovenaClicked(id))
        list.onIntent(NovenaListIntent.StartClicked(NovenaFormMode.IMPORT))
        list.onIntent(NovenaListIntent.BackClicked)

        val form = NovenaFormViewModel(today, repository, scope = backgroundScope)
        val formEffects = effectsOf(form.effects)
        form.onIntent(NovenaFormIntent.BackClicked)

        val detail = NovenaDetailViewModel(today, repository, id, scope = backgroundScope)
        val detailEffects = effectsOf(detail.effects)
        detail.onIntent(NovenaDetailIntent.OpenRosaryClicked(RosaryMystery.GLORIOUS))
        detail.onIntent(NovenaDetailIntent.EditIntentionClicked)
        detail.onIntent(NovenaDetailIntent.BackClicked)

        val memo = NovenaIntentionViewModel(repository, id, scope = backgroundScope)
        val memoEffects = effectsOf(memo.effects)
        memo.onIntent(NovenaIntentionIntent.BackClicked)
        runCurrent()

        assertEquals(
            listOf(NovenaListEffect.OpenDetail(id), NovenaListEffect.OpenForm(NovenaFormMode.IMPORT), NovenaListEffect.NavigateBack),
            listEffects,
        )
        assertEquals(listOf<NovenaFormEffect>(NovenaFormEffect.NavigateBack), formEffects)
        assertEquals(
            listOf(NovenaDetailEffect.OpenRosary(RosaryMystery.GLORIOUS), NovenaDetailEffect.OpenIntentionEditor, NovenaDetailEffect.NavigateBack),
            detailEffects,
        )
        assertEquals(listOf<NovenaIntentionEffect>(NovenaIntentionEffect.NavigateBack), memoEffects)
        assertEquals(emptyList(), repository.calls)
    }
}

