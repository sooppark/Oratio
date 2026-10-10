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
 * 기록이 없는 날 안내(docs/02 §8-4): 보충하기는 날짜를 그대로 두고, 이어 가기는 오늘부터
 * 다시 시작한다. 답할 때까지 오늘, 목록, 상세 화면에 보인다.
 *
 * @property heading 여러 기도가 나열될 수 있는 곳(오늘, 목록)에서의 기도 이름. 자기 화면에서는 null.
 * @property continueHint 이어 가기가 하는 일, 고를 수 없으면 null.
 */
internal data class MissedPrompt(
    val novenaId: Long,
    val heading: String?,
    val message: String,
    val continueHint: String?,
)

/** [prayerDay]의 [novena]에 대한 안내, 물어볼 것이 없으면 null. */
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
