package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.designsystem.component.BeadMark
import io.github.sooppark.oratio.core.designsystem.component.BeadShape
import io.github.sooppark.oratio.core.designsystem.component.BeadStripItem
import io.github.sooppark.oratio.feature.pray.displayName
import io.github.sooppark.oratio.feature.today.koreanShortDateLabel
import kotlinx.datetime.LocalDate

/** 기도 화면이 어디에 있는지, 메모리에서(열린 뒤에는 이것이 기준 값이다). */
internal sealed interface PrayingSession {
    data object Loading : PrayingSession

    /** 화면이 열렸을 때 진행 중인 것이 없었다. */
    data object None : PrayingSession

    /** 단계 [index]에 있다. [move]는 여기로 이끈 동작이고, 끝나면 [prayerDay]에 기록한다. */
    data class Active(val mystery: RosaryMystery, val index: Int, val move: RosaryMove, val prayerDay: LocalDate) : PrayingSession

    data class Finished(val mystery: RosaryMystery, val prayerDay: LocalDate) : PrayingSession
}

/** 기도 화면이 보여 주는 것. */
internal sealed interface RosaryPrayingUiState {
    data object Loading : RosaryPrayingUiState

    data object NoSession : RosaryPrayingUiState

    /**
      * [BeadCounter][io.github.sooppark.oratio.core.designsystem.component.BeadCounter] 인자.
     *
      * @property eyebrow 신비, 그리고 기록일이 더 이상 현재 기도일이 아니면 그 날
      *   (03:00 전에 묵주기도를 시작해 아직 바치는 중): "고통의 신비 · 10월 2일 (금) 기도".
      * @property spokenState 매 동작 뒤 스크린 리더가 알리는 것.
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
  * [session]에 대한 기도 화면. 순수 함수이다.
 *
  * @param currentPrayerDay 지금의 기도일(시계를 읽기 전에는 null).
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

/** [step] 부분의 알들. 바친 것 / 현재 / 남은 것으로 표시한다. */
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
