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
 * The praying screen (docs/02 §8-3): one tap = one bead, with a vibration per bead, a stronger one
 * per decade and a distinct one at the end and on undo.
 *
 * - **Opening** reads the rosary in progress once. A rosary from another prayer day is moved to
 *   the current one ([redatedDay]; opening the screen again — after Android restored it, or the
 *   next morning — is a resume, design review S4). Crossing 03:00 while the screen is open does
 *   not move it.
 * - **In memory is the truth** afterwards: the screen never re-reads its own writes, which could
 *   flash back to an older bead.
 * - **Every move is written**, in order, through one queue that finishes even when the screen is
 *   closed right after a tap ([persist]); only process death can lose the write in flight (one bead).
 * - **Taps count only while the screen is resumed** ([RosaryPrayingIntent.ScreenResumed]..[RosaryPrayingIntent.ScreenPaused]), and not within the
 *   double-tap gap after it comes to the front. Navigation keeps a screen below resumed while it
 *   fades in or out, so the second tap of a double tap on "이어서 바치기" and a tap on a screen
 *   that is already leaving move no bead (docs/09 §5-2, §5-3).
 * - **Completion** records ROSARY on the session's prayer day, then clears the rosary in progress,
 *   in that order: if the app dies in between, the rosary reopens at 마침 and the record is an upsert.
 *
 * @param scope becomes `viewModelScope`; tests pass their own.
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

    /** The tap area: one bead forward (an accidental double tap counts once). */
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
     * The screen is in front (opened, or back from the background): taps count again after the
     * double-tap gap, and the vibration is warmed up so the next bead responds at once.
     */
    private fun onResume() {
        resumed = true
        gate.hold()
        haptics.prepare()
    }

    /** The screen is fading in or out, or the app is in the background: taps are not beads. */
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
     * Runs [write] after every earlier one (the mutex is fair, so FIFO), to the end even when the
     * screen is closed: started undispatched, so it is queued before this call returns.
     */
    private fun persist(write: suspend () -> Unit) {
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable) { writes.withLock { write() } }
        }
    }
}
