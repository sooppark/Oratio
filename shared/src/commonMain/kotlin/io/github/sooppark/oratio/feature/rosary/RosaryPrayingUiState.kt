package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.designsystem.component.BeadMark
import io.github.sooppark.oratio.core.designsystem.component.BeadShape
import io.github.sooppark.oratio.core.designsystem.component.BeadStripItem
import io.github.sooppark.oratio.feature.pray.displayName
import io.github.sooppark.oratio.feature.today.koreanShortDateLabel
import kotlinx.datetime.LocalDate

/** Where the praying screen is, in memory (its source of truth once opened). */
internal sealed interface PrayingSession {
    data object Loading : PrayingSession

    /** Nothing was in progress when the screen opened. */
    data object None : PrayingSession

    /** At step [index]; [move] is what led here; recorded on [prayerDay] when finished. */
    data class Active(val mystery: RosaryMystery, val index: Int, val move: RosaryMove, val prayerDay: LocalDate) : PrayingSession

    data class Finished(val mystery: RosaryMystery, val prayerDay: LocalDate) : PrayingSession
}

/** What the praying screen shows. */
internal sealed interface RosaryPrayingUiState {
    data object Loading : RosaryPrayingUiState

    data object NoSession : RosaryPrayingUiState

    /**
     * The [BeadCounter][io.github.sooppark.oratio.core.designsystem.component.BeadCounter] arguments.
     *
     * @property eyebrow the set, plus the record day when it is no longer the current prayer day
     *   (the rosary was started before 03:00 and is still being prayed): "고통의 신비 · 10월 2일 (금) 기도".
     * @property spokenState what screen readers announce after each move.
     */
    data class Praying(
        val eyebrow: String,
        val title: String,
        val position: String,
        val prayers: List<String>,
        val beads: List<BeadStripItem>,
        val spokenState: String,
        val advanceLabel: String,
        val advanceActionLabel: String,
        val hint: String,
        val canUndo: Boolean,
    ) : RosaryPrayingUiState

    data class Completed(val mysteryLabel: String, val message: Phrase) : RosaryPrayingUiState
}

/**
 * The praying screen for [session]. Pure.
 *
 * @param currentPrayerDay the prayer day now (null until the clock is read).
 */
internal fun buildRosaryPrayingUiState(
    session: PrayingSession,
    currentPrayerDay: LocalDate?,
    order: RosaryOrder = RosaryContent.order,
): RosaryPrayingUiState = when (session) {
    PrayingSession.Loading -> RosaryPrayingUiState.Loading
    PrayingSession.None -> RosaryPrayingUiState.NoSession
    is PrayingSession.Finished -> RosaryPrayingUiState.Completed(session.mystery.displayName, completionMessage(session.prayerDay))
    is PrayingSession.Active -> {
        val step = order.steps[session.index]
        val closing = step.index == order.lastIndex
        val otherDay = currentPrayerDay != null && currentPrayerDay != session.prayerDay
        RosaryPrayingUiState.Praying(
            eyebrow = session.mystery.displayName + if (otherDay) " · ${koreanShortDateLabel(session.prayerDay)} 기도" else "",
            title = visibleTitle(step),
            position = visiblePosition(step),
            prayers = step.prayerTitles,
            beads = beadStrip(order, step),
            spokenState = announcement(session.move, step, session.mystery),
            advanceLabel = if (closing) RosaryCopy.FINISH else RosaryCopy.NEXT_BEAD,
            advanceActionLabel = if (closing) RosaryCopy.FINISH else RosaryCopy.NEXT_BEAD_ACTION,
            hint = if (closing) RosaryCopy.HINT_CLOSING else RosaryCopy.HINT,
            canUndo = step.index > 0,
        )
    }
}

/** The beads of [step]'s section, marked prayed / current / ahead. */
private fun beadStrip(order: RosaryOrder, step: RosaryStep): List<BeadStripItem> =
    order.steps.filter { it.section == step.section }.map { bead ->
        BeadStripItem(
            shape = when (bead.kind) {
                BeadKind.CROSS -> BeadShape.Cross
                BeadKind.LARGE -> BeadShape.Large
                BeadKind.SMALL -> BeadShape.Small
                BeadKind.END -> BeadShape.Medal
            },
            mark = when {
                bead.index < step.index -> BeadMark.Done
                bead.index == step.index -> BeadMark.Current
                else -> BeadMark.Upcoming
            },
        )
    }
