package io.github.sooppark.oratio.feature.novena

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.mvi.CollectEffects
import io.github.sooppark.oratio.app.navigation.NovenaFormMode
import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.NovenaDraft
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioCard
import io.github.sooppark.oratio.core.designsystem.component.OratioChip
import io.github.sooppark.oratio.core.designsystem.component.OratioChipGroup
import io.github.sooppark.oratio.core.designsystem.component.OratioNumberField
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.core.designsystem.component.OratioSection
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

@Composable
internal fun NovenaFormRoute(graph: AppGraph, mode: NovenaFormMode, onBack: () -> Unit, onCreated: (Long) -> Unit) {
    val viewModel = viewModel { NovenaFormViewModel(graph.today, graph.novenas) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Not discarded when the tab is left: the effect waits and is handled when the form is shown on
    // the 기도 tab again (onCreated checks the tab), as the entry's comment says.
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is NovenaFormEffect.Created -> onCreated(effect.novenaId)
            NovenaFormEffect.NavigateBack -> onBack()
        }
    }
    NovenaFormScreen(mode, state, viewModel::onIntent)
}

/**
 * 새 기도 시작 / 진행 중인 기도 가져오기 (design §5-4, review B1): kind, (import) the start date or
 * today's day number, the mystery cycle, an optional memo, then a summary of what will start.
 * Choices survive configuration changes and process death (saveable state).
 */
@Composable
internal fun NovenaFormScreen(mode: NovenaFormMode, context: NovenaFormContext?, onIntent: (NovenaFormIntent) -> Unit) {
    val theme = OratioTheme
    var kind by rememberSaveable { mutableStateOf(NovenaKind.FIFTY_FOUR) }
    // Null until the user picks a cycle: until then the kind's default is shown (NovenaFormInput.cycle).
    var pickedCycle by rememberSaveable { mutableStateOf<MysteryCycle?>(null) }
    val dayField = rememberTextFieldState()
    val monthField = rememberTextFieldState()
    val dateField = rememberTextFieldState()
    val intentionField = rememberTextFieldState()
    val title = if (mode == NovenaFormMode.NEW) NovenaCopy.FORM_NEW_TITLE else NovenaCopy.FORM_IMPORT_TITLE

    OratioScrollingScreen(title = title, onBack = { onIntent(NovenaFormIntent.BackClicked) }, verticalSpacing = theme.spacing.lg) {
        if (context == null) return@OratioScrollingScreen
        val prayerDay = context.snapshot.prayerDay
        if (mode == NovenaFormMode.IMPORT) KeepImportFieldsInStep(dayField, monthField, dateField, kind, prayerDay)

        val input = NovenaFormInput(kind, pickedCycle, dayField.text.toString(), monthField.text.toString(), dateField.text.toString())
        val state = novenaFormUiState(mode, input, context.snapshot, intentionField.text.toString(), context.atCap || context.limitReached)

        Section(NovenaCopy.KIND_SECTION) {
            Choices(state.kinds, selected = kind, label = NovenaCopy::kindName) { kind = it }
            OratioText(NovenaCopy.kindDescription(kind), theme.typography.bodyMedium, color = theme.colors.inkMuted)
        }

        if (mode == NovenaFormMode.IMPORT) {
            Section(NovenaCopy.IMPORT_SECTION, NovenaCopy.IMPORT_HELP) {
                ImportFields(dayField, monthField, dateField, kind)
                state.problem?.let {
                    OratioText(it, theme.typography.bodyMedium, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
        } else {
            state.startNote?.let { OratioText(it, theme.typography.bodyLarge) }
        }

        Section(NovenaCopy.CYCLE_SECTION, NovenaCopy.CYCLE_IS_FIXED) {
            Choices(state.cycles, selected = state.cycle, label = NovenaCopy::cycleName) { pickedCycle = it }
            OratioText(NovenaCopy.cycleDescription(state.cycle), theme.typography.bodyMedium, color = theme.colors.inkMuted)
        }

        Section(NovenaCopy.INTENTION_SECTION, NovenaCopy.INTENTION_PRIVACY) {
            IntentionField(intentionField, minLines = 3)
        }

        state.summary?.let { summary ->
            OratioCard(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                OratioText(
                    summary.datesLine,
                    theme.typography.bodyMedium,
                    Modifier.semantics { contentDescription = summary.spokenDatesLine },
                    color = theme.colors.inkMuted,
                )
                OratioText(
                    summary.todayLine,
                    theme.typography.titleMedium,
                    Modifier.semantics { contentDescription = NovenaCopy.spoken(summary.todayLine) },
                )
            }
        }
        if (state.atCap) {
            OratioText(NovenaCopy.CAP_REACHED, theme.typography.bodyMedium, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        OratioButton(
            state.submitLabel,
            onClick = { state.draft?.let { onIntent(NovenaFormIntent.Submitted(it, prayerDay)) } },
            modifier = Modifier.fillMaxWidth(),
            enabled = state.canSubmit,
        )
    }
}

@Composable
private fun Section(title: String, supporting: String? = null, content: @Composable () -> Unit) {
    OratioSection(title, supporting = supporting, spacing = OratioTheme.spacing.xs) { content() }
}

@Composable
private fun <T> Choices(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    OratioChipGroup {
        options.forEach { option -> OratioChip(label(option), selected = option == selected, onClick = { onSelect(option) }) }
    }
}

/** "시작한 날 [ 7 ]월 [ 3 ]일" and "오늘은 [−] [ 23 ] [+] 일째" — two ways to say the same thing. */
@Composable
private fun ImportFields(dayField: TextFieldState, monthField: TextFieldState, dateField: TextFieldState, kind: NovenaKind) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        FlowRow(
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            OratioText(NovenaCopy.START_DATE_LABEL, theme.typography.bodyLarge, Modifier.clearAndSetSemantics {})
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(theme.spacing.xxs)) {
                OratioNumberField(monthField, NovenaCopy.MONTH_FIELD)
                OratioText("월", theme.typography.bodyLarge, Modifier.clearAndSetSemantics {})
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(theme.spacing.xxs)) {
                OratioNumberField(dateField, NovenaCopy.DATE_FIELD)
                OratioText("일", theme.typography.bodyLarge, Modifier.clearAndSetSemantics {})
            }
        }
        FlowRow(
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            OratioText(NovenaCopy.TODAY_DAY_PREFIX, theme.typography.bodyLarge, Modifier.clearAndSetSemantics {})
            StepButton("−", NovenaCopy.DAY_DOWN) { step(dayField, -1, kind) }
            OratioNumberField(dayField, NovenaCopy.TODAY_DAY_FIELD)
            StepButton("+", NovenaCopy.DAY_UP) { step(dayField, +1, kind) }
            OratioText("일째", theme.typography.bodyLarge, Modifier.clearAndSetSemantics {})
        }
    }
}

/** One day down or up within 2..length; from an empty field, + gives day 2. */
private fun step(field: TextFieldState, by: Int, kind: NovenaKind) {
    val current = field.text.toString().toIntOrNull()
    val next = when {
        current != null -> (current + by).coerceIn(2, kind.length)
        by > 0 -> 2
        else -> return
    }
    field.setTextAndPlaceCursorAtEnd(next.toString())
}

/** A 48dp square button showing [symbol]; screen readers hear only [description]. */
@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    val theme = OratioTheme
    val shape = theme.shapes.small
    Box(
        modifier = Modifier
            .size(theme.spacing.minTouchTarget)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick {
                    onClick()
                    true
                }
            }
            .clickable(role = Role.Button, onClick = onClick)
            .border(1.dp, theme.colors.inkSubtle, shape),
        contentAlignment = Alignment.Center,
    ) {
        OratioText(symbol, theme.typography.titleMedium.copy(textAlign = TextAlign.Center), color = theme.colors.accent)
    }
}

