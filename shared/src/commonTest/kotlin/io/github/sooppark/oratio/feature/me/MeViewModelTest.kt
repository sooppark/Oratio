package io.github.sooppark.oratio.feature.me

import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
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
import kotlin.test.assertNotNull

@OptIn(ExperimentalCoroutinesApi::class)
class MeViewModelTest {
    /** 실제 저장소처럼 정규화된 값만 저장하는 메모리 설정이다. */
    private class FakeSettings(initial: AppSettings = AppSettings()) : SettingsRepository {
        val stored = MutableStateFlow(initial)
        override val settings: Flow<AppSettings> = stored
        override suspend fun update(transform: (AppSettings) -> AppSettings) = stored.update { transform(it).normalized() }
    }

    private fun TestScope.viewModel(settings: SettingsRepository): MeViewModel {
        val viewModel = MeViewModel(settings, scope = backgroundScope)
        // 화면의 수집자다. state는 수집되는 동안만 공유된다.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun checklistTogglesAreStoredAndShown() = runTest {
        // given
        val settings = FakeSettings()
        val viewModel = viewModel(settings)

        // when
        viewModel.onIntent(MeIntent.ChecklistItemChanged(ChecklistItem.EXAMEN, enabled = true))
        viewModel.onIntent(MeIntent.ChecklistItemChanged(ChecklistItem.ANGELUS, enabled = false))
        runCurrent()

        // then
        assertEquals(setOf(ChecklistItem.ROSARY, ChecklistItem.EXAMEN), settings.stored.value.enabledChecklist)
        val shown = assertNotNull(viewModel.state.value).checklist.filter { it.enabled }.map { it.item }
        assertEquals(listOf(ChecklistItem.ROSARY, ChecklistItem.EXAMEN), shown)
    }

    /** 오른쪽 위 설정 버튼은 설정 화면을 여는 effect만 내고 설정은 바꾸지 않는다. */
    @Test
    fun openingSettingsIsAnEffectAndChangesNoSetting() = runTest {
        // given
        val settings = FakeSettings()
        val viewModel = viewModel(settings)
        val effects = mutableListOf<MeEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { effects += it } }

        // when
        viewModel.onIntent(MeIntent.OpenSettings)
        runCurrent()

        // then
        assertEquals(listOf<MeEffect>(MeEffect.OpenSettings), effects)
        assertEquals(AppSettings(), settings.stored.value)
    }
}
