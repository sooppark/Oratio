package io.github.sooppark.oratio.feature.novena

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioButtonVariant
import io.github.sooppark.oratio.core.designsystem.component.OratioCard
import kotlinx.datetime.LocalDate

/**
 * The 기록이 없는 날 prompt (docs/02 §8-4): 보충하기 keeps the dates, 이어 가기 starts the run again
 * today. Shown on 오늘, in the list and on the detail screen until answered.
 *
 * @property heading the novena's name where several can be listed (오늘, list); null on its own screen.
 * @property continueHint what 이어 가기 does, or null when it cannot be chosen.
 */
internal data class MissedPrompt(
    val novenaId: Long,
    val heading: String?,
    val message: String,
    val continueHint: String?,
)

/** The prompt for [novena] on [prayerDay], or null when there is nothing to ask. */
internal fun missedPrompt(novena: Novena, prayerDay: LocalDate, heading: String? = null): MissedPrompt? {
    val run = novena.missedRun(prayerDay) ?: return null
    val todayTicked = novena.dayOn(prayerDay)?.let { novena.records[it]?.kind == RecordKind.ON_DAY } == true
    return MissedPrompt(
        novenaId = novena.id,
        heading = heading,
        message = NovenaCopy.missedMessage(run, novena, prayerDay),
        continueHint = if (run.canContinue) NovenaCopy.continueHint(run, novena, todayTicked) else null,
    )
}

@Composable
internal fun MissedDaysCard(prompt: MissedPrompt, onKeep: () -> Unit, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    OratioCard(modifier.fillMaxWidth()) {
        prompt.heading?.let { heading ->
            OratioText(
                heading,
                theme.typography.label,
                Modifier.semantics { contentDescription = NovenaCopy.spoken(heading) },
                color = theme.colors.inkMuted,
            )
        }
        OratioText(prompt.message, theme.typography.titleMedium, Modifier.semantics { heading() })
        OratioText(NovenaCopy.MISSED_INVITATION, theme.typography.bodyMedium, color = theme.colors.inkMuted)
        Choice(NovenaCopy.KEEP, NovenaCopy.KEEP_HINT, onKeep)
        if (prompt.continueHint != null) {
            Choice(NovenaCopy.CONTINUE, prompt.continueHint, onContinue)
        } else {
            OratioText(NovenaCopy.CONTINUE_BLOCKED, theme.typography.bodyMedium, color = theme.colors.inkMuted)
        }
    }
}

@Composable
private fun Choice(label: String, hint: String, onClick: () -> Unit) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth().padding(top = theme.spacing.xxs), verticalArrangement = Arrangement.spacedBy(theme.spacing.xxs)) {
        OratioButton(label, onClick = onClick, modifier = Modifier.fillMaxWidth(), variant = OratioButtonVariant.Secondary)
        OratioText(hint, theme.typography.bodyMedium, color = theme.colors.inkMuted)
    }
}

@Preview
@Composable
private fun MissedDaysCardPreview() = OratioPreview {
    missedPrompt(PreviewMissed, PreviewPrayerDay)?.let { MissedDaysCard(it, onKeep = {}, onContinue = {}) }
}

@Preview
@Composable
private fun MissedDaysCardHeadingDarkPreview() = OratioPreview(darkTheme = true) {
    missedPrompt(PreviewMissed, PreviewPrayerDay, heading = "54일기도 · 7월 3일 시작")?.let { MissedDaysCard(it, onKeep = {}, onContinue = {}) }
}
