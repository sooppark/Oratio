package io.github.sooppark.oratio.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.EmptyState
import io.github.sooppark.oratio.core.designsystem.component.LiturgicalDayHeader
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioButtonVariant
import io.github.sooppark.oratio.core.designsystem.component.OratioCard
import io.github.sooppark.oratio.core.designsystem.component.OratioIcon
import io.github.sooppark.oratio.core.designsystem.component.OratioSectionHeader
import io.github.sooppark.oratio.core.designsystem.component.TodayChecklistItem
import io.github.sooppark.oratio.platform.LinkTarget
import io.github.sooppark.oratio.platform.OfficialLink
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** The 오늘 tab: its ViewModel lives as long as the tab's root entry (the whole session). */
@Composable
internal fun TodayRoute(graph: AppGraph, onOpenMe: () -> Unit) {
    val viewModel = viewModel { TodayViewModel(graph.today, graph.settings, graph.prayerRecords, graph.officialLinks, graph.novenas) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    TodayScreen(
        state = state,
        actions = TodayActions(
            onCheckedChange = viewModel::setCompleted,
            onOpenOfficial = viewModel::openOfficial,
            onDismissLinkFailure = viewModel::dismissLinkFailure,
            onOpenMe = onOpenMe,
            novenas = TodayNovenaActions(
                onPrayedChange = viewModel::setNovenaPrayed,
                onContinue = viewModel::continueNovena,
                onKeep = viewModel::keepNovena,
            ),
        ),
    )
}

/** What the 오늘 screen can do. */
internal class TodayActions(
    /** (shown prayer day, item, done) — the day comes from the list on screen. */
    val onCheckedChange: (LocalDate, ChecklistItem, Boolean) -> Unit,
    val onOpenOfficial: (OfficialLink, LinkTarget) -> Unit,
    val onDismissLinkFailure: () -> Unit,
    val onOpenMe: () -> Unit,
    /** 진행 중인 54일·9일기도 (F3). */
    val novenas: TodayNovenaActions,
)

/**
 * F1 오늘 (docs/02 §8-2): date line → liturgical day header → devotion month → the prayer day's
 * checklist → 진행 중인 54일·9일기도 (F3) → 매일미사·성경 shortcuts.
 *
 * A plain scrolling Column, not a lazy list: the screen is short, and lazy lists make iOS
 * VoiceOver read too much (CMP-10735). No top bar: the date line opens the screen, so the screen
 * pads the status bar itself; the tab bar below owns the bottom inset.
 *
 * @param state null while loading (a few milliseconds): only the paper is drawn.
 */
@Composable
internal fun TodayScreen(state: TodayUiState?, actions: TodayActions, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(theme.colors.paper)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = theme.spacing.screenHorizontal)
            .padding(top = theme.spacing.lg, bottom = theme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(theme.spacing.xl),
    ) {
        if (state == null) return@Column
        DayHeader(state)
        state.devotion?.let { DevotionCard(it) }
        ChecklistSection(state.checklist, actions)
        state.novenas?.let { TodayNovenaSectionView(it, actions.novenas) }
        ShortcutsSection(state.linkFailure, actions)
    }
}

@Composable
private fun DayHeader(state: TodayUiState) {
    val theme = OratioTheme
    val header = state.header
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        OratioText(state.dateLabel, theme.typography.label, color = theme.colors.inkMuted)
        // One heading node; screen readers say e.g. "연중 시기, 녹색, 연중 제26주간 토요일".
        LiturgicalDayHeader(
            seasonLabel = header.seasonLabel,
            colorLabel = header.colorLabel,
            colorAccent = header.colorAccent,
            dayLabel = header.dayLabel,
            celebration = header.celebration,
            rankLabel = header.rankLabel,
            emphasis = header.emphasis,
            // The devotion month has its own card.
            devotionNote = null,
        )
        if (header.notes.isNotEmpty() || header.cycles != null) {
            Column(verticalArrangement = Arrangement.spacedBy(theme.spacing.xxs)) {
                header.notes.forEach { OratioText(it, theme.typography.bodyMedium, color = theme.colors.inkMuted) }
                header.cycles?.let { OratioText(it, theme.typography.caption, color = theme.colors.inkMuted) }
            }
        }
    }
}

/** The devotion month, as words only (docs/03 §3-4). Read as one phrase. */
@Composable
private fun DevotionCard(text: String) {
    val theme = OratioTheme
    OratioCard(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        OratioText("이달의 성월", theme.typography.caption, color = theme.colors.inkMuted)
        OratioText(text, theme.typography.bodyLarge)
    }
}

