package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.feature.pray.displayName
import io.github.sooppark.oratio.feature.today.koreanDateLabel
import io.github.sooppark.oratio.feature.today.koreanShortDateLabel
import kotlinx.datetime.LocalDate

// 위치에 따라 달라지는 묵주기도의 한국어 문구(해요체, docs/02 §8-3). 조사는 구조로 고정한다.
// 묶음 이름은 모두 신비로 끝나므로(모음 → 를, 로) 시작, N단, 마침은 받침으로 끝난다(→ 을, 으로).

/**
 * 화면에 보이는 한 줄과 그것을 소리 내어 읽는 짝. 화면 낭독기는 [spoken](날짜는 "10월 6일
 * 화요일", 화살표 없음)을, 눈으로 보는 사용자는 [text]("10월 6일 (화)", "→")를 받는다.
 */
internal data class Phrase(val text: String, val spoken: String)

/** 카운터의 큰 제목: 시작 / 2단 / 마침. */
internal fun visibleTitle(step: RosaryStep): String = when (step.section) {
    RosarySection.OPENING -> "시작"
    RosarySection.CLOSING -> "마침"
    else -> "${step.section}단"
}

/** 손가락 아래의 알: 십자가 / 큰 알 / 2번째 작은 알(시작) / 4번째 알(단) / 마침 기도. */
internal fun visiblePosition(step: RosaryStep): String = when (step.kind) {
    BeadKind.CROSS -> "십자가"
    BeadKind.LARGE -> "큰 알"
    BeadKind.SMALL -> if (step.section == RosarySection.OPENING) "${step.smallNumber}번째 작은 알" else "${step.smallNumber}번째 알"
    BeadKind.END -> "마침 기도"
}

/** 묶음과 알을 한 구절로: 시작 십자가 / 시작 1번째 작은 알 / 2단 큰 알 / 2단 4번째 알 / 마침 기도. */
internal fun spokenPosition(step: RosaryStep): String = when (step.section) {
    RosarySection.OPENING -> "시작 ${visiblePosition(step)}"
    RosarySection.CLOSING -> visiblePosition(step)
    else -> "${step.section}단 ${visiblePosition(step)}"
}

/** 사용자의 위치와 거기서 바칠 기도: "2단 10번째 알, 성모송, 영광송, 구원을 비는 기도". */
internal fun spokenStep(step: RosaryStep): String = (listOf(spokenPosition(step)) + step.prayerTitles).joinToString(", ")

/** 저장된 묵주기도가 이어질 곳: 시작 기도 / 2단 큰 알 / 2단 4번째 알 / 마침 기도. */
internal fun resumeLabel(step: RosaryStep): String = when (step.section) {
    RosarySection.OPENING -> "시작 기도"
    else -> spokenPosition(step)
}

/**
 * [move] 뒤에 화면 낭독기가 알려 주는 말(카운터가 알린다). [step]은 지금 현재인 단계이다.
 * 완료는 완료 화면이 알린다([completionMessage]).
 */
internal fun announcement(move: RosaryMove, step: RosaryStep, mystery: RosaryMystery): String = when (move) {
    RosaryMove.OPENED ->
        if (step.index == 0) "${mystery.displayName}를 시작해요. ${spokenStep(step)}" else "${mystery.displayName}를 이어서 바쳐요. ${spokenStep(step)}"
    RosaryMove.ADVANCED, RosaryMove.COMPLETED -> spokenStep(step)
    // 단의 마지막 알 다음 단계는 다음 묶음의 첫 단계이므로, 끝난 단은 그 바로 앞의 단이다.
    RosaryMove.DECADE_FINISHED -> "${step.section - 1}단을 마쳤어요. ${spokenStep(step)}"
    RosaryMove.UNDONE -> "한 알 되돌렸어요. ${spokenStep(step)}"
}

/** "10월 6일 (화) 기도에 기록했어요." — 01:00에도 맞도록 항상 날짜를 붙인다. */
internal fun completionMessage(prayerDay: LocalDate): Phrase = Phrase(
    text = "${koreanShortDateLabel(prayerDay)} 기도에 기록했어요.",
    spoken = "${koreanDateLabel(prayerDay)} 기도에 기록했어요.",
)

/** "묵주기도 순서" 안내의 세 줄(이름과 순서만, docs/02 §8-3). */
internal fun orderSummaryLines(summary: RosaryOrderSummary): List<Phrase> = listOf(
    orderLine("시작", "시작", summary.opening),
    orderLine("1–5단", "1단부터 5단까지", summary.decade),
    orderLine("마침", "마침", summary.closing),
)

private fun orderLine(part: String, spokenPart: String, items: List<OrderItem>): Phrase {
    val names = items.map { if (it.repeat > 1) "${it.title} ${it.repeat}번" else it.title }
    return Phrase(
        text = "$part · ${names.joinToString(" → ")}",
        // TalkBack과 VoiceOver는 "→"와 "·"를 소리 내어 읽는다. 대신 쉼표로 쉬게 한다.
        spoken = (listOf(spokenPart) + names).joinToString(", "),
    )
}
