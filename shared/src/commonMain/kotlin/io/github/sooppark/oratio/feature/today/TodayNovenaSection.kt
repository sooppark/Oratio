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
 * 오늘's "진행 중인 기도" (F3, design §5-2): today's day of every active novena as a checklist row,
 * and the 기록이 없는 날 prompts — above the rows, so they are answered before today is ticked
 * (review S1). Ticking a novena day never ticks 묵주기도 (provisional P13), and the memo is not
 * shown here (P15).
 *
 * @property prayerDay the prayer day of the rows (the same as the checklist's).
 */
internal data class TodayNovenaSection(
    val prayerDay: LocalDate,
    val rows: List<TodayNovenaRow>,
    val prompts: List<MissedPrompt>,
)

/** "54일기도" (or "54일기도 · 7월 3일 시작" when two share a kind) over "12일째 · 청원 · 고통의 신비". */
internal data class TodayNovenaRow(val novenaId: Long, val day: Int, val label: String, val detail: String, val done: Boolean)

/**
 * The section for [prayerDay], or null when no active novena has a day or a prompt then. Rows keep the stored order (start date, id).
 * A day already 가져옴 has no row — there is nothing to tick (a prayer day before the import day: another boundary or time zone).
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

/** What the section can do; every call carries the prayer day shown on screen. */
internal class TodayNovenaActions(
    val onPrayedChange: (prayerDay: LocalDate, novenaId: Long, day: Int, done: Boolean) -> Unit,
    val onContinue: (novenaId: Long, prayerDay: LocalDate) -> Unit,
    val onKeep: (novenaId: Long, prayerDay: LocalDate) -> Unit,
)

@Composable
internal fun TodayNovenaSectionView(section: TodayNovenaSection, actions: TodayNovenaActions) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        OratioSectionHeader(NovenaCopy.ACTIVE_SECTION)
        section.prompts.forEach { prompt ->
            MissedDaysCard(
                prompt,
                onKeep = { actions.onKeep(prompt.novenaId, section.prayerDay) },
                onContinue = { actions.onContinue(prompt.novenaId, section.prayerDay) },
            )
        }
        if (section.rows.isNotEmpty()) {
            OratioCard(Modifier.fillMaxWidth()) {
                section.rows.forEach { row ->
                    TodayChecklistItem(
                        label = row.label,
                        checked = row.done,
                        onCheckedChange = { done -> actions.onPrayedChange(section.prayerDay, row.novenaId, row.day, done) },
                        detail = row.detail,
                    )
                }
            }
        }
        OratioText(TODAY_NOVENA_NOTE, theme.typography.caption, color = theme.colors.inkMuted)
    }
}

internal const val TODAY_NOVENA_NOTE = "기록과 달력은 기도 탭에서 볼 수 있어요."

private val previewNovenaActions = TodayNovenaActions(onPrayedChange = { _, _, _, _ -> }, onContinue = { _, _ -> }, onKeep = { _, _ -> })

@Preview
@Composable
private fun TodayNovenaSectionPreview() = OratioPreview {
    todayNovenaSection(listOf(PreviewOngoing, PreviewNine), PreviewPrayerDay)?.let {
        Column(Modifier.padding(16.dp)) { TodayNovenaSectionView(it, previewNovenaActions) }
    }
}

@Preview
@Composable
private fun TodayNovenaSectionMissedDarkPreview() = OratioPreview(darkTheme = true) {
    todayNovenaSection(listOf(PreviewMissed), PreviewPrayerDay)?.let {
        Column(Modifier.padding(16.dp)) { TodayNovenaSectionView(it, previewNovenaActions) }
    }
}
