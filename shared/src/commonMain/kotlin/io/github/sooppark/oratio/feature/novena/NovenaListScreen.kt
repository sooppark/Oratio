package io.github.sooppark.oratio.feature.novena

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.mvi.CollectEffects
import io.github.sooppark.oratio.app.DebugControls
import io.github.sooppark.oratio.app.navigation.NovenaFormMode
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.EmptyState
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioButtonVariant
import io.github.sooppark.oratio.core.designsystem.component.OratioCard
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.core.designsystem.component.OratioSectionHeader
import kotlinx.datetime.LocalDate

@Composable
internal fun NovenaListRoute(
    graph: AppGraph,
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    onStart: (NovenaFormMode) -> Unit,
) {
    val viewModel = viewModel { NovenaListViewModel(graph.today, graph.novenas) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is NovenaListEffect.OpenDetail -> onOpen(effect.novenaId)
            is NovenaListEffect.OpenForm -> onStart(effect.mode)
            NovenaListEffect.NavigateBack -> onBack()
        }
    }
    NovenaListScreen(state, viewModel::onIntent, debug = graph.debug)
}

/**
 * 54일·9일기도 (design §5-3): the active novenas with where each stands today, the two ways to
 * start, the cap, and the past novenas. Debug builds add the app-date buttons at the end.
 */
@Composable
internal fun NovenaListScreen(state: NovenaListUiState?, onIntent: (NovenaListIntent) -> Unit, debug: DebugControls?) {
    val theme = OratioTheme
    OratioScrollingScreen(title = NovenaCopy.LIST_TITLE, onBack = { onIntent(NovenaListIntent.BackClicked) }, verticalSpacing = theme.spacing.lg) {
        if (state == null) return@OratioScrollingScreen
        if (state.isEmpty) {
            EmptyState(NovenaCopy.EMPTY_TITLE, NovenaCopy.EMPTY_MESSAGE)
            StartButtons(enabled = true, onIntent)
        } else {
            if (state.active.isNotEmpty()) {
                OratioSectionHeader(NovenaCopy.ACTIVE_SECTION)
                state.active.forEach { item ->
                    ActiveCard(
                        item = item,
                        onOpen = { onIntent(NovenaListIntent.NovenaClicked(item.id)) },
                        onKeep = { onIntent(NovenaListIntent.KeepMissedClicked(item.id, state.prayerDay)) },
                        onContinue = { onIntent(NovenaListIntent.ContinueMissedClicked(item.id, state.prayerDay)) },
                    )
                }
            }
            if (!state.canStart) OratioText(NovenaCopy.CAP_NOTE, theme.typography.bodyMedium, color = theme.colors.inkMuted)
            StartButtons(enabled = state.canStart, onIntent)
            if (state.past.isNotEmpty()) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
                    OratioSectionHeader(NovenaCopy.PAST_SECTION)
                    state.past.forEach { PastRow(it, onOpen = { onIntent(NovenaListIntent.NovenaClicked(it.id)) }) }
                }
            }
        }
        debug?.let { NovenaDebugSection(it, state.prayerDay) }
    }
}

@Composable
private fun ActiveCard(item: NovenaListItem, onOpen: () -> Unit, onKeep: () -> Unit, onContinue: () -> Unit) {
    val theme = OratioTheme
    OratioCard(Modifier.fillMaxWidth()) {
        OratioText(item.title, theme.typography.titleMedium, Modifier.semantics { heading(); contentDescription = NovenaCopy.spoken(item.title) })
        OratioText(item.todayLine, theme.typography.bodyLarge, Modifier.semantics { contentDescription = NovenaCopy.spoken(item.todayLine) })
        OratioText(
            item.datesLine,
            theme.typography.bodyMedium,
            Modifier.semantics { contentDescription = item.spokenDatesLine },
            color = theme.colors.inkMuted,
        )
        OratioText(item.progressLine, theme.typography.bodyMedium, color = theme.colors.inkMuted)
        // UI text, not prayer text: two lines here, the whole memo on the detail screen.
        item.intentionPreview?.let {
            OratioText(it, theme.typography.bodyMedium, color = theme.colors.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        item.prompt?.let { MissedDaysCard(it, onKeep = onKeep, onContinue = onContinue, modifier = Modifier.padding(vertical = theme.spacing.xxs)) }
        OratioButton(NovenaCopy.OPEN, onClick = onOpen, modifier = Modifier.fillMaxWidth(), variant = OratioButtonVariant.Secondary)
    }
}

@Composable
private fun StartButtons(enabled: Boolean, onIntent: (NovenaListIntent) -> Unit) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
        OratioButton(NovenaCopy.START_NEW, onClick = { onIntent(NovenaListIntent.StartClicked(NovenaFormMode.NEW)) }, modifier = Modifier.fillMaxWidth(), enabled = enabled)
        OratioButton(
            NovenaCopy.IMPORT,
            onClick = { onIntent(NovenaListIntent.StartClicked(NovenaFormMode.IMPORT)) },
            modifier = Modifier.fillMaxWidth(),
            variant = OratioButtonVariant.Secondary,
            enabled = enabled,
        )
    }
}

/** One past novena: a single button read as its spoken line. */
@Composable
private fun PastRow(item: NovenaPastItem, onOpen: () -> Unit) {
    val theme = OratioTheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = theme.spacing.minTouchTarget)
            .clearAndSetSemantics {
                contentDescription = item.spokenText
                role = Role.Button
                onClick(label = NovenaCopy.OPEN) {
                    onOpen()
                    true
                }
            }
            .clickable(onClickLabel = NovenaCopy.OPEN, role = Role.Button, onClick = onOpen)
            .padding(vertical = theme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        OratioText(item.text, theme.typography.bodyMedium, Modifier.weight(1f))
        OratioText(NovenaCopy.VIEW, theme.typography.label, color = theme.colors.accent)
    }
}

@Composable
private fun ListPreviewBody(state: NovenaListUiState?) {
    NovenaListScreen(state, onIntent = {}, debug = null)
}

@Preview
@Composable
private fun NovenaListEmptyPreview() = OratioPreview { ListPreviewBody(PreviewNovenaListEmpty) }

@Preview
@Composable
private fun NovenaListContentPreview() = OratioPreview { ListPreviewBody(PreviewNovenaList) }

@Preview
@Composable
private fun NovenaListAtCapDarkPreview() = OratioPreview(darkTheme = true) { ListPreviewBody(PreviewNovenaListAtCap) }
