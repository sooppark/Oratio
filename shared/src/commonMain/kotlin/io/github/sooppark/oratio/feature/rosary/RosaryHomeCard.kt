package io.github.sooppark.oratio.feature.rosary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.mvi.CollectEffects
import io.github.sooppark.oratio.app.mvi.DiscardPendingEffectsOnLeave
import io.github.sooppark.oratio.app.navigation.RosaryKey
import io.github.sooppark.oratio.app.navigation.TabNavigator
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioFeatureCard
import io.github.sooppark.oratio.core.designsystem.component.OratioIcon
import io.github.sooppark.oratio.core.designsystem.component.OratioIconImage

/**
 * F2's card on the 기도 home, connected to its ViewModel: the day's set, the rosary in progress
 * (이어서 바치기 goes straight to the praying screen, with the start screen behind it), or the
 * rosary already prayed today.
 */
@Composable
internal fun RosaryHomeRoute(graph: AppGraph, navigator: TabNavigator) {
    val viewModel = viewModel { RosaryHomeViewModel(graph.today, graph.rosary, graph.prayerRecords) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The praying screen opens only while the user stays on the 기도 tab (see openRosaryAndPray): an
    // effect that arrives after a tab switch is dropped, not played when the user comes back.
    DiscardPendingEffectsOnLeave(viewModel)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RosaryHomeEffect.OpenStart -> navigator.push(RosaryKey())
            RosaryHomeEffect.OpenPraying -> navigator.openRosaryAndPray()
        }
    }
    RosaryHomeCard(state, viewModel::onIntent)
}

/**
 * The card for [state] (null while loading: the start label and no status). Part of the 기도 home
 * but owned by this feature, so it sends its own [RosaryHomeIntent].
 */
@Composable
internal fun RosaryHomeCard(state: RosaryHomeUiState?, onIntent: (RosaryHomeIntent) -> Unit) {
    OratioFeatureCard(
        title = RosaryCopy.TITLE,
        description = RosaryCopy.HOME_DESCRIPTION,
        actionLabel = state?.actionLabel ?: RosaryCopy.HOME_START,
        onAction = { onIntent(RosaryHomeIntent.ActionClicked) },
        status = { state?.let { RosaryHomeStatus(it) } },
    )
}

@Composable
private fun RosaryHomeStatus(state: RosaryHomeUiState) {
    val theme = OratioTheme
    state.lines.forEachIndexed { index, line ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.prayed && index == 0) OratioIconImage(OratioIcon.Check, contentDescription = null, tint = theme.colors.accent, size = 20.dp)
            OratioText(
                text = line.text,
                style = if (index == 0) theme.typography.bodyLarge else theme.typography.bodyMedium,
                modifier = Modifier.clearAndSetSemantics { contentDescription = line.spoken },
                color = if (index == 0) theme.colors.ink else theme.colors.inkMuted,
            )
        }
    }
}

@Preview
@Composable
private fun RosaryHomeCardStartPreview() = OratioPreview {
    RosaryHomeCard(previewHomeState(), onIntent = {})
}

@Preview
@Composable
private fun RosaryHomeCardResumePreview() = OratioPreview {
    RosaryHomeCard(previewHomeState(progress = PreviewOldProgress), onIntent = {})
}

@Preview
@Composable
private fun RosaryHomeCardPrayedDarkPreview() = OratioPreview(darkTheme = true) {
    RosaryHomeCard(previewHomeState(prayedToday = true), onIntent = {})
}
