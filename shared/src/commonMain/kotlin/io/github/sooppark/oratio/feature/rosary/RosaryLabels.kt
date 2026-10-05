package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.feature.pray.displayName
import io.github.sooppark.oratio.feature.today.koreanDateLabel
import io.github.sooppark.oratio.feature.today.koreanShortDateLabel
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

// Korean copy of the rosary that depends on the position (해요체, docs/02 §8-3). Particles are fixed
// by construction: every set name ends in 신비 (vowel → 를, 로); 시작, N단 and 마침 end in a consonant (→ 을, 으로).

/**
 * A line shown on screen and its spoken twin: screen readers get [spoken] (dates as "10월 6일
 * 화요일", no arrows), sighted users [text] ("10월 6일 (화)", "→").
 */
internal data class Phrase(val text: String, val spoken: String)

/** Big title of the counter: 시작 / 2단 / 마침. */
internal fun visibleTitle(step: RosaryStep): String = when (step.section) {
    RosarySection.OPENING -> "시작"
    RosarySection.CLOSING -> "마침"
    else -> "${step.section}단"
}

/** The bead under the finger: 십자가 / 큰 알 / 2번째 작은 알 (opening) / 4번째 알 (decade) / 마침 기도. */
internal fun visiblePosition(step: RosaryStep): String = when (step.kind) {
    BeadKind.CROSS -> "십자가"
    BeadKind.LARGE -> "큰 알"
    BeadKind.SMALL -> if (step.section == RosarySection.OPENING) "${step.smallNumber}번째 작은 알" else "${step.smallNumber}번째 알"
    BeadKind.END -> "마침 기도"
}

/** Section and bead in one phrase: 시작 십자가 / 시작 1번째 작은 알 / 2단 큰 알 / 2단 4번째 알 / 마침 기도. */
internal fun spokenPosition(step: RosaryStep): String = when (step.section) {
    RosarySection.OPENING -> "시작 ${visiblePosition(step)}"
    RosarySection.CLOSING -> visiblePosition(step)
    else -> "${step.section}단 ${visiblePosition(step)}"
}

/** Where the user is and what to say there: "2단 10번째 알, 성모송, 영광송, 구원을 비는 기도". */
internal fun spokenStep(step: RosaryStep): String = (listOf(spokenPosition(step)) + step.prayerTitles).joinToString(", ")

/** Where a saved rosary continues: 시작 기도 / 2단 큰 알 / 2단 4번째 알 / 마침 기도. */
internal fun resumeLabel(step: RosaryStep): String = when (step.section) {
    RosarySection.OPENING -> "시작 기도"
    else -> spokenPosition(step)
}

/**
 * What a screen reader announces after [move] (the live region of the counter), [step] being the
 * step now current. Completion is announced by the completed screen ([completionMessage]).
 */
internal fun announcement(move: RosaryMove, step: RosaryStep, mystery: RosaryMystery): String = when (move) {
    RosaryMove.OPENED ->
        if (step.index == 0) "${mystery.displayName}를 시작해요. ${spokenStep(step)}" else "${mystery.displayName}를 이어서 바쳐요. ${spokenStep(step)}"
    RosaryMove.ADVANCED, RosaryMove.COMPLETED -> spokenStep(step)
    // The step after a decade's last bead is the next section's first: the finished decade is the one before it.
    RosaryMove.DECADE_FINISHED -> "${step.section - 1}단을 마쳤어요. ${spokenStep(step)}"
    RosaryMove.UNDONE -> "한 알 되돌렸어요. ${spokenStep(step)}"
}

/** "10월 6일 (화) 기도에 기록했어요." — always with the date, so it is right at 01:00 too. */
internal fun completionMessage(prayerDay: LocalDate): Phrase = Phrase(
    text = "${koreanShortDateLabel(prayerDay)} 기도에 기록했어요.",
    spoken = "${koreanDateLabel(prayerDay)} 기도에 기록했어요.",
)

/** The three lines of the "묵주기도 순서" guide (names and order only, docs/02 §8-3). */
internal fun orderSummaryLines(summary: RosaryOrderSummary): List<Phrase> = listOf(
    orderLine("시작", "시작", summary.opening),
    orderLine("1–5단", "1단부터 5단까지", summary.decade),
    orderLine("마침", "마침", summary.closing),
)

private fun orderLine(part: String, spokenPart: String, items: List<OrderItem>): Phrase {
    val names = items.map { if (it.repeat > 1) "${it.title} ${it.repeat}번" else it.title }
    return Phrase(
        text = "$part · ${names.joinToString(" → ")}",
        // TalkBack and VoiceOver read "→" and "·" aloud; commas pause instead.
        spoken = (listOf(spokenPart) + names).joinToString(", "),
    )
}

/** 월요일 … 일요일 (feature/today keeps its own private copy; F3 owns that file). */
internal val DayOfWeek.koreanWeekday: String
    get() = when (this) {
        DayOfWeek.MONDAY -> "월요일"
        DayOfWeek.TUESDAY -> "화요일"
        DayOfWeek.WEDNESDAY -> "수요일"
        DayOfWeek.THURSDAY -> "목요일"
        DayOfWeek.FRIDAY -> "금요일"
        DayOfWeek.SATURDAY -> "토요일"
        DayOfWeek.SUNDAY -> "일요일"
    }