/**
 * Keeps the start date and the day number in step (review B1): a valid day number fills the start
 * fields, a complete start date in range fills the day number. Writes only when the text differs,
 * so the two never chase each other.
 */
@Composable
private fun KeepImportFieldsInStep(
    dayField: TextFieldState,
    monthField: TextFieldState,
    dateField: TextFieldState,
    kind: NovenaKind,
    prayerDay: LocalDate,
) {
    LaunchedEffect(dayField, kind, prayerDay) {
        snapshotFlow { dayField.text.toString() }.collect { day ->
            startFieldsForDay(day, kind, prayerDay)?.let { (month, date) ->
                if (monthField.text.toString() != month) monthField.setTextAndPlaceCursorAtEnd(month)
                if (dateField.text.toString() != date) dateField.setTextAndPlaceCursorAtEnd(date)
            }
        }
    }
    LaunchedEffect(monthField, dateField, kind, prayerDay) {
        combine(snapshotFlow { monthField.text.toString() }, snapshotFlow { dateField.text.toString() }) { month, date -> month to date }
            .collect { (month, date) ->
                dayForStartFields(month, date, kind, prayerDay)?.let { day ->
                    if (dayField.text.toString() != day) dayField.setTextAndPlaceCursorAtEnd(day)
                }
            }
    }
}

@Preview
@Composable
private fun NovenaFormNewPreview() = OratioPreview {
    NovenaFormScreen(NovenaFormMode.NEW, NovenaFormContext(PreviewSnapshot, atCap = false), onIntent = {})
}

@Preview
@Composable
private fun NovenaFormImportPreview() = OratioPreview {
    NovenaFormScreen(NovenaFormMode.IMPORT, NovenaFormContext(PreviewSnapshot, atCap = false), onIntent = {})
}

@Preview
@Composable
private fun NovenaFormAtCapDarkPreview() = OratioPreview(darkTheme = true) {
    NovenaFormScreen(NovenaFormMode.NEW, NovenaFormContext(PreviewSnapshot, atCap = true), onIntent = {})
}
