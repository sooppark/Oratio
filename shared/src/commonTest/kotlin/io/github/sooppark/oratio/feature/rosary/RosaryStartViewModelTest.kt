package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.platform.HapticAvailability
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** 시작 화면(docs/02 §8-3). 그날의 신비, 진행 중인 묵주기도, 시작과 이어 하기를 확인한다. */
@OptIn(ExperimentalCoroutinesApi::class) // 테스트 디스패처, advanceTimeBy, runCurrent
class RosaryStartViewModelTest {
    private val friday = LocalDate(2026, 10, 2)
    private val saturday = LocalDate(2026, 10, 3)
    private val sunday = LocalDate(2026, 10, 4)
    private val monday = LocalDate(2026, 10, 5)
    private val inProgressMonday = RosaryProgress(RosaryMystery.SORROWFUL, section = 2, bead = 4, prayerDay = monday)

    private class Fixture(
        val viewModel: RosaryStartViewModel,
        val rosary: FakeRosary,
        val records: FakeRecords,
        val haptics: FakeHaptics,
        val events: MutableList<String>,
        /** 지금까지 받은 effect. Route처럼 수집한다. */
        val effects: List<RosaryStartEffect>,
    ) {
        val state: RosaryStartUiState get() = assertNotNull(viewModel.state.value)
    }

