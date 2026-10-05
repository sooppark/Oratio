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
 * The rosary start screen (docs/02 §8-3): the rosary in progress first, then the set to pray
 * (the prayer day's set preselected), the vibration choice and the order guide.
 *
 * @property snapshot and [progress] are what the actions act on: a start or resume belongs to the
 *   prayer day shown here.
 * @property prayedTitle "오늘 묵주기도를 바쳤어요", only when nothing is in progress.
 * @property confirmation set while starting another set would replace the rosary in progress; the
 *   screen then shows it with 네/아니요 in place of the start button.
 * @property hapticsAvailable false on a device without a vibrator: the switch is disabled.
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
 * @property dayNote for a rosary from another prayer day: where it started and which day it will count for.
 */
internal data class ResumeCard(val position: String, val dayNote: Phrase?)

/** A set-of-mysteries chip; the prayer day's set carries its weekday ("고통의 신비 · 금요일"). */
internal data class MysteryChoice(val mystery: RosaryMystery, val label: String, val selected: Boolean)

/** What the start screen keeps in memory only. */
internal data class RosaryStartChoices(
    val userChoice: RosaryMystery? = null,
    val confirming: Boolean = false,
    val availability: HapticAvailability = HapticAvailability.AVAILABLE,
)

/**
 * The start screen for [snapshot]. Pure.
 *
 * @param prayedToday ROSARY is recorded on the snapshot's prayer day.
 * @param requested the set asked for by [io.github.sooppark.oratio.app.navigation.RosaryKey] (F3), or null.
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

/** "오늘 묵주기도를 바쳤어요", or between midnight and the boundary "어제 기도로 묵주기도를 바쳤어요". */
internal fun prayedTitle(night: Boolean): String = if (night) "어제 기도로 묵주기도를 바쳤어요" else "오늘 묵주기도를 바쳤어요"

/** Said before the user resumes a rosary from another prayer day, so the record day is no surprise. */
private fun resumeDayNote(progress: RosaryProgress, snapshot: TodaySnapshot): Phrase? {
    if (redatedDay(progress, snapshot) == null) return null
    return Phrase(
        text = "${koreanShortDateLabel(progress.prayerDay)}에 시작한 기도예요. " +
            "이어서 바치면 ${koreanShortDateLabel(snapshot.prayerDay)} 기도로 기록돼요.",
        spoken = "${koreanDateLabel(progress.prayerDay)}에 시작한 기도예요. " +
            "이어서 바치면 ${koreanDateLabel(snapshot.prayerDay)} 기도로 기록돼요.",
    )
}
