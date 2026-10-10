package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.platform.HapticPattern
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** 기도 화면의 규칙(docs/02 §8-3). 탭, 진동, 저장, 되돌리기, 기록하는 날을 확인한다. */
@OptIn(ExperimentalCoroutinesApi::class) // 테스트 디스패처, advanceTimeBy, runCurrent
class RosaryPrayingViewModelTest {
    private val friday = LocalDate(2026, 10, 2)
    private val sunday = LocalDate(2026, 10, 4)
    private val monday = LocalDate(2026, 10, 5)

    private class Fixture(
        val viewModel: RosaryPrayingViewModel,
        val rosary: FakeRosary,
        val records: FakeRecords,
        val haptics: FakeHaptics,
        val gateTime: TestTimeSource,
        val events: MutableList<String>,
        /** ViewModel의 스코프. 화면이 완전히 닫히면 취소된다. */
        val scope: Job,
        /** 지금까지 받은 effect. Route처럼 수집한다. */
        val effects: List<RosaryPrayingEffect>,
    ) {
        val state: RosaryPrayingUiState get() = viewModel.state.value
        val praying: RosaryPrayingUiState.Praying get() = assertIs<RosaryPrayingUiState.Praying>(state)

        /** 이전 탭과 충분히 떨어진 탭(더블 탭 방지가 통과시킨다). */
        fun tap() {
            gateTime += 1.seconds
            viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)
        }
    }

    /**
     * 서울 현지 시각 [now]에 [stored]가 진행 중인 채로 연 기도 화면. [resumed]는 화면이 이어진 상태인지를
     * 뜻한다(내비게이션이 페이드 인이 끝나면 이어 주며, false는 아직 페이드 인 중이다).
     */
    private fun TestScope.open(now: String, stored: RosaryProgress?, hapticsEnabled: Boolean = true, resumed: Boolean = true): Fixture {
        val events = mutableListOf<String>()
        val rosary = FakeRosary(stored, hapticsEnabled, events)
        val records = FakeRecords(events)
        val haptics = FakeHaptics()
        val gateTime = TestTimeSource()
        val (scope, job) = viewModelScope()
        val viewModel = RosaryPrayingViewModel(todayProviderAt(now), rosary, records, haptics, gate = RosaryTapGate(time = gateTime), scope = scope)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        val effects = mutableListOf<RosaryPrayingEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { effects += it } }
        runCurrent()
        if (resumed) viewModel.onIntent(RosaryPrayingIntent.ScreenResumed)
        return Fixture(viewModel, rosary, records, haptics, gateTime, events, job, effects)
    }

    private fun sorrowful(section: Int, bead: Int, day: LocalDate) = RosaryProgress(RosaryMystery.SORROWFUL, section, bead, day)

    @Test
    fun opensAtTheSavedPositionOrSaysThereIsNothingToResume() = runTest {
        // when
        val resumed = open("2026-10-05T20:00", sorrowful(2, 4, monday))

        // then
        with(resumed.praying) {
            assertEquals("고통의 신비", eyebrow)
            assertEquals("2단", title)
            assertEquals("4번째 알", position)
            assertEquals(listOf("성모송"), prayers)
            assertEquals("고통의 신비를 이어서 바쳐요. 2단 4번째 알, 성모송", spokenState)
            assertEquals("다음 알", advanceLabel)
            assertTrue(canUndo)
            assertEquals(11, beads.size)
        }
        // 열기만 해서는 아무것도 쓰거나 울리지 않는다.
        assertEquals(emptyList(), resumed.events)
        assertEquals(emptyList(), resumed.haptics.played)

        // 더 긴 순서로 저장된 위치는 같은 단에 머문다.
        assertEquals("10번째 알", open("2026-10-05T20:00", sorrowful(2, 99, monday)).praying.position)

        assertEquals(RosaryPrayingUiState.NoSession, open("2026-10-05T20:00", stored = null).state)
    }

    @Test
    fun everyTapIsSavedInOrderEvenWhenTheScreenCloses() = runTest {
        // given: 쓰기마다 앞의 쓰기보다 빨리 끝나므로, 탭 순서는 큐만이 지킨다.
        val screen = open("2026-10-05T20:00", sorrowful(0, 0, monday))
        screen.rosary.writeTimes += listOf(300.milliseconds, 200.milliseconds, 100.milliseconds)

        // when
        repeat(3) { screen.tap() }
        // 사용자가 곧바로 떠나, 쓰기가 아직 큐에 남은 채 ViewModel이 정리된다.
        screen.scope.cancel()
        advanceTimeBy(1.seconds)
        runCurrent()

        // then
        assertEquals(
            listOf("save sorrowful 0:1 $monday", "save sorrowful 0:2 $monday", "save sorrowful 0:3 $monday"),
            screen.events,
        )
        assertEquals(sorrowful(0, 3, monday), screen.rosary.stored.value)
    }

    @Test
    fun hapticsFollowTheStepAndTheChoice() = runTest {
        // given: 1단 9번째 알이다. 평범한 알 하나를 지나면 열 번째 알에서 단을 마친다.
        val on = open("2026-10-05T20:00", sorrowful(1, 9, monday))
        // 화면을 이으면 진동을 미리 데워 둔다.
        assertEquals(1, on.haptics.prepared)

        // when
        on.tap()
        on.tap()

        // then
        assertEquals(listOf(HapticPattern.LIGHT, HapticPattern.MEDIUM), on.haptics.played)
        assertEquals("1단을 마쳤어요. 2단 큰 알, 주님의 기도", on.praying.spokenState)

        // given
        val closing = open("2026-10-05T20:00", sorrowful(6, 0, monday))
        assertEquals("묵주기도 마치기", closing.praying.advanceLabel)

        // when
        closing.tap()

        // then
        assertEquals(listOf(HapticPattern.SUCCESS), closing.haptics.played)
        assertIs<RosaryPrayingUiState.Completed>(closing.state)

        // given: 진동을 껐어도 알은 소리 없이 움직인다.
        val off = open("2026-10-05T20:00", sorrowful(1, 9, monday), hapticsEnabled = false)

        // when
        off.tap()
        off.tap()
        off.viewModel.onIntent(RosaryPrayingIntent.UndoClicked)

        // then
        assertEquals(emptyList(), off.haptics.played)
        assertEquals("10번째 알", off.praying.position)
    }

    @Test
    fun undoIsSavedAndPlaysItsOwnPattern() = runTest {
        // given
        val screen = open("2026-10-05T20:00", sorrowful(2, 0, monday))

        // when
        screen.viewModel.onIntent(RosaryPrayingIntent.UndoClicked)

        // then
        assertEquals("1단", screen.praying.title)
        assertEquals("10번째 알", screen.praying.position)
        assertEquals("한 알 되돌렸어요. 1단 10번째 알, 성모송, 영광송, 구원을 비는 기도", screen.praying.spokenState)
        assertEquals(listOf(HapticPattern.UNDO), screen.haptics.played)
        assertEquals(listOf("save sorrowful 1:10 $monday"), screen.events)

        // given: 십자가에서는 되돌릴 것이 없다.
        val atCross = open("2026-10-05T20:00", sorrowful(0, 0, monday))
        assertFalse(atCross.praying.canUndo)

        // when
        atCross.viewModel.onIntent(RosaryPrayingIntent.UndoClicked)

        // then
        assertEquals(emptyList(), atCross.haptics.played)
        assertEquals(emptyList(), atCross.events)
    }

    @Test
    fun aDoubleTapAdvancesOnce() = runTest {
        // given
        val screen = open("2026-10-05T20:00", sorrowful(0, 0, monday))

        // when
        screen.tap()
        screen.gateTime += 150.milliseconds
        screen.viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)

        // then
        assertEquals("큰 알", screen.praying.position)
        assertEquals(1, screen.events.size)

        // when
        screen.gateTime += 400.milliseconds
        screen.viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)

        // then
        assertEquals("1번째 작은 알", screen.praying.position)
        assertEquals(listOf(HapticPattern.LIGHT, HapticPattern.LIGHT), screen.haptics.played)
    }

    @Test
    fun theSecondTapOfTheDoubleTapThatOpenedTheScreenMovesNoBead() = runTest {
        // given
        val screen = open("2026-10-05T20:00", sorrowful(0, 0, monday), resumed = false)

        // when
        // "이어서 바치기"를 두 번 누르면, 두 번째 탭은 기도 화면이 페이드 인하는 중에 닿는다…
        screen.viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)
        // …또는 화면이 이어진 직후에 닿는다.
        screen.viewModel.onIntent(RosaryPrayingIntent.ScreenResumed)
        screen.gateTime += 150.milliseconds
        screen.viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)

        // then
        assertEquals("십자가", screen.praying.position)
        assertEquals(emptyList(), screen.events)
        assertEquals(emptyList(), screen.haptics.played)

        // when: 화면을 이은 뒤 더블 탭 간격이 지나면 탭이 알 하나가 된다.
        screen.gateTime += 250.milliseconds
        screen.viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)

        // then
        assertEquals("큰 알", screen.praying.position)
        assertEquals(listOf(HapticPattern.LIGHT), screen.haptics.played)
    }

    @Test
    fun aScreenThatIsLeavingOrInTheBackgroundTakesNoBeads() = runTest {
        // given
        val screen = open("2026-10-05T20:00", sorrowful(2, 4, monday))

        // when
        screen.tap()
        // 뒤로 가기: 화면은 손가락 아래에서 여전히 페이드 아웃한다.
        screen.viewModel.onIntent(RosaryPrayingIntent.ScreenPaused)
        screen.tap()
        screen.viewModel.onIntent(RosaryPrayingIntent.UndoClicked)

        // then
        assertEquals("5번째 알", screen.praying.position)
        assertEquals(listOf("save sorrowful 2:5 $monday"), screen.events)
        assertEquals(listOf(HapticPattern.LIGHT), screen.haptics.played)

        // when: 다시 앞으로 돌아오면(예: 전화를 받은 뒤) 탭이 다시 센다.
        screen.viewModel.onIntent(RosaryPrayingIntent.ScreenResumed)
        screen.tap()

        // then
        assertEquals("6번째 알", screen.praying.position)
    }

    @Test
    fun theLastTapRecordsOnTheSessionsPrayerDayThenClears() = runTest {
        // given: 토요일 02:50에 시작했으므로 금요일의 기도이고, 마지막 탭은 03:10에 나온다.
        val screen = open("2026-10-03T02:50", sorrowful(6, 0, friday))
        assertEquals("고통의 신비", screen.praying.eyebrow)

        // when
        advanceTimeBy(20.minutes)
        runCurrent()

        // then
        // 03:00이 지나면 화면이 이 묵주기도가 어느 날로 세는지 알려 준다.
        assertEquals("고통의 신비 · 10월 2일 (금) 기도", screen.praying.eyebrow)

        // when
        screen.tap()

        // then
        assertEquals(listOf("record $friday rosary true", "clear"), screen.events)
        assertEquals(setOf(friday to ChecklistItem.ROSARY), screen.records.stored.value)
        val completed = assertIs<RosaryPrayingUiState.Completed>(screen.state)
        assertEquals("고통의 신비", completed.mysteryLabel)
        assertEquals("10월 2일 (금) 기도에 기록했어요.", completed.message.text)
        assertEquals("10월 2일 금요일 기도에 기록했어요.", completed.message.spoken)

        // when: 완료는 끝이므로 더 탭해도 아무 일도 없다.
        screen.tap()

        // then
        assertEquals(2, screen.events.size)
    }

    @Test
    fun openingOnALaterPrayerDayRedatesTheSession() = runTest {
        // when: 금요일 3단 5번째 알에서 멈췄고, 일요일 아침에 다시 연다(Android 복원, 또는 다음 날).
        val screen = open("2026-10-04T08:00", sorrowful(3, 5, friday))

        // then
        assertEquals(listOf("redate $sunday"), screen.events)
        assertEquals("고통의 신비", screen.praying.eyebrow)
        assertEquals("5번째 알", screen.praying.position)

        // when
        screen.tap()

        // then
        assertEquals("save sorrowful 3:6 $sunday", screen.events.last())
    }

    @Test
    fun backIsAnEffectAndLeavesTheSavedPositionAlone() = runTest {
        // given
        val screen = open("2026-10-05T20:00", sorrowful(2, 4, monday))

        // when
        screen.viewModel.onIntent(RosaryPrayingIntent.BackClicked)
        runCurrent()

        // then
        assertEquals(listOf<RosaryPrayingEffect>(RosaryPrayingEffect.NavigateBack), screen.effects)
        assertEquals(sorrowful(2, 4, monday), screen.rosary.stored.value)
        assertEquals(emptyList(), screen.events)
    }
}
