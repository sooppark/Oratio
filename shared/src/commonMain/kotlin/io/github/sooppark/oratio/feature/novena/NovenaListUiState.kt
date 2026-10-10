package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.NovenaLimits
import kotlinx.datetime.LocalDate

/**
 * [prayerDay] 기준 54일·9일기도 목록(design §5-3).
 *
 * @property canStart 상한([NovenaLimits.MAX_ACTIVE]개 진행 중)이면 false: 시작 버튼 둘 다
 *   비활성이 되고 [NovenaCopy.CAP_NOTE]가 보인다.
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
 * 진행 중인 기도 하나.
 *
 * @property todayLine "12일째 · 청원 · 고통의 신비", "10월 9일 (금)에 시작해요" 또는 "마치는 날(…)이 지났어요".
 * @property intentionPreview 메모, 최대 두 줄까지 보인다(상세 화면에는 전부 있다).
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

/** 끝났거나 보관된 기도: "54일기도 · 2026년 5월 1일 – 6월 23일 · 마침". */
internal data class NovenaPastItem(val id: Long, val text: String, val spokenText: String)

/** 순수: 진행 중인 것이 먼저(저장된 대로 시작이 오래된 순), 그다음 지난 것이 최근 순. */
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

/** 진행 중인 기도가 [prayerDay]에 어디쯤인지 한 줄로. */
internal fun todayLine(novena: Novena, prayerDay: LocalDate): String {
    val today = novena.dayOn(prayerDay)
    return when {
        today != null -> NovenaCopy.dayLine(novena, today)
        prayerDay < novena.startDate -> NovenaCopy.startsOn(novena.startDate)
        prayerDay > novena.endDate -> NovenaCopy.endedOn(novena.endDate)
        // 변경으로 뒤에 남은 날짜(시계를 되돌렸을 때만): 다음 예정 날.
        else -> NovenaCopy.nextOn(novena.plannedDates.first { it > prayerDay })
    }
}
