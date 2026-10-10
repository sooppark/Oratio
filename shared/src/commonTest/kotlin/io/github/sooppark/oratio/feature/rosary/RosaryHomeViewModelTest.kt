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

/** 기도 홈 묵주기도 카드의 "이어서 바치기"(docs/02 §8-3). 어느 날에 기록하는지, 무엇을 쓰는지 확인한다. */
@OptIn(ExperimentalCoroutinesApi::class) // 테스트 디스패처, advanceTimeBy, runCurrent
class RosaryHomeViewModelTest {
    private val friday = LocalDate(2026, 10, 2)
    private val sunday = LocalDate(2026, 10, 4)

    private class Fixture(
        val viewModel: RosaryHomeViewModel,
        val rosary: FakeRosary,
        val events: MutableList<String>,
        /** 화면에 떠 있는 카드. 다른 화면이 덮으면 취소된다. */
        val watching: Job,
    ) {
        fun resume() {
            viewModel.onIntent(RosaryHomeIntent.ActionClicked)
        }
    }

    /** 서울 현지 시각 [now]에 [stored]가 진행 중인 채로 띄운 기도 홈. */
    private fun TestScope.open(now: String, stored: RosaryProgress): Fixture {
        val events = mutableListOf<String>()
        val rosary = FakeRosary(stored, events = events)
        val viewModel = RosaryHomeViewModel(todayProviderAt(now), rosary, FakeRecords(events), scope = viewModelScope().first)
        val watching = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        // Route는 카드 state를 수집하는지와 상관없이 effect를 처리한다. 여기서는 "open praying"을 이벤트 목록에 넣는다.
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
        // given: 금요일 3단 5번째 알에서 멈췄고, 일요일 아침에 카드에서 이어 바친다.
        val card = open("2026-10-04T08:00", sorrowful(3, 5, friday))

        // when
        card.resume()
        runCurrent()

        // then
        assertEquals(listOf("redate $sunday", "open praying"), card.events)
        assertEquals(sorrowful(3, 5, sunday), card.rosary.stored.value)
    }

    @Test
    fun resumingOnTheSamePrayerDayWritesNothing() = runTest {
        // given: 토요일 02:58은 아직 금요일의 기도이다.
        val card = open("2026-10-03T02:58", sorrowful(3, 5, friday))

        // when
        card.resume()
        runCurrent()

        // then
        assertEquals(listOf("open praying"), card.events)
        assertEquals(sorrowful(3, 5, friday), card.rosary.stored.value)
    }

    @Test
    fun aCardThatHasNotCaughtUpKeepsTheNewerBead() = runTest {
        // given: 일요일에 카드는 금요일의 3단 5번째 알을 보여 준다. 사용자가 이어서 3단 8번째 알(일요일)까지
        // 바치는 동안, 덮인 카드는 파일 관찰을 멈춘다.
        val card = open("2026-10-04T08:00", sorrowful(3, 5, friday))
        card.watching.cancel()
        advanceTimeBy(6.seconds)
        runCurrent()
        card.rosary.stored.value = sorrowful(3, 8, sunday)
        // 기도 홈으로 돌아와 "이어서 바치기"를 다시 누를 때, 카드는 마지막으로 본 내용을 그대로 보여 준다.
        assertEquals(sorrowful(3, 5, friday), card.viewModel.state.value?.progress)

        // when
        card.resume()
        runCurrent()

        // then
        // 날짜만 쓰므로 더 새로운 알은 그대로 남는다.
        assertEquals(listOf("redate $sunday", "open praying"), card.events)
        assertEquals(sorrowful(3, 8, sunday), card.rosary.stored.value)
    }

    @Test
    fun withoutARosaryInProgressTheButtonOpensTheStartScreenAndWritesNothing() = runTest {
        // given
        val events = mutableListOf<String>()
        val rosary = FakeRosary(null, events = events)
        val viewModel = RosaryHomeViewModel(todayProviderAt("2026-10-04T08:00"), rosary, FakeRecords(events), scope = viewModelScope().first)
        val effects = mutableListOf<RosaryHomeEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { effects += it } }
        runCurrent()
        assertEquals(false, assertNotNull(viewModel.state.value).resumes)

        // when
        viewModel.onIntent(RosaryHomeIntent.ActionClicked)
        runCurrent()

        // then
        assertEquals(listOf<RosaryHomeEffect>(RosaryHomeEffect.OpenStart), effects)
        assertEquals(emptyList(), events)
    }
}
