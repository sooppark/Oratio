package io.github.sooppark.oratio.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioCard
import io.github.sooppark.oratio.core.designsystem.component.OratioSectionHeader
import io.github.sooppark.oratio.core.designsystem.component.TodayChecklistItem
import io.github.sooppark.oratio.feature.novena.MissedDaysCard
import io.github.sooppark.oratio.feature.novena.MissedPrompt
import io.github.sooppark.oratio.feature.novena.NovenaCopy
import io.github.sooppark.oratio.feature.novena.PreviewMissed
import io.github.sooppark.oratio.feature.novena.PreviewNine
import io.github.sooppark.oratio.feature.novena.PreviewOngoing
import io.github.sooppark.oratio.feature.novena.PreviewPrayerDay
import io.github.sooppark.oratio.feature.novena.missedPrompt
import kotlinx.datetime.LocalDate

/**
  * 오늘의 "진행 중인 기도"(F3, design §5-2): 진행 중인 모든 9일기도의 오늘 날을 체크리스트 줄로,
  * 그리고 기록이 없는 날 안내를 줄 위에 둔다. 오늘을 체크하기 전에 답하게 하려는 것이다
  * (review S1). 9일기도 날을 체크해도 묵주기도는 체크하지 않으며(잠정 P13),
  * 메모는 여기에 보이지 않는다(P15).
 *
  * @property prayerDay 줄들의 기도일(체크리스트와 같다).
 */
internal data class TodayNovenaSection(
    val prayerDay: LocalDate,
    val rows: List<TodayNovenaRow>,
    val prompts: List<MissedPrompt>,
)

/** "54일기도"(같은 종류가 둘이면 "54일기도 · 7월 3일 시작") 아래 "12일째 · 청원 · 고통의 신비". */
internal data class TodayNovenaRow(val novenaId: Long, val day: Int, val label: String, val detail: String, val done: Boolean)

/**
  * [prayerDay]의 섹션. 그날 날이나 안내가 있는 진행 중인 9일기도가 없으면 null이다. 줄은 저장된 순서(시작일, id)를 따른다.
  * 이미 가져옴인 날은 줄이 없다. 체크할 것이 없기 때문이다(가져온 날 이전의 기도일: 다른 경계나 시간대).
 */
internal fun todayNovenaSection(novenas: List<Novena>, prayerDay: LocalDate): TodayNovenaSection? {
    val active = novenas.filter { it.isActive(prayerDay) }
    fun label(novena: Novena) = NovenaCopy.listTitle(novena, sameKindActive = active.count { it.kind == novena.kind } > 1)
    val rows = active.mapNotNull { novena ->
        novena.dayOn(prayerDay)?.takeIf { it > novena.importedThrough }?.let { day ->
            TodayNovenaRow(novena.id, day, label(novena), NovenaCopy.dayLine(novena, day), done = novena.records[day] != null)
        }
    }
    val prompts = active.mapNotNull { missedPrompt(it, prayerDay, heading = label(it)) }
    return if (rows.isEmpty() && prompts.isEmpty()) null else TodayNovenaSection(prayerDay, rows, prompts)
}

/** 섹션. 소유한 화면의 [TodayIntent]를 보내며, 각각 자신이 보여 주는 기도일을 담는다. */
@Composable
internal fun TodayNovenaSectionView(section: TodayNovenaSection, onIntent: (TodayIntent) -> Unit) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        OratioSectionHeader(NovenaCopy.ACTIVE_SECTION)
        section.prompts.forEach { prompt ->
            MissedDaysCard(
                prompt,
                onKeep = { onIntent(TodayIntent.KeepNovena(prompt.novenaId, section.prayerDay)) },
                onContinue = { onIntent(TodayIntent.ContinueNovena(prompt.novenaId, section.prayerDay)) },
            )
        }
        if (section.rows.isNotEmpty()) {
            OratioCard(Modifier.fillMaxWidth()) {
                section.rows.forEach { row ->
                    TodayChecklistItem(
                        label = row.label,
                        checked = row.done,
                        onCheckedChange = { done -> onIntent(TodayIntent.NovenaPrayedChanged(section.prayerDay, row.novenaId, row.day, done)) },
                        detail = row.detail,
                    )
                }
            }
        }
        OratioText(TODAY_NOVENA_NOTE, theme.typography.caption, color = theme.colors.inkMuted)
    }
}

internal const val TODAY_NOVENA_NOTE = "기록과 달력은 기도 탭에서 볼 수 있어요."

@Preview
@Composable
private fun TodayNovenaSectionPreview() = OratioPreview {
    todayNovenaSection(listOf(PreviewOngoing, PreviewNine), PreviewPrayerDay)?.let {
        Column(Modifier.padding(16.dp)) { TodayNovenaSectionView(it, onIntent = {}) }
    }
}

@Preview
@Composable
private fun TodayNovenaSectionMissedDarkPreview() = OratioPreview(darkTheme = true) {
    todayNovenaSection(listOf(PreviewMissed), PreviewPrayerDay)?.let {
        Column(Modifier.padding(16.dp)) { TodayNovenaSectionView(it, onIntent = {}) }
    }
}
