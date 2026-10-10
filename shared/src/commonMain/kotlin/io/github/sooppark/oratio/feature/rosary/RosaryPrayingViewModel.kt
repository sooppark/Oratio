package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.app.mvi.MviViewModel
import androidx.lifecycle.viewModelScope
import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.rosary.RosaryRepository
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.time.TodayProvider
import io.github.sooppark.oratio.platform.Haptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/**
 * 기도 화면(docs/02 §8-3). 한 번 누르면 한 알이며, 알마다 진동하고 단마다 더 강하게, 끝과 되돌리기에서는
 * 구별되는 진동을 낸다.
 *
 * - **열기**는 진행 중인 묵주기도를 한 번 읽는다. 다른 기도일의 묵주기도는 현재 기도일로
 *   옮긴다([redatedDay]). Android가 복원한 뒤나 다음 날 아침에 화면을 다시 열면 이어 하기이다
 *   (디자인 리뷰 S4). 화면이 열려 있는 동안 03:00을 넘겨도 옮기지 않는다.
 * - 이후에는 **메모리가 기준**이다. 화면은 자신이 쓴 값을 다시 읽지 않는다. 다시 읽으면 이전 알로
 *   되돌아가 깜박일 수 있다.
 * - **모든 이동을 기록**한다. 하나의 큐로 순서대로 쓰며, 누른 직후 화면을 닫아도 끝까지 마친다
 *   ([persist]). 프로세스가 죽을 때만 진행 중인 쓰기(한 알)를 잃을 수 있다.
 * - **화면이 resumed일 때만 누름을 센다**([RosaryPrayingIntent.ScreenResumed]..[RosaryPrayingIntent.ScreenPaused]).
 *   화면이 앞으로 나온 뒤 두 번 누름 간격 안의 누름도 세지 않는다. 내비게이션은 아래 화면이 서서히
 *   나타나거나 사라지는 동안에도 resumed로 두므로, "이어서 바치기"를 두 번 누를 때의 두 번째 누름과
 *   이미 떠나는 화면에 한 누름은 알을 움직이지 않는다(docs/09 §5-2, §5-3).
 * - **완료**는 세션의 기도일에 ROSARY를 기록한 다음 진행 중인 묵주기도를 지운다. 이 순서라서 그 사이에
 *   앱이 죽으면 묵주기도가 마침에서 다시 열리고 기록은 upsert이다.
 *
 * @param scope `viewModelScope`가 된다. 테스트는 자체 scope를 넘긴다.
 */
internal class RosaryPrayingViewModel(
    today: TodayProvider,
    private val rosary: RosaryRepository,
    private val records: PrayerRecordRepository,
    private val haptics: Haptics,
    private val order: RosaryOrder = RosaryContent.order,
    private val gate: RosaryTapGate = RosaryTapGate(),
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : MviViewModel<RosaryPrayingUiState, RosaryPrayingIntent, RosaryPrayingEffect>(scope) {

    private val session = MutableStateFlow<PrayingSession>(PrayingSession.Loading)
    private var hapticsEnabled = true
    private var resumed = false
    private val writes = Mutex()

    override val state: StateFlow<RosaryPrayingUiState> = combine(
        session,
        today.today.map<_, LocalDate?> { it.prayerDay }.onStart { emit(null) },
    ) { session, prayerDay -> buildRosaryPrayingUiState(session, prayerDay, order) }
        .toState(initialValue = RosaryPrayingUiState.Loading)

    init {
        viewModelScope.launch {
            val progress = rosary.progress.first()
            hapticsEnabled = rosary.preferences.first().hapticsEnabled
            if (progress == null) {
                session.value = PrayingSession.None
                return@launch
            }
            val moved = redatedDay(progress, today.today.first())
            if (moved != null) persist { rosary.redate(moved) }
            session.value = PrayingSession.Active(
                mystery = progress.mystery,
                index = order.indexOf(progress.section, progress.bead),
                move = RosaryMove.OPENED,
                prayerDay = moved ?: progress.prayerDay,
            )
        }
    }

    override fun onIntent(intent: RosaryPrayingIntent) {
        when (intent) {
            RosaryPrayingIntent.AdvanceTapped -> advance()
            RosaryPrayingIntent.UndoClicked -> undo()
            RosaryPrayingIntent.ScreenResumed -> onResume()
            RosaryPrayingIntent.ScreenPaused -> onPause()
            RosaryPrayingIntent.BackClicked -> sendEffect(RosaryPrayingEffect.NavigateBack)
        }
    }

    /** 누르는 영역. 한 알 앞으로 간다(실수로 두 번 눌러도 한 번으로 센다). */
    private fun advance() {
        val current = session.value as? PrayingSession.Active ?: return
        if (!resumed || !gate.accept()) return
        val transition = order.advance(current.index)
        if (transition.completed) {
            session.value = PrayingSession.Finished(current.mystery, current.prayerDay)
            play(transition)
            persist {
                records.setCompleted(current.prayerDay, ChecklistItem.ROSARY, done = true)
                rosary.clear()
            }
        } else {
            moveTo(current, transition)
        }
    }

    /** "한 알 되돌리기". */
    private fun undo() {
        val current = session.value as? PrayingSession.Active ?: return
        if (!resumed) return
        val transition = order.undo(current.index) ?: return
        moveTo(current, transition)
    }

    /**
     * 화면이 앞에 있다(열렸거나 백그라운드에서 돌아왔다). 두 번 누름 간격이 지나면 다시 누름을 세고,
     * 다음 알이 바로 반응하도록 진동을 미리 준비한다.
     */
    private fun onResume() {
        resumed = true
        gate.hold()
        haptics.prepare()
    }

    /** 화면이 서서히 나타나거나 사라지는 중이거나 앱이 백그라운드에 있다. 이때의 누름은 알이 아니다. */
    private fun onPause() {
        resumed = false
    }

    private fun moveTo(current: PrayingSession.Active, transition: RosaryTransition) {
        val next = current.copy(index = transition.index, move = transition.move)
        session.value = next
        play(transition)
        val step = order.steps[next.index]
        persist { rosary.save(RosaryProgress(next.mystery, step.section, step.bead, next.prayerDay)) }
    }

    private fun play(transition: RosaryTransition) {
        if (hapticsEnabled) haptics.play(transition.haptic)
    }

    /**
     * [write]를 앞선 모든 쓰기 뒤에 실행한다(mutex가 공정해서 FIFO). 화면을 닫아도 끝까지 마친다.
     * undispatched로 시작하므로 이 호출이 돌아오기 전에 큐에 들어간다.
     */
    private fun persist(write: suspend () -> Unit) {
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable) { writes.withLock { write() } }
        }
    }
}
