package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.NovenaLimits
import kotlinx.datetime.LocalDate

/**
 * The 54일·9일기도 list (design §5-3) on [prayerDay].
 *
 * @property canStart false at the cap ([NovenaLimits.MAX_ACTIVE] active): both start buttons are
 *   disabled and [NovenaCopy.CAP_NOTE] is shown.
 */
internal data class NovenaListUiState(
    val prayerDay: LocalDate,
    val active: List<NovenaListItem>,
    val past: List<NovenaPastItem>,
    val canStart: Boolean,
) {
    val isEmpty: Boolean get() = active.isEmpty() && past.isEmpty()
}

/**
 * One active novena.
 *
 * @property todayLine "12일째 · 청원 · 고통의 신비", "10월 9일 (금)에 시작해요" or "마치는 날(…)이 지났어요".
 * @property intentionPreview the memo, shown in at most two lines (the detail screen has all of it).
 */
internal data class NovenaListItem(
    val id: Long,
    val title: String,
    val todayLine: String,
    val datesLine: String,
    val spokenDatesLine: String,
    val progressLine: String,
    val intentionPreview: String?,
    val prompt: MissedPrompt?,
)

/** A finished or archived novena: "54일기도 · 2026년 5월 1일 – 6월 23일 · 마침". */
internal data class NovenaPastItem(val id: Long, val text: String, val spokenText: String)

/** Pure: active first (oldest start first, as stored), then the past ones, most recent first. */
internal fun novenaListUiState(novenas: List<Novena>, prayerDay: LocalDate): NovenaListUiState {
    val (active, past) = novenas.partition { it.isActive(prayerDay) }
    return NovenaListUiState(
        prayerDay = prayerDay,
        active = active.map { novena ->
            val sameKind = active.count { it.kind == novena.kind } > 1
            NovenaListItem(
                id = novena.id,
                title = NovenaCopy.listTitle(novena, sameKind),
                todayLine = todayLine(novena, prayerDay),
                datesLine = NovenaCopy.datesLine(novena),
                spokenDatesLine = NovenaCopy.spokenDatesLine(novena),
                progressLine = NovenaCopy.progressLine(novena),
                intentionPreview = novena.intention?.text?.let(NovenaCopy::intentionPreview),
                prompt = missedPrompt(novena, prayerDay),
            )
        },
        past = past.sortedByDescending { it.endDate }.map { NovenaPastItem(it.id, NovenaCopy.pastLine(it), NovenaCopy.spokenPastLine(it)) },
        canStart = active.size < NovenaLimits.MAX_ACTIVE,
    )
}

/** Where an active novena stands on [prayerDay], in one line. */
internal fun todayLine(novena: Novena, prayerDay: LocalDate): String {
    val today = novena.dayOn(prayerDay)
    return when {
        today != null -> NovenaCopy.dayLine(novena, today)
        prayerDay < novena.startDate -> NovenaCopy.startsOn(novena.startDate)
        prayerDay > novena.endDate -> NovenaCopy.endedOn(novena.endDate)
        // A date a shift left behind (only after the clock moved back): the next planned day.
        else -> NovenaCopy.nextOn(novena.plannedDates.first { it > prayerDay })
    }
}
