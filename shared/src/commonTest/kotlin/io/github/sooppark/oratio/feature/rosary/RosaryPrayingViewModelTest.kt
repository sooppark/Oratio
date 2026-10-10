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

/** The praying screen's rules (docs/02 §8-3): taps, vibration, saving, undo and the record day. */
@OptIn(ExperimentalCoroutinesApi::class) // test dispatchers, advanceTimeBy, runCurrent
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
        /** The ViewModel's scope: cancelled when the screen is closed for good. */
        val scope: Job,
        /** The effects received so far, collected like the Route does. */
        val effects: List<RosaryPrayingEffect>,
    ) {
        val state: RosaryPrayingUiState get() = viewModel.state.value
        val praying: RosaryPrayingUiState.Praying get() = assertIs<RosaryPrayingUiState.Praying>(state)

        /** A tap well apart from the previous one (the double-tap guard lets it through). */
        fun tap() {
            gateTime += 1.seconds
            viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)
        }
    }

    /**
     * The praying screen opened at the Seoul local time [now] with [stored] in progress, and [resumed]
     * (navigation resumes it once its fade-in ends; false = still fading in).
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
        val resumed = open("2026-10-05T20:00", sorrowful(2, 4, monday))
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
        // Opening writes nothing and plays nothing.
        assertEquals(emptyList(), resumed.events)
        assertEquals(emptyList(), resumed.haptics.played)

        // A position saved under a longer order stays in its decade.
        assertEquals("10번째 알", open("2026-10-05T20:00", sorrowful(2, 99, monday)).praying.position)

        assertEquals(RosaryPrayingUiState.NoSession, open("2026-10-05T20:00", stored = null).state)
    }

    @Test
    fun everyTapIsSavedInOrderEvenWhenTheScreenCloses() = runTest {
        val screen = open("2026-10-05T20:00", sorrowful(0, 0, monday))
        // Each write is quicker than the one before: only the queue keeps them in tap order.
        screen.rosary.writeTimes += listOf(300.milliseconds, 200.milliseconds, 100.milliseconds)
        repeat(3) { screen.tap() }
        // The user leaves at once: the ViewModel is cleared while the writes are still queued.
        screen.scope.cancel()
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(
            listOf("save sorrowful 0:1 $monday", "save sorrowful 0:2 $monday", "save sorrowful 0:3 $monday"),
            screen.events,
        )
        assertEquals(sorrowful(0, 3, monday), screen.rosary.stored.value)
    }

    @Test
    fun hapticsFollowTheStepAndTheChoice() = runTest {
        // 1단 9번째 알: one ordinary bead, then the tenth bead finishes the decade.
        val on = open("2026-10-05T20:00", sorrowful(1, 9, monday))
        // Resuming the screen warms the vibration up.
        assertEquals(1, on.haptics.prepared)
        on.tap()
        on.tap()
        assertEquals(listOf(HapticPattern.LIGHT, HapticPattern.MEDIUM), on.haptics.played)
        assertEquals("1단을 마쳤어요. 2단 큰 알, 주님의 기도", on.praying.spokenState)

        val closing = open("2026-10-05T20:00", sorrowful(6, 0, monday))
        assertEquals("묵주기도 마치기", closing.praying.advanceLabel)
        closing.tap()
        assertEquals(listOf(HapticPattern.SUCCESS), closing.haptics.played)
        assertIs<RosaryPrayingUiState.Completed>(closing.state)

        // Vibration turned off: the beads still move, silently.
        val off = open("2026-10-05T20:00", sorrowful(1, 9, monday), hapticsEnabled = false)
        off.tap()
        off.tap()
        off.viewModel.onIntent(RosaryPrayingIntent.UndoClicked)
        assertEquals(emptyList(), off.haptics.played)
        assertEquals("10번째 알", off.praying.position)
    }

    @Test
    fun undoIsSavedAndPlaysItsOwnPattern() = runTest {
        val screen = open("2026-10-05T20:00", sorrowful(2, 0, monday))
        screen.viewModel.onIntent(RosaryPrayingIntent.UndoClicked)
        assertEquals("1단", screen.praying.title)
        assertEquals("10번째 알", screen.praying.position)
        assertEquals("한 알 되돌렸어요. 1단 10번째 알, 성모송, 영광송, 구원을 비는 기도", screen.praying.spokenState)
        assertEquals(listOf(HapticPattern.UNDO), screen.haptics.played)
        assertEquals(listOf("save sorrowful 1:10 $monday"), screen.events)

        // On the cross there is nothing to take back.
        val atCross = open("2026-10-05T20:00", sorrowful(0, 0, monday))
        assertFalse(atCross.praying.canUndo)
        atCross.viewModel.onIntent(RosaryPrayingIntent.UndoClicked)
        assertEquals(emptyList(), atCross.haptics.played)
        assertEquals(emptyList(), atCross.events)
    }

    @Test
    fun aDoubleTapAdvancesOnce() = runTest {
        val screen = open("2026-10-05T20:00", sorrowful(0, 0, monday))
        screen.tap()
        screen.gateTime += 150.milliseconds
        screen.viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)
        assertEquals("큰 알", screen.praying.position)
        assertEquals(1, screen.events.size)

        screen.gateTime += 400.milliseconds
        screen.viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)
        assertEquals("1번째 작은 알", screen.praying.position)
        assertEquals(listOf(HapticPattern.LIGHT, HapticPattern.LIGHT), screen.haptics.played)
    }

    @Test
    fun theSecondTapOfTheDoubleTapThatOpenedTheScreenMovesNoBead() = runTest {
        // "이어서 바치기" tapped twice: the second tap lands on the praying screen while it fades in…
        val screen = open("2026-10-05T20:00", sorrowful(0, 0, monday), resumed = false)
        screen.viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)
        // …or just after it is resumed.
        screen.viewModel.onIntent(RosaryPrayingIntent.ScreenResumed)
        screen.gateTime += 150.milliseconds
        screen.viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)
        assertEquals("십자가", screen.praying.position)
        assertEquals(emptyList(), screen.events)
        assertEquals(emptyList(), screen.haptics.played)

        // The double-tap gap after resuming, then a tap is a bead.
        screen.gateTime += 250.milliseconds
        screen.viewModel.onIntent(RosaryPrayingIntent.AdvanceTapped)
        assertEquals("큰 알", screen.praying.position)
        assertEquals(listOf(HapticPattern.LIGHT), screen.haptics.played)
    }

    @Test
    fun aScreenThatIsLeavingOrInTheBackgroundTakesNoBeads() = runTest {
        val screen = open("2026-10-05T20:00", sorrowful(2, 4, monday))
        screen.tap()
        // Back: the screen still fades out under the finger.
        screen.viewModel.onIntent(RosaryPrayingIntent.ScreenPaused)
        screen.tap()
        screen.viewModel.onIntent(RosaryPrayingIntent.UndoClicked)
        assertEquals("5번째 알", screen.praying.position)
        assertEquals(listOf("save sorrowful 2:5 $monday"), screen.events)
        assertEquals(listOf(HapticPattern.LIGHT), screen.haptics.played)

        // Back in front (after a phone call, say): taps count again.
        screen.viewModel.onIntent(RosaryPrayingIntent.ScreenResumed)
        screen.tap()
        assertEquals("6번째 알", screen.praying.position)
    }

    @Test
    fun theLastTapRecordsOnTheSessionsPrayerDayThenClears() = runTest {
        // Started Saturday 02:50, so Friday's prayer; the closing tap comes at 03:10.
        val screen = open("2026-10-03T02:50", sorrowful(6, 0, friday))
        assertEquals("고통의 신비", screen.praying.eyebrow)

        advanceTimeBy(20.minutes)
        runCurrent()
        // Past 03:00 the screen says which day this rosary counts for.
        assertEquals("고통의 신비 · 10월 2일 (금) 기도", screen.praying.eyebrow)

        screen.tap()
        assertEquals(listOf("record $friday rosary true", "clear"), screen.events)
        assertEquals(setOf(friday to ChecklistItem.ROSARY), screen.records.stored.value)
        val completed = assertIs<RosaryPrayingUiState.Completed>(screen.state)
        assertEquals("고통의 신비", completed.mysteryLabel)
        assertEquals("10월 2일 (금) 기도에 기록했어요.", completed.message.text)
        assertEquals("10월 2일 금요일 기도에 기록했어요.", completed.message.spoken)

        // Completion is final: further taps do nothing.
        screen.tap()
        assertEquals(2, screen.events.size)
    }

    @Test
    fun openingOnALaterPrayerDayRedatesTheSession() = runTest {
        // Left on Friday at 3단 5번째 알, opened again on Sunday morning (Android restore, or the next day).
        val screen = open("2026-10-04T08:00", sorrowful(3, 5, friday))
        assertEquals(listOf("redate $sunday"), screen.events)
        assertEquals("고통의 신비", screen.praying.eyebrow)
        assertEquals("5번째 알", screen.praying.position)

        screen.tap()
        assertEquals("save sorrowful 3:6 $sunday", screen.events.last())
    }

    @Test
    fun backIsAnEffectAndLeavesTheSavedPositionAlone() = runTest {
        val screen = open("2026-10-05T20:00", sorrowful(2, 4, monday))

        screen.viewModel.onIntent(RosaryPrayingIntent.BackClicked)
        runCurrent()

        assertEquals(listOf<RosaryPrayingEffect>(RosaryPrayingEffect.NavigateBack), screen.effects)
        assertEquals(sorrowful(2, 4, monday), screen.rosary.stored.value)
        assertEquals(emptyList(), screen.events)
    }
}
