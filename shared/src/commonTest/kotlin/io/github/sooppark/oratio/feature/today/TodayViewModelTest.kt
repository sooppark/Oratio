package io.github.sooppark.oratio.feature.today

import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.time.TodayProvider
import io.github.sooppark.oratio.feature.novena.FakeNovenaRepository
import io.github.sooppark.oratio.feature.novena.novena
import io.github.sooppark.oratio.platform.LaunchStep
import io.github.sooppark.oratio.platform.LinkTarget
import io.github.sooppark.oratio.platform.OfficialLink
import io.github.sooppark.oratio.platform.OfficialLinkLauncher
import io.github.sooppark.oratio.platform.OpenResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class) // test dispatchers, advanceTimeBy, runCurrent
class TodayViewModelTest {
    private val seoul = TimeZone.of("Asia/Seoul")

    /** Wall clock = start + the scheduler's virtual time + [jump] (a clock change the provider has not seen yet). */
    private class SchedulerClock(private val scheduler: TestCoroutineScheduler, private val start: Instant) : Clock {
        var jump: Duration = Duration.ZERO

        override fun now(): Instant = start + scheduler.currentTime.milliseconds + jump
    }

    /** In-memory settings that, like the real repository, store only normalized values. */
    private class FakeSettings(initial: AppSettings = AppSettings()) : SettingsRepository {
        val stored = MutableStateFlow(initial)
        override val settings: Flow<AppSettings> = stored
        override suspend fun update(transform: (AppSettings) -> AppSettings) = stored.update { transform(it).normalized() }
    }

    /** In-memory records: (prayer day, item) pairs, like the Room table's primary key. */
    private class FakeRecords : PrayerRecordRepository {
        val stored = MutableStateFlow<Set<Pair<LocalDate, ChecklistItem>>>(emptySet())
        val writes = mutableListOf<Triple<LocalDate, ChecklistItem, Boolean>>()

        override fun completedOn(prayerDay: LocalDate): Flow<Set<ChecklistItem>> =
            stored.map { rows -> rows.filter { it.first == prayerDay }.map { it.second }.toSet() }.distinctUntilChanged()

        override suspend fun setCompleted(prayerDay: LocalDate, item: ChecklistItem, done: Boolean) {
            writes += Triple(prayerDay, item, done)
            stored.update { if (done) it + (prayerDay to item) else it - (prayerDay to item) }
        }
    }

    /** Answers with [result]; remembers what was asked. */
    private class FakeLinks : OfficialLinkLauncher {
        var result: (LinkTarget) -> OpenResult = { OpenResult.Opened(LaunchStep.Web("https://example.invalid/")) }
        val opened = mutableListOf<Triple<OfficialLink, LocalDate, LinkTarget>>()

        override suspend fun open(link: OfficialLink, date: LocalDate, target: LinkTarget): OpenResult {
            opened += Triple(link, date, target)
            return result(target)
        }
    }

    private class Fixture(
        val viewModel: TodayViewModel,
        val clock: SchedulerClock,
        val settings: FakeSettings,
        val records: FakeRecords,
        val links: FakeLinks,
        val novenas: FakeNovenaRepository,
        /** The effects received so far, collected like the Route does. */
        val effects: List<TodayEffect>,
    ) {
        val state: TodayUiState get() = assertNotNull(viewModel.state.value)
    }

