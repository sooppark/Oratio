package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryPreferences
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import io.github.sooppark.oratio.feature.pray.displayName
import io.github.sooppark.oratio.feature.today.boundaryLabel
import io.github.sooppark.oratio.feature.today.koreanDateLabel
import io.github.sooppark.oratio.feature.today.koreanName
import io.github.sooppark.oratio.feature.today.koreanShortDateLabel
import io.github.sooppark.oratio.platform.HapticAvailability

/**
  * 묵주기도 시작 화면(docs/02 §8-3). 진행 중인 묵주기도가 먼저 나오고, 이어서 바칠 신비(기도일의
  * 신비가 미리 선택됨), 진동 선택, 순서 안내가 나온다.
 *
  * @property snapshot 과 [progress]는 동작이 대상으로 삼는 값이다. 시작이나 이어하기는
  *   여기 보이는 기도일에 속한다.
  * @property prayedTitle "오늘 묵주기도를 바쳤어요". 진행 중인 것이 없을 때만 쓴다.
  * @property confirmation 다른 신비를 시작하면 진행 중인 묵주기도를 대체할 때 설정된다.
  *   이때 화면은 시작 버튼 대신 네/아니요를 보여 준다.
  * @property hapticsAvailable 진동기가 없는 기기에서는 false이며 스위치가 비활성화된다.
 */
internal data class RosaryStartUiState(
    val snapshot: TodaySnapshot,
    val progress: RosaryProgress?,
    val resume: ResumeCard?,
    val prayedTitle: String?,
    val setTitle: String,
    val setSupporting: String,
    val boundaryNote: String?,
    val choices: List<MysteryChoice>,
    val chosen: RosaryMystery,
    val startLabel: String,
    val confirmation: String?,
    val hapticsEnabled: Boolean,
    val hapticsAvailable: Boolean,
    val hapticsDescription: String,
    val orderLines: List<Phrase>,
)

/**
 * @property position "고통의 신비 · 2단 4번째 알 차례예요".
  * @property dayNote 다른 기도일의 묵주기도에 대해, 어디서 시작했고 어느 날로 기록되는지.
 */
internal data class ResumeCard(val position: String, val dayNote: Phrase?)

/** 신비 묶음 칩. 기도일의 묶음에는 요일이 붙는다("고통의 신비 · 금요일"). */
internal data class MysteryChoice(val mystery: RosaryMystery, val label: String, val selected: Boolean)

/** 시작 화면이 메모리에만 두는 것. */
internal data class RosaryStartChoices(
    val userChoice: RosaryMystery? = null,
    val confirming: Boolean = false,
    val availability: HapticAvailability = HapticAvailability.AVAILABLE,
)

/**
  * [snapshot]에 대한 시작 화면. 순수 함수이다.
 *
  * @param prayedToday 스냅샷의 기도일에 ROSARY가 기록되어 있다.
  * @param requested [io.github.sooppark.oratio.app.navigation.RosaryKey](F3)가 요청한 신비. 없으면 null이다.
 */
internal fun buildRosaryStartUiState(
    snapshot: TodaySnapshot,
    progress: RosaryProgress?,
    preferences: RosaryPreferences,
    prayedToday: Boolean,
    choices: RosaryStartChoices,
    requested: RosaryMystery?,
    order: RosaryOrder = RosaryContent.order,
): RosaryStartUiState {
    val night = snapshot.prayerDay != snapshot.calendarDate
    val default = defaultMystery(snapshot)
    val weekday = snapshot.prayerDay.dayOfWeek.koreanName
    val chosen = chosenMystery(choices.userChoice, requested, snapshot)
    val resumeAt = progress?.let { resumeLabel(order.steps[order.indexOf(it.section, it.bead)]) }
    return RosaryStartUiState(
        snapshot = snapshot,
        progress = progress,
        resume = progress?.let { ResumeCard("${it.mystery.displayName} · $resumeAt 차례예요", resumeDayNote(it, snapshot)) },
        prayedTitle = prayedTitle(night).takeIf { progress == null && prayedToday },
        setTitle = if (night) "어제의 신비" else "오늘의 신비",
        setSupporting = "${weekday}에는 ${default.displayName}를 바쳐요",
        boundaryNote = if (night) "${boundaryLabel(snapshot.boundary)}까지는 어제 기도로 기록돼요" else null,
        choices = RosaryMystery.entries.map { mystery ->
            MysteryChoice(
                mystery = mystery,
                label = if (mystery == default) "${mystery.displayName} · $weekday" else mystery.displayName,
                selected = mystery == chosen,
            )
        },
        chosen = chosen,
        startLabel = if (progress == null) "${chosen.displayName}로 시작하기" else "${chosen.displayName}로 새로 시작하기",
        confirmation = progress?.takeIf { choices.confirming }
            ?.let { "새로 시작하면 이어 바치던 자리(${it.mystery.displayName} · $resumeAt)는 지워져요." },
        hapticsEnabled = preferences.hapticsEnabled,
        hapticsAvailable = choices.availability != HapticAvailability.NO_VIBRATOR,
        hapticsDescription = when (choices.availability) {
            HapticAvailability.AVAILABLE -> RosaryCopy.HAPTICS_DESCRIPTION
            HapticAvailability.NO_VIBRATOR -> RosaryCopy.NO_VIBRATOR
            HapticAvailability.POWER_SAVING -> "${RosaryCopy.HAPTICS_DESCRIPTION} ${RosaryCopy.POWER_SAVING}"
        },
        orderLines = orderSummaryLines(order.summary),
    )
}

/** "오늘 묵주기도를 바쳤어요", 자정부터 경계 사이에는 "어제 기도로 묵주기도를 바쳤어요". */
internal fun prayedTitle(night: Boolean): String = if (night) "어제 기도로 묵주기도를 바쳤어요" else "오늘 묵주기도를 바쳤어요"

/** 다른 기도일의 묵주기도를 이어 가기 전에 알려, 기록되는 날이 뜻밖이지 않게 한다. */
private fun resumeDayNote(progress: RosaryProgress, snapshot: TodaySnapshot): Phrase? {
    if (redatedDay(progress, snapshot) == null) return null
    return Phrase(
        text = "${koreanShortDateLabel(progress.prayerDay)}에 시작한 기도예요. " +
            "이어서 바치면 ${koreanShortDateLabel(snapshot.prayerDay)} 기도로 기록돼요.",
        spoken = "${koreanDateLabel(progress.prayerDay)}에 시작한 기도예요. " +
            "이어서 바치면 ${koreanDateLabel(snapshot.prayerDay)} 기도로 기록돼요.",
    )
}
