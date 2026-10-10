package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.app.mvi.MviViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryRepository
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.time.TodayProvider
import io.github.sooppark.oratio.platform.Haptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 묵주기도 시작 화면([RosaryStartUiState]). 다시 시작하지 않아도 시계를 따라간다. 기도일의 묶음과
 * "어제의 신비" 문구가 03:00에 바뀐다.
 *
 * 시작과 이어 하기는 먼저 쓴 다음 [RosaryStartEffect.OpenPraying]을 보내므로, 거기서 열린 기도
 * 화면은 방금 쓴 것을 읽는다.
 *
 * @param requested `RosaryKey(mystery)`가 요청한 묶음(F3). 없으면 null이며 기도일의 묶음을 쓴다.
 * @param scope `viewModelScope`가 된다. 테스트는 자체 scope를 넘긴다.
 */
internal class RosaryStartViewModel(
    today: TodayProvider,
    private val rosary: RosaryRepository,
    records: PrayerRecordRepository,
    private val haptics: Haptics,
    private val requested: RosaryMystery?,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<RosaryStartUiState?, RosaryStartIntent, RosaryStartEffect>(scope) {

    private val choices = MutableStateFlow(RosaryStartChoices(availability = haptics.availability()))

    /** 저장소와 시계를 읽기 전(몇 밀리초)에는 null이다. */
    @OptIn(ExperimentalCoroutinesApi::class)
    override val state: StateFlow<RosaryStartUiState?> = today.today
        .flatMapLatest { snapshot ->
            combine(rosary.progress, rosary.preferences, records.completedOn(snapshot.prayerDay), choices) { progress, preferences, done, local ->
                buildRosaryStartUiState(snapshot, progress, preferences, ChecklistItem.ROSARY in done, local, requested)
            }
        }
        .toState(initialValue = null)

    override fun onIntent(intent: RosaryStartIntent) {
        when (intent) {
            is RosaryStartIntent.MysteryChosen -> choose(intent.mystery)
            RosaryStartIntent.StartClicked -> start()
            RosaryStartIntent.NewStartCancelled -> cancelNewStart()
            RosaryStartIntent.ResumeClicked -> resume()
            is RosaryStartIntent.HapticsChanged -> setHapticsEnabled(intent.enabled)
            RosaryStartIntent.ScreenResumed -> onResume()
            RosaryStartIntent.BackClicked -> sendEffect(RosaryStartEffect.NavigateBack)
        }
    }

    private fun choose(mystery: RosaryMystery) {
        choices.update { it.copy(userChoice = mystery, confirming = false) }
    }

    /**
     * 선택한 묶음을 화면에 보이는 기도일의 십자가에서 시작한다. 다른 묵주기도가 진행 중이면 첫 호출은
     * 확인만 요청하고, 두 번째(네, 새로 시작해요)가 그것을 바꾼다.
     */
    private fun start() {
        val current = state.value ?: return
        if (current.progress != null && !choices.value.confirming) {
            choices.update { it.copy(confirming = true) }
            return
        }
        viewModelScope.launch {
            rosary.save(newProgress(current.chosen, current.snapshot))
            choices.update { it.copy(confirming = false) }
            sendEffect(RosaryStartEffect.OpenPraying)
        }
    }

    private fun cancelNewStart() {
        choices.update { it.copy(confirming = false) }
    }

    /** 진행 중인 묵주기도를 이어 한다. 다른 기도일의 것은 이제 화면에 보이는 날로 센다([redatedDay]). */
    private fun resume() {
        val current = state.value ?: return
        val progress = current.progress ?: return
        viewModelScope.launch {
            redatedDay(progress, current.snapshot)?.let { rosary.redate(it) }
            sendEffect(RosaryStartEffect.OpenPraying)
        }
    }

    private fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { rosary.setHapticsEnabled(enabled) }
    }

    /** 앱이 떠난 사이 절전 모드가 바뀌었을 수 있다. */
    private fun onResume() {
        choices.update { it.copy(availability = haptics.availability()) }
    }
}