    /** A ViewModel whose clock starts at the Seoul local time [start]; its state is collected like the screen does. */
    private fun TestScope.today(
        start: String,
        settings: FakeSettings = FakeSettings(),
        novenas: FakeNovenaRepository = FakeNovenaRepository(),
    ): Fixture {
        val clock = SchedulerClock(testScheduler, LocalDateTime.parse(start).toInstant(seoul))
        val provider = TodayProvider(clock, { seoul }, settings.stored.map { it.prayerDayBoundary })
        val records = FakeRecords()
        val links = FakeLinks()
        val viewModel = TodayViewModel(provider, settings, records, links, novenas, scope = backgroundScope)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        val effects = mutableListOf<TodayEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { effects += it } }
        runCurrent()
        return Fixture(viewModel, clock, settings, records, links, novenas, effects)
    }

    private fun TestScope.advance(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    @Test
    fun checklistTurnsToTodayAtTheBoundaryWithoutARestart() = runTest {
        val today = today("2026-10-03T02:59:00")
        assertEquals("연중 제26주간 토요일", today.state.header.dayLabel)
        assertEquals("어제의 기도 · 10월 2일 (금)", today.state.checklist.title)
        val header = today.state.header

        advance(1.minutes)
        assertEquals(LocalDate(2026, 10, 3), today.state.checklist.prayerDay)
        assertEquals("오늘의 기도", today.state.checklist.title)
        assertEquals(header, today.state.header)
    }

    @Test
    fun aCheckGoesToTheDisplayedPrayerDayEvenAfterTheClockPassesTheBoundary() = runTest {
        val today = today("2026-10-03T02:59:59")
        val shown = today.state.checklist
        assertEquals(LocalDate(2026, 10, 2), shown.prayerDay)

        // The user taps as the clock passes 03:00, before the screen has turned to the new day.
        today.clock.jump = 2.seconds
        today.viewModel.onIntent(TodayIntent.CheckChanged(shown.prayerDay, ChecklistItem.ANGELUS, done = true))
        runCurrent()
        assertEquals(listOf(Triple(LocalDate(2026, 10, 2), ChecklistItem.ANGELUS, true)), today.records.writes)
        assertTrue(today.state.checklist.rows.first { it.item == ChecklistItem.ANGELUS }.done)

        // Then the screen turns: the new prayer day starts empty, yesterday keeps its record.
        advance(1.seconds)
        assertEquals(LocalDate(2026, 10, 3), today.state.checklist.prayerDay)
        assertTrue(today.state.checklist.rows.none { it.done })
        assertEquals(setOf(LocalDate(2026, 10, 2) to ChecklistItem.ANGELUS), today.records.stored.value)
    }

    @Test
    fun uncheckingRemovesTheRecord() = runTest {
        val today = today("2026-10-03T21:00:00")
        val day = today.state.checklist.prayerDay
        today.viewModel.onIntent(TodayIntent.CheckChanged(day, ChecklistItem.ROSARY, done = true))
        runCurrent()
        assertTrue(today.state.checklist.rows.first { it.item == ChecklistItem.ROSARY }.done)

        today.viewModel.onIntent(TodayIntent.CheckChanged(day, ChecklistItem.ROSARY, done = false))
        runCurrent()
        assertTrue(today.state.checklist.rows.none { it.done })
        assertTrue(today.records.stored.value.isEmpty())
    }

    @Test
    fun easterNightTurnsTheAngelusAtThree() = runTest {
        // Debug preset "2026-04-05 02:59:30".
        val today = today("2026-04-05T02:59:30")
        assertEquals("주님 부활", today.state.header.celebration)
        assertEquals("삼종기도", today.state.checklist.rows.first().label)

        advance(30.seconds)
        assertEquals("오늘의 기도", today.state.checklist.title)
        assertEquals("부활 삼종기도", today.state.checklist.rows.first().label)
    }

    @Test
    fun pentecostMidnightTurnsTheHeaderButNotTheChecklist() = runTest {
        // Debug preset "2026-05-24 23:59:30".
        val today = today("2026-05-24T23:59:30")
        assertEquals("부활 시기", today.state.header.seasonLabel)
        assertEquals("성령 강림", today.state.header.celebration)
        assertEquals("부활 삼종기도", today.state.checklist.rows.first().label)

        advance(30.seconds) // midnight
        assertEquals("연중 시기", today.state.header.seasonLabel)
        assertEquals("5월 25일 월요일", today.state.dateLabel)
        assertEquals("어제의 기도 · 5월 24일 (일)", today.state.checklist.title)
        assertEquals("부활 삼종기도", today.state.checklist.rows.first().label)

        advance(3.hours) // 03:00
        assertEquals("오늘의 기도", today.state.checklist.title)
        assertEquals("삼종기도", today.state.checklist.rows.first().label)
    }

    @Test
    fun turningItemsOnInMeShowsThemWithoutARestart() = runTest {
        val today = today("2026-10-03T21:00:00", FakeSettings(AppSettings(enabledChecklist = emptySet())))
        assertTrue(today.state.checklist.rows.isEmpty())

        today.settings.update { it.copy(enabledChecklist = setOf(ChecklistItem.EXAMEN)) }
        runCurrent()
        assertEquals(listOf("성찰"), today.state.checklist.rows.map { it.label })
    }

    @Test
    fun aFailedLinkOffersTheWebAndTheStoreUntilOneOpensOrItIsDismissed() = runTest {
        // 01:00: the prayer day is 10/2, but 매일미사 opens the calendar date's page.
        val today = today("2026-10-03T01:00:00")
        today.links.result = { target -> if (target == LinkTarget.AUTO) OpenResult.Failed else OpenResult.Opened(LaunchStep.Web("w")) }

        today.viewModel.onIntent(TodayIntent.OpenOfficial(OfficialLink.DAILY_MISSAL))
        runCurrent()
        assertEquals(OfficialLink.DAILY_MISSAL, today.state.linkFailure)
        assertEquals(Triple(OfficialLink.DAILY_MISSAL, LocalDate(2026, 10, 3), LinkTarget.AUTO), today.links.opened.last())

        today.viewModel.onIntent(TodayIntent.OpenOfficial(OfficialLink.DAILY_MISSAL, LinkTarget.WEB)) // 웹에서 열기
        runCurrent()
        assertNull(today.state.linkFailure)
        assertEquals(Triple(OfficialLink.DAILY_MISSAL, LocalDate(2026, 10, 3), LinkTarget.WEB), today.links.opened.last())

        today.viewModel.onIntent(TodayIntent.OpenOfficial(OfficialLink.BIBLE))
        runCurrent()
        assertEquals(OfficialLink.BIBLE, today.state.linkFailure)
        today.viewModel.onIntent(TodayIntent.DismissLinkFailure)
        runCurrent()
        assertNull(today.state.linkFailure)
    }

    @Test
    fun aFailureCardDoesNotOutliveItsDay() = runTest {
        val today = today("2026-10-03T23:59:00")
        today.links.result = { OpenResult.Failed }
        today.viewModel.onIntent(TodayIntent.OpenOfficial(OfficialLink.DAILY_MISSAL))
        runCurrent()
        assertEquals(OfficialLink.DAILY_MISSAL, today.state.linkFailure)

        advance(1.minutes) // midnight: the buttons now open 10/4's page
        assertEquals(LocalDate(2026, 10, 4), today.state.calendarDate)
        assertNull(today.state.linkFailure)
    }

    @Test
    fun aLinkThatOpensLeavesNoFailure() = runTest {
        val today = today("2026-10-03T14:00:00")
        today.viewModel.onIntent(TodayIntent.OpenOfficial(OfficialLink.BIBLE))
        runCurrent()
        assertNull(today.state.linkFailure)
        assertEquals(listOf(Triple(OfficialLink.BIBLE, LocalDate(2026, 10, 3), LinkTarget.AUTO)), today.links.opened)
    }

    @Test
    fun novenaCheckAt0259IsRecordedOnThePreviousPrayerDay() = runTest {
        val novenas = FakeNovenaRepository()
        val id = novenas.add(novena(start = "2026-07-03", onDay = 1..26)).id
        val today = today("2026-07-30T02:59:59", novenas = novenas)
        val section = assertNotNull(today.state.novenas)
        assertEquals(LocalDate(2026, 7, 29), section.prayerDay)
        assertEquals(27, section.rows.single().day)
        assertEquals("27일째 · 청원 · 영광의 신비", section.rows.single().detail)

        // The user taps as the clock passes 03:00 (it reads 03:00:01), before the screen has turned.
        today.clock.jump = 2.seconds
        today.viewModel.onIntent(TodayIntent.NovenaPrayedChanged(section.prayerDay, id, 27, done = true))
        runCurrent()
        assertEquals(FakeNovenaRepository.Call.Mark(id, 27, LocalDate(2026, 7, 29), RecordKind.ON_DAY), novenas.calls.last())
        assertEquals(LocalDate(2026, 7, 29), novenas.stored.value.single().records.getValue(27).prayedOn)
        assertEquals(true, assertNotNull(today.state.novenas).rows.single().done)
        // A novena tick is not a 묵주기도 tick (provisional P13).
        assertTrue(today.records.writes.isEmpty())

        // Then the screen turns: day 28 starts unticked.
        advance(1.seconds)
        val turned = assertNotNull(today.state.novenas).rows.single()
        assertEquals(28, turned.day)
        assertEquals("28일째 · 감사 · 환희의 신비", turned.detail)
        assertEquals(false, turned.done)
    }

    @Test
    fun missedPromptActionsReachTheRepository() = runTest {
        val novenas = FakeNovenaRepository()
        val first = novenas.add(novena(start = "2026-07-03", onDay = 1..11)).id
        val second = novenas.add(novena(start = "2026-07-05", onDay = 1..9)).id
        val today = today("2026-07-17T20:00:00", novenas = novenas)
        val prompts = assertNotNull(today.state.novenas).prompts
        assertEquals(listOf(first, second), prompts.map { it.novenaId })
        assertEquals("54일기도 · 7월 3일 시작", prompts.first().heading)

        today.viewModel.onIntent(TodayIntent.ContinueNovena(first, LocalDate(2026, 7, 17)))
        today.viewModel.onIntent(TodayIntent.KeepNovena(second, LocalDate(2026, 7, 17)))
        runCurrent()
        assertEquals(
            listOf(
                FakeNovenaRepository.Call.Continue(first, LocalDate(2026, 7, 17)),
                FakeNovenaRepository.Call.Keep(second, LocalDate(2026, 7, 17)),
            ),
            novenas.calls,
        )
        // Both answered: no prompt left; the continued novena's today is its day 12.
        val section = assertNotNull(today.state.novenas)
        assertTrue(section.prompts.isEmpty())
        assertEquals(listOf(12, 13), section.rows.map { it.day })
    }

    @Test
    fun openingMeIsAnEffectAndWritesNothing() = runTest {
        val today = today("2026-10-03T14:00:00")

        today.viewModel.onIntent(TodayIntent.OpenMe)
        runCurrent()

        assertEquals(listOf<TodayEffect>(TodayEffect.OpenMe), today.effects)
        assertTrue(today.records.writes.isEmpty())
        assertTrue(today.novenas.calls.isEmpty())
    }
}
