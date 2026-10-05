package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import io.github.sooppark.oratio.feature.pray.displayName
import io.github.sooppark.oratio.feature.today.koreanDateLabel
import io.github.sooppark.oratio.feature.today.koreanShortDateLabel

/**
 * The 묵주기도 card on the 기도 home: what to do next, in this order of precedence —
 * a rosary in progress (이어서 바치기), else the prayer day's rosary already prayed, else the day's set.
 *
 * @property snapshot and [progress] are what "이어서 바치기" acts on.
 * @property lines the status under the card's description.
 * @property prayed shows a check mark (decorative; the line says it in words).
 * @property resumes the button continues the rosary in progress instead of opening the start screen.
 */
internal data class RosaryHomeUiState(
    val snapshot: TodaySnapshot,
    val progress: RosaryProgress?,
    val lines: List<Phrase>,
    val prayed: Boolean,
    val actionLabel: String,
    val resumes: Boolean,
)

/** The card for [snapshot]. Pure. [prayedToday]: ROSARY is recorded on the snapshot's prayer day. */
internal fun rosaryHomeState(
    snapshot: TodaySnapshot,
    progress: RosaryProgress?,
    prayedToday: Boolean,
    order: RosaryOrder = RosaryContent.order,
): RosaryHomeUiState {
    val night = snapshot.prayerDay != snapshot.calendarDate
    return when {
        progress != null -> {
            val at = resumeLabel(order.steps[order.indexOf(progress.section, progress.bead)])
            val position = "${progress.mystery.displayName} · $at 차례예요"
            val started = Phrase(
                text = "${koreanShortDateLabel(progress.prayerDay)}에 시작했어요",
                spoken = "${koreanDateLabel(progress.prayerDay)}에 시작했어요",
            ).takeIf { redatedDay(progress, snapshot) != null }
            RosaryHomeUiState(
                snapshot, progress, listOfNotNull(Phrase(position, position), started),
                prayed = false, actionLabel = RosaryCopy.RESUME_ACTION, resumes = true,
            )
        }
        prayedToday -> {
            val title = prayedTitle(night)
            RosaryHomeUiState(snapshot, null, listOf(Phrase(title, title)), prayed = true, actionLabel = RosaryCopy.HOME_OPEN, resumes = false)
        }
        else -> {
            val line = "${if (night) "어제의 신비" else "오늘의 신비"} · ${defaultMystery(snapshot).displayName}"
            RosaryHomeUiState(snapshot, null, listOf(Phrase(line, line)), prayed = false, actionLabel = RosaryCopy.HOME_START, resumes = false)
        }
    }
}
