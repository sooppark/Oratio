package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** "이어서 바치기" on the 기도 home's 묵주기도 card (docs/02 §8-3): which day it records on, and what it writes. */
@OptIn(ExperimentalCoroutinesApi::class) // test dispatchers, advanceTimeBy, runCurrent
class RosaryHomeViewModelTest {
    private val friday = LocalDate(2026, 10, 2)
    private val sunday = LocalDate(2026, 10, 4)

    private class Fixture(
        val viewModel: RosaryHomeViewModel,
        val rosary: FakeRosary,
        val events: MutableList<String>,
        /** The card on screen; cancelled when another screen covers it. */
        val watching: Job,
    ) {
        fun resume() {
            viewModel.onIntent(RosaryHomeIntent.ActionClicked)
        }
    }

    /** The 기도 home shown at the Seoul local time [now] with [stored] in progress. */
    private fun TestScope.open(now: String, stored: RosaryProgress): Fixture {
        val events = mutableListOf<String>()
        val rosary = FakeRosary(stored, events = events)
        val viewModel = RosaryHomeViewModel(todayProviderAt(now), rosary, FakeRecords(events), scope = viewModelScope().first)
        val watching = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        // The Route handles effects whether or not the card's state is collected: here, "open praying" goes in the event list.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { if (it == RosaryHomeEffect.OpenPraying) events += "open praying" }
        }
        runCurrent()
        assertTrue(assertNotNull(viewModel.state.value).resumes)
        return Fixture(viewModel, rosary, events, watching)
    }

    private fun sorrowful(section: Int, bead: Int, day: LocalDate) = RosaryProgress(RosaryMystery.SORROWFUL, section, bead, day)

    @Test
    fun resumingOnALaterPrayerDayOnlyRedatesThenOpensThePrayer() = runTest {
        // Left on Friday at 3단 5번째 알, continued from the card on Sunday morning.
        val card = open("2026-10-04T08:00", sorrowful(3, 5, friday))
        card.resume()
        runCurrent()
        assertEquals(listOf("redate $sunday", "open praying"), card.events)
        assertEquals(sorrowful(3, 5, sunday), card.rosary.stored.value)
    }

    @Test
    fun resumingOnTheSamePrayerDayWritesNothing() = runTest {
        // Saturday 02:58 is still Friday's prayer.
        val card = open("2026-10-03T02:58", sorrowful(3, 5, friday))
        card.resume()
        runCurrent()
        assertEquals(listOf("open praying"), card.events)
        assertEquals(sorrowful(3, 5, friday), card.rosary.stored.value)
    }

    @Test
    fun aCardThatHasNotCaughtUpKeepsTheNewerBead() = runTest {
        // Sunday: the card shows Friday's 3단 5번째 알. The user continues and prays on to 3단 8번째 알
        // (Sunday); meanwhile the covered card stops watching the file.
        val card = open("2026-10-04T08:00", sorrowful(3, 5, friday))
        card.watching.cancel()
        advanceTimeBy(6.seconds)
        runCurrent()
        card.rosary.stored.value = sorrowful(3, 8, sunday)
        // Back on the 기도 home, the card still shows what it saw last when "이어서 바치기" is tapped again.
        assertEquals(sorrowful(3, 5, friday), card.viewModel.state.value?.progress)

        card.resume()
        runCurrent()
        // Only the day is written, so the newer bead stays.
        assertEquals(listOf("redate $sunday", "open praying"), card.events)
        assertEquals(sorrowful(3, 8, sunday), card.rosary.stored.value)
    }

    @Test
    fun withoutARosaryInProgressTheButtonOpensTheStartScreenAndWritesNothing() = runTest {
        val events = mutableListOf<String>()
        val rosary = FakeRosary(null, events = events)
        val viewModel = RosaryHomeViewModel(todayProviderAt("2026-10-04T08:00"), rosary, FakeRecords(events), scope = viewModelScope().first)
        val effects = mutableListOf<RosaryHomeEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { effects += it } }
        runCurrent()
        assertEquals(false, assertNotNull(viewModel.state.value).resumes)

        viewModel.onIntent(RosaryHomeIntent.ActionClicked)
        runCurrent()

        assertEquals(listOf<RosaryHomeEffect>(RosaryHomeEffect.OpenStart), effects)
        assertEquals(emptyList(), events)
    }
}
