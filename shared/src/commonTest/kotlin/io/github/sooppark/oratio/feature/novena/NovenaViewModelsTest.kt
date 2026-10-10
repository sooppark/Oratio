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

/** 서울 가상 시계에서 메모리 저장소를 쓰는 F3 ViewModel 테스트. */
@OptIn(ExperimentalCoroutinesApi::class) // 테스트 디스패처, advanceTimeBy, runCurrent
class NovenaViewModelsTest {
    private val seoul = TimeZone.of("Asia/Seoul")

    private class SchedulerClock(private val scheduler: TestCoroutineScheduler, private val start: Instant) : Clock {
        override fun now(): Instant = start + scheduler.currentTime.milliseconds
    }

    private fun TestScope.today(start: String): TodayProvider =
        TodayProvider(SchedulerClock(testScheduler, LocalDateTime.parse(start).toInstant(seoul)), { seoul }, flowOf(LocalTime(3, 0)))

    /** 화면처럼 [flow]를 수집해서 `WhileSubscribed` 상태 흐름이 동작하게 한다. */
    private fun TestScope.collect(flow: Flow<*>) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }
        runCurrent()
    }

    /** Route처럼 ViewModel의 effect를 수집한다. 목록은 effect가 도착하는 대로 채워진다. */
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
        // given
        val repository = FakeNovenaRepository()
        val today = today("2026-07-25T12:00:00")
        val form = NovenaFormViewModel(today, repository, scope = backgroundScope)
        collect(form.state)
        val created = effectsOf(form.effects)
        val prayerDay = assertNotNull(form.state.value).snapshot.prayerDay
        assertEquals(day("2026-07-25"), prayerDay)
        val draft = NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY, todayDay = 23, intention = " 감사 ")

        // when
        form.onIntent(NovenaFormIntent.Submitted(draft, prayerDay))
        form.onIntent(NovenaFormIntent.Submitted(draft, prayerDay)) // 저장 중에 두 번째로 누름
        runCurrent()

        // then
        assertEquals(listOf<NovenaFormEffect>(NovenaFormEffect.Created(1)), created)

        // when
        form.onIntent(NovenaFormIntent.Submitted(draft, prayerDay)) // …만든 뒤에도 한 번 더 누름
        runCurrent()

        // then
        assertEquals(1, repository.calls.count { it is FakeNovenaRepository.Call.Create })
        val stored = repository.stored.value.single()
        assertEquals(day("2026-07-03"), stored.startDate)
        assertEquals("감사", stored.intention?.text)

        // given: 한도에 닿은 상태
        repeat(3) { repository.create(NovenaDraft(NovenaKind.NINE, MysteryCycle.NONE), prayerDay) }
        val second = NovenaFormViewModel(today, repository, scope = backgroundScope)
        collect(second.state)
        val notCreated = effectsOf(second.effects)
        assertEquals(true, second.state.value?.atCap)

        // when
        second.onIntent(NovenaFormIntent.Submitted(NovenaDraft(NovenaKind.NINE, MysteryCycle.NONE), prayerDay))
        runCurrent()

        // then
        assertEquals(true, second.state.value?.limitReached)
        assertEquals(emptyList(), notCreated)
        assertEquals(4, repository.stored.value.size)
    }

    @Test
    fun intentionIsTrimmedAndCanBeCleared() = runTest {
        // given
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(intention = "옛 메모")).id
        val memo = NovenaIntentionViewModel(repository, id, scope = backgroundScope)
        runCurrent()
        val effects = effectsOf(memo.effects)
        assertEquals("옛 메모", memo.state.value.initialText)
        assertEquals(emptyList(), effects)

        // when
        memo.onIntent(NovenaIntentionIntent.SaveClicked("  어머니의 건강을 위하여 \n"))
        runCurrent()

        // then
        assertEquals(listOf<NovenaIntentionEffect>(NovenaIntentionEffect.Saved), effects)
        assertEquals("어머니의 건강을 위하여", repository.stored.value.single().intention?.text)

        // when
        memo.onIntent(NovenaIntentionIntent.SaveClicked(null))
        runCurrent()

        // then
        assertNull(repository.stored.value.single().intention)
        assertEquals(2, effects.size)
    }

    @Test
    fun listActionsUseTheShownPrayerDay() = runTest {
        // given: 07-18 02:59이라 기도일이 아직 07-17(15일째)이고, 12~14일째는 기록이 없다.
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(onDay = 1..11)).id
        val list = NovenaListViewModel(today("2026-07-18T02:59:00"), repository, scope = backgroundScope)
        collect(list.state)
        val shown = assertNotNull(list.state.value)
        assertEquals(day("2026-07-17"), shown.prayerDay)
        assertNotNull(shown.active.single().prompt)

        advance(1.minutes) // 03:00: 화면이 07-18로 넘어간다 …
        assertEquals(day("2026-07-18"), list.state.value?.prayerDay)

        // when: … 하지만 누른 것은 사용자가 읽던 안내에 속한다.
        list.onIntent(NovenaListIntent.ContinueMissedClicked(id, shown.prayerDay))
        runCurrent()

        // then
        assertEquals(FakeNovenaRepository.Call.Continue(id, day("2026-07-17")), repository.calls.last())
        assertEquals(day("2026-07-17"), repository.stored.value.single().plannedDate(12))

        // when
        list.onIntent(NovenaListIntent.KeepMissedClicked(id, day("2026-07-18")))
        runCurrent()

        // then
        assertEquals(FakeNovenaRepository.Call.Keep(id, day("2026-07-18")), repository.calls.last())
    }

    @Test
    fun detailMarksTheShownPrayerDayAt0259() = runTest {
        // given: 2026-07-30 02:59라 기도일이 아직 07-29, 27일째(청원의 마지막 날)다.
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(onDay = 1..26)).id
        val detail = NovenaDetailViewModel(today("2026-07-30T02:59:00"), repository, id, scope = backgroundScope)
        collect(detail.state)
        val shown = assertNotNull(detail.state.value as? NovenaDetailContent.Shown).state
        assertEquals(27, shown.today.day)
        assertEquals("27일째 · 청원", shown.today.title)

        // when
        advance(1.minutes) // 누른 것이 반영되기 전에 시계가 03:00을 지난다
        detail.onIntent(NovenaDetailIntent.DayChecked(27, done = true, prayerDay = shown.prayerDay))
        runCurrent()

        // then
        assertEquals(FakeNovenaRepository.Call.Mark(id, 27, day("2026-07-29"), RecordKind.ON_DAY), repository.calls.last())
        assertEquals(day("2026-07-29"), repository.stored.value.single().records.getValue(27).prayedOn)
        // 화면은 체크되지 않은 28일째(감사)로 넘어갔다.
        val turned = assertNotNull(detail.state.value as? NovenaDetailContent.Shown).state.today
        assertEquals(28, turned.day)
        assertEquals("28일째 · 감사", turned.title)
        assertEquals(false, turned.done)
    }

    @Test
    fun detailActionsReachTheRepository() = runTest {
        // given
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(onDay = 1..11)).id
        val detail = NovenaDetailViewModel(today("2026-07-17T20:00:00"), repository, id, scope = backgroundScope)
        collect(detail.state)
        val effects = effectsOf(detail.effects)
        val p = day("2026-07-17") // 15일째, 12~14일째는 기록이 없다

        val makeup = DayAction(DayAction.Kind.MAKEUP, "보충하기", hint = null)
        val clear = DayAction(DayAction.Kind.CLEAR, "기록 지우기", hint = null)

        // when
        detail.onIntent(NovenaDetailIntent.DayActionChosen(12, makeup, p))
        detail.onIntent(NovenaDetailIntent.KeepMissedClicked(p))
        detail.onIntent(NovenaDetailIntent.DayActionChosen(12, clear, p))
        detail.onIntent(NovenaDetailIntent.ContinueMissedClicked(p))
        detail.onIntent(NovenaDetailIntent.ArchiveConfirmed)
        runCurrent()

        // then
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

        assertEquals(emptyList(), effects) // 보관했을 뿐 사라지지 않았다

        // when
        detail.onIntent(NovenaDetailIntent.DeleteConfirmed)
        runCurrent()

        // then
        assertEquals(NovenaDetailContent.Gone, detail.state.value)
        assertEquals(listOf<NovenaDetailEffect>(NovenaDetailEffect.Gone), effects)
    }

    @Test
    fun aNovenaThatNeverExistedSendsGoneOnce() = runTest {
        // when
        val detail = NovenaDetailViewModel(today("2026-07-17T20:00:00"), FakeNovenaRepository(), novenaId = 99, scope = backgroundScope)
        collect(detail.state)
        val effects = effectsOf(detail.effects)

        // then
        assertEquals(NovenaDetailContent.Gone, detail.state.value)
        assertEquals(listOf<NovenaDetailEffect>(NovenaDetailEffect.Gone), effects)
    }

    @Test
    fun navigationIntentsAreEffectsAndWriteNothing() = runTest {
        // given
        val repository = FakeNovenaRepository()
        val id = repository.add(novena(onDay = 1..11)).id
        val today = today("2026-07-17T20:00:00")

        // when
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

        // then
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

