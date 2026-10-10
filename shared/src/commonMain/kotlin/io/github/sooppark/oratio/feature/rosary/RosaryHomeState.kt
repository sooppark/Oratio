package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import io.github.sooppark.oratio.feature.pray.displayName
import io.github.sooppark.oratio.feature.today.koreanDateLabel
import io.github.sooppark.oratio.feature.today.koreanShortDateLabel

/**
 * 기도 홈의 묵주기도 카드: 다음에 할 일을 이 우선순위로 보인다 —
 * 진행 중인 묵주기도(이어서 바치기), 아니면 이미 바친 기도일의 묵주기도, 아니면 그날의 묶음.
 *
 * @property snapshot [progress]와 함께 "이어서 바치기"가 다루는 대상이다.
 * @property lines 카드 설명 아래의 상태 줄.
 * @property prayed 체크 표시를 보인다(장식, 줄이 말로도 알려 준다).
 * @property resumes 버튼이 시작 화면을 열지 않고 진행 중인 묵주기도를 이어 간다.
 */
internal data class RosaryHomeUiState(
    val snapshot: TodaySnapshot,
    val progress: RosaryProgress?,
    val lines: List<Phrase>,
    val prayed: Boolean,
    val actionLabel: String,
    val resumes: Boolean,
)

/** [snapshot]의 카드. 순수. [prayedToday]: 스냅샷의 기도일에 ROSARY가 기록되어 있다. */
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