    private fun TestScope.open(now: String, stored: RosaryProgress? = null, requested: RosaryMystery? = null): Fixture {
        val events = mutableListOf<String>()
        val rosary = FakeRosary(stored, events = events)
        val records = FakeRecords(events)
        val haptics = FakeHaptics()
        val viewModel = RosaryStartViewModel(todayProviderAt(now), rosary, records, haptics, requested, scope = viewModelScope().first)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        val effects = mutableListOf<RosaryStartEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effect ->
                effects += effect
                // 쓰기와 같은 목록에 남겨, "쓴 다음 연다"는 순서를 확인한다.
                if (effect == RosaryStartEffect.OpenPraying) events += "open praying"
            }
        }
        runCurrent()
        return Fixture(viewModel, rosary, records, haptics, events, effects)
    }

    @Test
    fun withoutARosaryInProgressThePrayerDaysSetIsChosenAndFollows03h() = runTest {
        // given: 토요일 02:59는 금요일의 기도이다. 금요일의 신비이고 금요일의 기록이다.
        val screen = open("2026-10-03T02:59")
        screen.records.stored.value = setOf(friday to ChecklistItem.ROSARY)

        // when
        runCurrent()

        // then
        with(screen.state) {
            assertNull(resume)
            assertEquals("어제 기도로 묵주기도를 바쳤어요", prayedTitle)
            assertEquals("어제의 신비", setTitle)
            assertEquals("금요일에는 고통의 신비를 바쳐요", setSupporting)
            assertEquals("새벽 3시까지는 어제 기도로 기록돼요", boundaryNote)
            assertEquals(listOf("환희의 신비", "빛의 신비", "고통의 신비 · 금요일", "영광의 신비"), choices.map { it.label })
            assertEquals(RosaryMystery.SORROWFUL, choices.single { it.selected }.mystery)
            assertEquals("고통의 신비로 시작하기", startLabel)
        }

        // when
        advanceTimeBy(1.minutes)
        runCurrent()

        // then
        with(screen.state) {
            assertEquals("오늘의 신비", setTitle)
            assertEquals("토요일에는 환희의 신비를 바쳐요", setSupporting)
            assertNull(boundaryNote)
            assertNull(prayedTitle) // 토요일에는 아직 기록이 없다
            assertEquals("환희의 신비 · 토요일", choices.single { it.selected }.label)
        }

        // when
        screen.viewModel.onIntent(RosaryStartIntent.StartClicked)
        runCurrent()

        // then
        assertEquals(listOf("save joyful 0:0 $saturday", "open praying"), screen.events)
    }

    @Test
    fun aRequestedSetIsChosenAndTheOtherSetInProgressIsOffered() = runTest {
        // when: F3가 빛의 신비를 청하는데 고통의 신비가 진행 중이다.
        val screen = open("2026-10-05T20:00", inProgressMonday, requested = RosaryMystery.LUMINOUS)

        // then
        with(screen.state) {
            assertEquals("고통의 신비 · 2단 4번째 알 차례예요", resume?.position)
            assertNull(resume?.dayNote)
            assertNull(prayedTitle)
            assertEquals(RosaryMystery.LUMINOUS, chosen)
            assertEquals("빛의 신비로 새로 시작하기", startLabel)
            // 월요일 자체의 신비에는 여전히 요일이 붙는다.
            assertEquals("환희의 신비 · 월요일", choices.first().label)
        }

        // when
        screen.viewModel.onIntent(RosaryStartIntent.MysteryChosen(RosaryMystery.GLORIOUS))
        runCurrent()

        // then
        assertEquals(RosaryMystery.GLORIOUS, screen.state.chosen)
        assertEquals("영광의 신비로 새로 시작하기", screen.state.startLabel)
    }

    @Test
    fun startingAnotherSetNeedsConfirmationWhileOneIsInProgress() = runTest {
        // given
        val screen = open("2026-10-05T20:00", inProgressMonday, requested = RosaryMystery.LUMINOUS)

        // when
        screen.viewModel.onIntent(RosaryStartIntent.StartClicked)
        runCurrent()

        // then
        assertEquals("새로 시작하면 이어 바치던 자리(고통의 신비 · 2단 4번째 알)는 지워져요.", screen.state.confirmation)
        assertEquals(emptyList(), screen.events)

        // when
        screen.viewModel.onIntent(RosaryStartIntent.NewStartCancelled)
        runCurrent()

        // then
        assertNull(screen.state.confirmation)

        // when
        screen.viewModel.onIntent(RosaryStartIntent.StartClicked)
        screen.viewModel.onIntent(RosaryStartIntent.StartClicked) // 네, 새로 시작해요
        runCurrent()

        // then
        assertEquals(listOf("save luminous 0:0 $monday", "open praying"), screen.events)
        assertNull(screen.state.confirmation)
        assertEquals("빛의 신비 · 시작 기도 차례예요", screen.state.resume?.position)
    }

    @Test
    fun resumingRedatesAnOlderRosaryBeforeOpeningThePrayer() = runTest {
        // given
        val fromFriday = inProgressMonday.copy(prayerDay = friday)

        // when
        val screen = open("2026-10-04T08:00", fromFriday)

        // then
        val note = assertNotNull(screen.state.resume?.dayNote)
        assertEquals("10월 2일 (금)에 시작한 기도예요. 이어서 바치면 10월 4일 (일) 기도로 기록돼요.", note.text)
        assertEquals("10월 2일 금요일에 시작한 기도예요. 이어서 바치면 10월 4일 일요일 기도로 기록돼요.", note.spoken)

        // when
        screen.viewModel.onIntent(RosaryStartIntent.ResumeClicked)
        runCurrent()

        // then
        assertEquals(listOf("redate $sunday", "open praying"), screen.events)
        assertEquals(sunday, screen.rosary.stored.value?.prayerDay)
        assertNull(screen.state.resume?.dayNote)

        // given: 같은 기도일이라 옮길 것이 없다.
        val today = open("2026-10-05T20:00", inProgressMonday)

        // when
        today.viewModel.onIntent(RosaryStartIntent.ResumeClicked)
        runCurrent()

        // then
        assertEquals(listOf("open praying"), today.events)
    }

    @Test
    fun theHapticsChoiceIsSavedAndTheDeviceStateIsExplained() = runTest {
        // when
        val screen = open("2026-10-05T20:00")

        // then
        assertTrue(screen.state.hapticsEnabled)
        assertTrue(screen.state.hapticsAvailable)
        assertEquals(RosaryCopy.HAPTICS_DESCRIPTION, screen.state.hapticsDescription)

        // when
        screen.viewModel.onIntent(RosaryStartIntent.HapticsChanged(false))
        runCurrent()

        // then
        assertFalse(screen.rosary.prefs.value.hapticsEnabled)
        assertFalse(screen.state.hapticsEnabled)

        // when: 자리를 비운 사이 절전 모드가 켜졌고, 화면이 돌아올 때 알려 준다.
        screen.haptics.available = HapticAvailability.POWER_SAVING
        screen.viewModel.onIntent(RosaryStartIntent.ScreenResumed)
        runCurrent()

        // then
        assertEquals("${RosaryCopy.HAPTICS_DESCRIPTION} ${RosaryCopy.POWER_SAVING}", screen.state.hapticsDescription)

        // when
        screen.haptics.available = HapticAvailability.NO_VIBRATOR
        screen.viewModel.onIntent(RosaryStartIntent.ScreenResumed)
        runCurrent()

        // then
        assertFalse(screen.state.hapticsAvailable)
        assertEquals(RosaryCopy.NO_VIBRATOR, screen.state.hapticsDescription)
    }

    @Test
    fun backIsAnEffectAndWritesNothing() = runTest {
        // given
        val screen = open("2026-10-05T20:00", inProgressMonday)

        // when
        screen.viewModel.onIntent(RosaryStartIntent.BackClicked)
        runCurrent()

        // then
        assertEquals(listOf<RosaryStartEffect>(RosaryStartEffect.NavigateBack), screen.effects)
        assertEquals(emptyList(), screen.events)
    }
}
