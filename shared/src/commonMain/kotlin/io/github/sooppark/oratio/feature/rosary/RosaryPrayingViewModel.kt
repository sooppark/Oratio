package io.github.sooppark.oratio.feature.rosary

import androidx.lifecycle.ViewModel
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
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
) : ViewModel(scope) {

    private val session = MutableStateFlow<PrayingSession>(PrayingSession.Loading)
    private var hapticsEnabled = true
    private val writes = Mutex()

    val state: StateFlow<RosaryPrayingUiState> = combine(
        session,
        today.today.map<_, LocalDate?> { it.prayerDay }.onStart { emit(null) },
    ) { session, prayerDay -> buildRosaryPrayingUiState(session, prayerDay, order) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = RosaryPrayingUiState.Loading)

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

    /** The tap area: one bead forward (an accidental double tap counts once). */
    fun advance() {
        val current = session.value as? PrayingSession.Active ?: return
        if (!gate.accept()) return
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
    fun undo() {
        val current = session.value as? PrayingSession.Active ?: return
        val transition = order.undo(current.index) ?: return
        moveTo(current, transition)
    }

    /** The screen is shown again: warm the vibration up so the next bead responds at once. */
    fun onResume() {
        haptics.prepare()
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

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
