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

@OptIn(ExperimentalCoroutinesApi::class) // 테스트 디스패처, advanceTimeBy, runCurrent
class TodayViewModelTest {
    private val seoul = TimeZone.of("Asia/Seoul")

    /** 현재 시각은 시작 시각 + 스케줄러의 가상 시간 + [jump](provider가 아직 보지 못한 시계 변경)다. */
    private class SchedulerClock(private val scheduler: TestCoroutineScheduler, private val start: Instant) : Clock {
        var jump: Duration = Duration.ZERO

        override fun now(): Instant = start + scheduler.currentTime.milliseconds + jump
    }

    /** 실제 저장소처럼 정규화된 값만 저장하는 메모리 설정이다. */
    private class FakeSettings(initial: AppSettings = AppSettings()) : SettingsRepository {
        val stored = MutableStateFlow(initial)
        override val settings: Flow<AppSettings> = stored
        override suspend fun update(transform: (AppSettings) -> AppSettings) = stored.update { transform(it).normalized() }
    }

    /** 메모리 기록이다. Room 테이블의 기본 키처럼 (기도일, 항목) 쌍을 쓴다. */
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

    /** [result]로 답하고, 요청받은 내용을 기억한다. */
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
        /** 지금까지 받은 effect다. Route처럼 모은다. */
        val effects: List<TodayEffect>,
    ) {
        val state: TodayUiState get() = assertNotNull(viewModel.state.value)
    }

    /** 시계가 서울 현지 시각 [start]에서 시작하는 ViewModel이다. 화면처럼 state를 모은다. */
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
        // given
        val today = today("2026-10-03T02:59:00")
        assertEquals("연중 제26주간 토요일", today.state.header.dayLabel)
        assertEquals("어제의 기도 · 10월 2일 (금)", today.state.checklist.title)
        val header = today.state.header

        // when
        advance(1.minutes)

        // then
        assertEquals(LocalDate(2026, 10, 3), today.state.checklist.prayerDay)
        assertEquals("오늘의 기도", today.state.checklist.title)
        assertEquals(header, today.state.header)
    }

    @Test
    fun aCheckGoesToTheDisplayedPrayerDayEvenAfterTheClockPassesTheBoundary() = runTest {
        // given
        val today = today("2026-10-03T02:59:59")
        val shown = today.state.checklist
        assertEquals(LocalDate(2026, 10, 2), shown.prayerDay)

        // when: 화면이 새 날로 넘어가기 전에, 시계가 03:00을 지나는 순간 사용자가 누른다.
        today.clock.jump = 2.seconds
        today.viewModel.onIntent(TodayIntent.CheckChanged(shown.prayerDay, ChecklistItem.ANGELUS, done = true))
        runCurrent()

        // then
        assertEquals(listOf(Triple(LocalDate(2026, 10, 2), ChecklistItem.ANGELUS, true)), today.records.writes)
        assertTrue(today.state.checklist.rows.first { it.item == ChecklistItem.ANGELUS }.done)

        // when: 이어서 화면이 넘어간다.
        advance(1.seconds)

        // then: 새 기도일은 비어 있고, 어제는 기록을 그대로 둔다.
        assertEquals(LocalDate(2026, 10, 3), today.state.checklist.prayerDay)
        assertTrue(today.state.checklist.rows.none { it.done })
        assertEquals(setOf(LocalDate(2026, 10, 2) to ChecklistItem.ANGELUS), today.records.stored.value)
    }

    @Test
    fun uncheckingRemovesTheRecord() = runTest {
        // given
        val today = today("2026-10-03T21:00:00")
        val day = today.state.checklist.prayerDay
        today.viewModel.onIntent(TodayIntent.CheckChanged(day, ChecklistItem.ROSARY, done = true))
        runCurrent()
        assertTrue(today.state.checklist.rows.first { it.item == ChecklistItem.ROSARY }.done)

        // when
        today.viewModel.onIntent(TodayIntent.CheckChanged(day, ChecklistItem.ROSARY, done = false))
        runCurrent()

        // then
        assertTrue(today.state.checklist.rows.none { it.done })
        assertTrue(today.records.stored.value.isEmpty())
    }

    @Test
    fun easterNightTurnsTheAngelusAtThree() = runTest {
        // given: 디버그 프리셋 "2026-04-05 02:59:30"이다.
        val today = today("2026-04-05T02:59:30")
        assertEquals("주님 부활", today.state.header.celebration)
        assertEquals("삼종기도", today.state.checklist.rows.first().label)

        // when
        advance(30.seconds)

        // then
        assertEquals("오늘의 기도", today.state.checklist.title)
        assertEquals("부활 삼종기도", today.state.checklist.rows.first().label)
    }

    @Test
    fun pentecostMidnightTurnsTheHeaderButNotTheChecklist() = runTest {
        // given: 디버그 프리셋 "2026-05-24 23:59:30"이다.
        val today = today("2026-05-24T23:59:30")
        assertEquals("부활 시기", today.state.header.seasonLabel)
        assertEquals("성령 강림", today.state.header.celebration)
        assertEquals("부활 삼종기도", today.state.checklist.rows.first().label)

        // when
        advance(30.seconds) // 자정

        // then
        assertEquals("연중 시기", today.state.header.seasonLabel)
        assertEquals("5월 25일 월요일", today.state.dateLabel)
        assertEquals("어제의 기도 · 5월 24일 (일)", today.state.checklist.title)
        assertEquals("부활 삼종기도", today.state.checklist.rows.first().label)

        // when
        advance(3.hours) // 03:00

        // then
        assertEquals("오늘의 기도", today.state.checklist.title)
        assertEquals("삼종기도", today.state.checklist.rows.first().label)
    }

    @Test
    fun turningItemsOnInMeShowsThemWithoutARestart() = runTest {
        // given
        val today = today("2026-10-03T21:00:00", FakeSettings(AppSettings(enabledChecklist = emptySet())))
        assertTrue(today.state.checklist.rows.isEmpty())

        // when
        today.settings.update { it.copy(enabledChecklist = setOf(ChecklistItem.EXAMEN)) }
        runCurrent()

        // then
        assertEquals(listOf("성찰"), today.state.checklist.rows.map { it.label })
    }

    @Test
    fun aFailedLinkOffersTheWebAndTheStoreUntilOneOpensOrItIsDismissed() = runTest {
        // given: 01:00이면 기도일은 10/2이지만, 매일미사는 달력 날짜의 페이지를 연다.
        val today = today("2026-10-03T01:00:00")
        today.links.result = { target -> if (target == LinkTarget.AUTO) OpenResult.Failed else OpenResult.Opened(LaunchStep.Web("w")) }

        // when
        today.viewModel.onIntent(TodayIntent.OpenOfficial(OfficialLink.DAILY_MISSAL))
        runCurrent()

        // then
        assertEquals(OfficialLink.DAILY_MISSAL, today.state.linkFailure)
        assertEquals(Triple(OfficialLink.DAILY_MISSAL, LocalDate(2026, 10, 3), LinkTarget.AUTO), today.links.opened.last())

        // when
        today.viewModel.onIntent(TodayIntent.OpenOfficial(OfficialLink.DAILY_MISSAL, LinkTarget.WEB)) // 웹에서 열기
        runCurrent()

        // then
        assertNull(today.state.linkFailure)
        assertEquals(Triple(OfficialLink.DAILY_MISSAL, LocalDate(2026, 10, 3), LinkTarget.WEB), today.links.opened.last())

        // when
        today.viewModel.onIntent(TodayIntent.OpenOfficial(OfficialLink.BIBLE))
        runCurrent()

        // then
        assertEquals(OfficialLink.BIBLE, today.state.linkFailure)

        // when
        today.viewModel.onIntent(TodayIntent.DismissLinkFailure)
        runCurrent()

        // then
        assertNull(today.state.linkFailure)
    }

    @Test
    fun aFailureCardDoesNotOutliveItsDay() = runTest {
        // given
        val today = today("2026-10-03T23:59:00")
        today.links.result = { OpenResult.Failed }
        today.viewModel.onIntent(TodayIntent.OpenOfficial(OfficialLink.DAILY_MISSAL))
        runCurrent()
        assertEquals(OfficialLink.DAILY_MISSAL, today.state.linkFailure)

        // when
        advance(1.minutes) // 자정: 이제 버튼은 10/4의 페이지를 연다

        // then
        assertEquals(LocalDate(2026, 10, 4), today.state.calendarDate)
        assertNull(today.state.linkFailure)
    }

    @Test
    fun aLinkThatOpensLeavesNoFailure() = runTest {
        // given
        val today = today("2026-10-03T14:00:00")

        // when
        today.viewModel.onIntent(TodayIntent.OpenOfficial(OfficialLink.BIBLE))
        runCurrent()

        // then
        assertNull(today.state.linkFailure)
        assertEquals(listOf(Triple(OfficialLink.BIBLE, LocalDate(2026, 10, 3), LinkTarget.AUTO)), today.links.opened)
    }

    @Test
    fun novenaCheckAt0259IsRecordedOnThePreviousPrayerDay() = runTest {
        // given
        val novenas = FakeNovenaRepository()
        val id = novenas.add(novena(start = "2026-07-03", onDay = 1..26)).id
        val today = today("2026-07-30T02:59:59", novenas = novenas)
        val section = assertNotNull(today.state.novenas)
        assertEquals(LocalDate(2026, 7, 29), section.prayerDay)
        assertEquals(27, section.rows.single().day)
        assertEquals("27일째 · 청원 · 영광의 신비", section.rows.single().detail)

        // when: 화면이 넘어가기 전에, 시계가 03:00을 지나는 순간(03:00:01로 읽힌다) 사용자가 누른다.
        today.clock.jump = 2.seconds
        today.viewModel.onIntent(TodayIntent.NovenaPrayedChanged(section.prayerDay, id, 27, done = true))
        runCurrent()

        // then
        assertEquals(FakeNovenaRepository.Call.Mark(id, 27, LocalDate(2026, 7, 29), RecordKind.ON_DAY), novenas.calls.last())
        assertEquals(LocalDate(2026, 7, 29), novenas.stored.value.single().records.getValue(27).prayedOn)
        assertEquals(true, assertNotNull(today.state.novenas).rows.single().done)
        // 9일기도 체크는 묵주기도 체크가 아니다(잠정 P13).
        assertTrue(today.records.writes.isEmpty())

        // when: 이어서 화면이 넘어간다.
        advance(1.seconds)

        // then: 28일째는 체크되지 않은 채 시작한다.
        val turned = assertNotNull(today.state.novenas).rows.single()
        assertEquals(28, turned.day)
        assertEquals("28일째 · 감사 · 환희의 신비", turned.detail)
        assertEquals(false, turned.done)
    }

    @Test
    fun missedPromptActionsReachTheRepository() = runTest {
        // given
        val novenas = FakeNovenaRepository()
        val first = novenas.add(novena(start = "2026-07-03", onDay = 1..11)).id
        val second = novenas.add(novena(start = "2026-07-05", onDay = 1..9)).id
        val today = today("2026-07-17T20:00:00", novenas = novenas)
        val prompts = assertNotNull(today.state.novenas).prompts
        assertEquals(listOf(first, second), prompts.map { it.novenaId })
        assertEquals("54일기도 · 7월 3일 시작", prompts.first().heading)

        // when
        today.viewModel.onIntent(TodayIntent.ContinueNovena(first, LocalDate(2026, 7, 17)))
        today.viewModel.onIntent(TodayIntent.KeepNovena(second, LocalDate(2026, 7, 17)))
        runCurrent()

        // then
        assertEquals(
            listOf(
                FakeNovenaRepository.Call.Continue(first, LocalDate(2026, 7, 17)),
                FakeNovenaRepository.Call.Keep(second, LocalDate(2026, 7, 17)),
            ),
            novenas.calls,
        )
        // 둘 다 답했으므로 남은 안내가 없고, 이어 가기로 한 9일기도의 오늘은 12일째다.
        val section = assertNotNull(today.state.novenas)
        assertTrue(section.prompts.isEmpty())
        assertEquals(listOf(12, 13), section.rows.map { it.day })
    }

    @Test
    fun openingMeIsAnEffectAndWritesNothing() = runTest {
        // given
        val today = today("2026-10-03T14:00:00")

        // when
        today.viewModel.onIntent(TodayIntent.OpenMe)
        runCurrent()

        // then
        assertEquals(listOf<TodayEffect>(TodayEffect.OpenMe), today.effects)
        assertTrue(today.records.writes.isEmpty())
        assertTrue(today.novenas.calls.isEmpty())
    }
}