@Composable
private fun ChecklistSection(checklist: TodayChecklist, actions: TodayActions) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        OratioSectionHeader(checklist.title, supporting = checklist.note)
        if (checklist.rows.isEmpty()) {
            EmptyState(
                title = "매일 바칠 기도를 골라 볼까요?",
                message = "나 탭에서 삼종기도나 묵주기도를 켜면 이곳에서 하루하루 체크할 수 있어요.",
                action = {
                    OratioButton("기도 고르기", onClick = actions.onOpenMe, variant = OratioButtonVariant.Secondary)
                },
            )
        } else {
            OratioCard(Modifier.fillMaxWidth()) {
                checklist.rows.forEach { row ->
                    TodayChecklistItem(
                        label = row.label,
                        checked = row.done,
                        onCheckedChange = { done -> actions.onCheckedChange(checklist.prayerDay, row.item, done) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutsSection(failure: OfficialLink?, actions: TodayActions) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        OratioSectionHeader("바로가기", supporting = "공식 앱이 있으면 앱으로, 없으면 웹으로 열립니다")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
            OfficialLink.entries.forEach { link ->
                OratioButton(
                    text = link.label,
                    onClick = { actions.onOpenOfficial(link, LinkTarget.AUTO) },
                    modifier = Modifier.weight(1f),
                    variant = OratioButtonVariant.Secondary,
                    trailingIcon = OratioIcon.OpenExternal,
                    onClickLabel = "공식 앱이나 웹에서 열기",
                )
            }
        }
        failure?.let { LinkFailureCard(it, actions) }
    }
}

/** Shown instead of an error screen when nothing could be opened (docs/02 §8-2). Announced when it appears. */
@Composable
private fun LinkFailureCard(link: OfficialLink, actions: TodayActions) {
    val theme = OratioTheme
    OratioCard(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        OratioText(link.failureTitle, theme.typography.titleMedium)
        OratioText(
            "웹에서 열거나, 스토어에서 공식 앱을 받아 볼 수 있어요.",
            theme.typography.bodyMedium,
            color = theme.colors.inkMuted,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = theme.spacing.xxs),
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        ) {
            OratioButton("웹에서 열기", onClick = { actions.onOpenOfficial(link, LinkTarget.WEB) }, variant = OratioButtonVariant.Secondary)
            OratioButton("스토어에서 받기", onClick = { actions.onOpenOfficial(link, LinkTarget.STORE) }, variant = OratioButtonVariant.Secondary)
            OratioButton("닫기", onClick = actions.onDismissLinkFailure, variant = OratioButtonVariant.Text)
        }
    }
}

/** Button name of an official link. */
internal val OfficialLink.label: String
    get() = when (this) {
        OfficialLink.DAILY_MISSAL -> "매일미사"
        OfficialLink.BIBLE -> "성경"
    }

/** Title of the failure card (the object particle depends on the name: 매일미사를 · 성경을). */
internal val OfficialLink.failureTitle: String
    get() = when (this) {
        OfficialLink.DAILY_MISSAL -> "매일미사를 열지 못했어요"
        OfficialLink.BIBLE -> "성경을 열지 못했어요"
    }

private val previewActions = TodayActions(
    onCheckedChange = { _, _, _ -> },
    onOpenOfficial = { _, _ -> },
    onDismissLinkFailure = {},
    onOpenMe = {},
    novenas = TodayNovenaActions(onPrayedChange = { _, _, _, _ -> }, onContinue = { _, _ -> }, onKeep = { _, _ -> }),
)

/** What TodayViewModel shows on [date] after the prayer-day boundary, from the real liturgical engine. */
private fun previewState(date: LocalDate, done: Set<ChecklistItem> = emptySet()): TodayUiState =
    buildTodayUiState(TodaySnapshot(date, date, TimeZone.UTC, AppSettings.DEFAULT_PRAYER_DAY_BOUNDARY), AppSettings(), done)

@Preview
@Composable
private fun TodayScreenPreview() = OratioPreview {
    TodayScreen(previewState(LocalDate(2026, 10, 3), done = setOf(ChecklistItem.ANGELUS)), previewActions)
}

@Preview
@Composable
private fun TodayScreenSolemnityDarkPreview() = OratioPreview(accent = OratioAccent.Gold, darkTheme = true) {
    TodayScreen(previewState(LocalDate(2026, 12, 25)), previewActions)
}

@Preview(fontScale = 2f)
@Composable
private fun TodayScreenLargeFontPreview() = OratioPreview {
    TodayScreen(previewState(LocalDate(2026, 10, 3), done = ChecklistItem.entries.toSet()), previewActions)
}
