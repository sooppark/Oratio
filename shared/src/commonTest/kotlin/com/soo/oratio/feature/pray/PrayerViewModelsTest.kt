package com.soo.oratio.feature.pray

import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.data.settings.SettingsRepository
import com.soo.oratio.feature.pray.content.PrayerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 기도 탭 홈·상세 ViewModel을 intent로 구동해 state와 effect를 확인한다(docs/04 §2-7). */
@OptIn(ExperimentalCoroutinesApi::class)
class PrayerViewModelsTest {

    private val localJson = """{ "prayers": [ { "id": "angelus", "blocks": [ { "type": "body", "text": "자리표시 본문" } ] } ] }"""

    private fun TestScope.home(readLocal: suspend () -> String? = { null }): Pair<PrayHomeViewModel, MutableList<PrayHomeEffect>> {
        val viewModel = PrayHomeViewModel(PrayerRepository(readLocal), scope = backgroundScope)
        val effects = mutableListOf<PrayHomeEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { effects += it } }
        runCurrent()
        return viewModel to effects
    }

    /** 실제 저장소처럼 정규화된 값만 저장하는 메모리 설정이다. */
    private class FakeSettings(initial: AppSettings = AppSettings()) : SettingsRepository {
        val stored = MutableStateFlow(initial)
        override val settings: Flow<AppSettings> = stored
        override suspend fun update(transform: (AppSettings) -> AppSettings) = stored.update { transform(it).normalized() }
    }

    private fun TestScope.detail(
        id: String,
        readLocal: suspend () -> String? = { null },
        settings: SettingsRepository = FakeSettings(),
    ): Pair<PrayerDetailViewModel, MutableList<PrayerDetailEffect>> {
        val viewModel = PrayerDetailViewModel(PrayerRepository(readLocal), settings, id, scope = backgroundScope)
        val effects = mutableListOf<PrayerDetailEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { effects += it } }
        runCurrent()
        return viewModel to effects
    }

    /** 홈은 불러온 목록을 분류별로 보여 준다. */
    @Test
    fun homeShowsTheGroupedList() = runTest {
        // when
        val (viewModel, _) = home()

        // then
        assertEquals(listOf("기본 기도", "때에 맞는 기도", "고백·청원"), viewModel.state.value.groups.map { it.title })
    }

    /** 로컬 본문 파일이 있으면 그 기도의 안내 부제가 사라진다. */
    @Test
    fun homeReflectsTheLocalFile() = runTest {
        // when
        val (viewModel, _) = home(readLocal = { localJson })

        // then
        val row = viewModel.state.value.groups.flatMap { it.rows }.single { it.id == "angelus" }
        assertEquals(null, row.subtitle)
    }

    /** 줄을 누르면 그 기도를 여는 effect가 한 번 나간다. */
    @Test
    fun clickingARowOpensThatPrayer() = runTest {
        // given
        val (viewModel, effects) = home()

        // when
        viewModel.onIntent(PrayHomeIntent.PrayerClicked("hail-mary"))
        runCurrent()

        // then
        assertEquals(listOf<PrayHomeEffect>(PrayHomeEffect.OpenPrayer("hail-mary")), effects)
    }

    /** 본문이 없는 기도의 상세는 안내 상태다. */
    @Test
    fun detailWithoutTextShowsTheNotice() = runTest {
        // when
        val (viewModel, _) = detail("angelus")

        // then
        assertEquals(PrayerDetailUiState.Unavailable("삼종기도", "때에 맞는 기도"), viewModel.state.value)
    }

    /** 로컬 본문이 있는 기도의 상세는 본문 상태다. */
    @Test
    fun detailWithLocalTextShowsTheBlocks() = runTest {
        // when
        val (viewModel, _) = detail("angelus", readLocal = { localJson })

        // then
        val state = viewModel.state.value
        assertTrue(state is PrayerDetailUiState.Text && state.blocks.single().text == "자리표시 본문")
    }

    /** 모르는 id는 찾을 수 없음 상태다. */
    @Test
    fun detailForAnUnknownIdIsNotFound() = runTest {
        // when
        val (viewModel, _) = detail("no-such-prayer")

        // then
        assertEquals(PrayerDetailUiState.NotFound, viewModel.state.value)
    }

    /** 글자 크게·작게는 앱 전체의 기도문 배율을 한 단계씩 바꾸고, 본문 상태가 새 배율을 보인다. */
    @Test
    fun textSizeButtonsChangeTheSharedPrayerScale() = runTest {
        // given
        val settings = FakeSettings()
        val (viewModel, _) = detail("angelus", readLocal = { localJson }, settings = settings)

        // when
        viewModel.onIntent(PrayerDetailIntent.TextLargerClicked)
        viewModel.onIntent(PrayerDetailIntent.TextLargerClicked)
        viewModel.onIntent(PrayerDetailIntent.TextSmallerClicked)
        runCurrent()

        // then
        assertEquals(110, settings.stored.value.prayerScalePercent)
        assertEquals(110, (viewModel.state.value as PrayerDetailUiState.Text).scalePercent)
    }

    /** 최대 배율에서는 크게 버튼이 비활성이고, 눌려도 범위를 넘지 않는다. */
    @Test
    fun textSizeStopsAtTheRangeEnd() = runTest {
        // given
        val settings = FakeSettings(AppSettings(prayerScalePercent = 200))
        val (viewModel, _) = detail("angelus", readLocal = { localJson }, settings = settings)

        // when
        viewModel.onIntent(PrayerDetailIntent.TextLargerClicked)
        runCurrent()

        // then
        val state = viewModel.state.value as PrayerDetailUiState.Text
        assertEquals(200, settings.stored.value.prayerScalePercent)
        assertEquals(false, state.canGrow)
        assertEquals(true, state.canShrink)
    }

    /** 뒤로 가기는 NavigateBack effect를 한 번 보낸다. */
    @Test
    fun backSendsNavigateBack() = runTest {
        // given
        val (viewModel, effects) = detail("angelus")

        // when
        viewModel.onIntent(PrayerDetailIntent.BackClicked)
        runCurrent()

        // then
        assertEquals(listOf<PrayerDetailEffect>(PrayerDetailEffect.NavigateBack), effects)
    }
}
