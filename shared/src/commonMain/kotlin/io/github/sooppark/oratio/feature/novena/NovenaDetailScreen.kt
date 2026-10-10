package io.github.sooppark.oratio.feature.novena

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.MonthCalendar
import io.github.sooppark.oratio.core.designsystem.component.NovenaCell
import io.github.sooppark.oratio.core.designsystem.component.NovenaCellAction
import io.github.sooppark.oratio.core.designsystem.component.NovenaCellSection
import io.github.sooppark.oratio.core.designsystem.component.NovenaLegend
import io.github.sooppark.oratio.core.designsystem.component.NovenaMarkBadge
import io.github.sooppark.oratio.core.designsystem.component.NovenaProgress
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioButtonVariant
import io.github.sooppark.oratio.core.designsystem.component.OratioCard
import io.github.sooppark.oratio.core.designsystem.component.OratioChip
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.core.designsystem.component.OratioSectionHeader
import io.github.sooppark.oratio.core.designsystem.component.TodayChecklistItem
import kotlinx.datetime.LocalDate

@Composable
internal fun NovenaDetailRoute(
    graph: AppGraph,
    novenaId: Long,
    onBack: () -> Unit,
    onOpenRosary: (RosaryMystery) -> Unit,
    onEditIntention: () -> Unit,
    onGone: () -> Unit,
) {
    val viewModel = viewModel { NovenaDetailViewModel(graph.today, graph.novenas, novenaId) }
    val content by viewModel.content.collectAsStateWithLifecycle()
    LaunchedEffect(content) { if (content == NovenaDetailContent.Gone) onGone() }
    val shown = content as? NovenaDetailContent.Shown
    NovenaDetailScreen(
        novena = shown?.novena,
        state = shown?.state,
        onBack = onBack,
        actions = NovenaDetailActions(
            onSetDone = viewModel::setDone,
            onDayAction = { day, action, prayerDay ->
                val kind = action.kind.recordKind
                if (kind == null) viewModel.clear(day) else viewModel.mark(day, kind, prayerDay)
            },
            onKeep = viewModel::keepMissed,
            onContinue = viewModel::continueMissed,
            onOpenRosary = onOpenRosary,
            onEditIntention = onEditIntention,
            onArchive = viewModel::archive,
            onDelete = viewModel::delete,
        ),
    )
}

/** What the detail screen can do. Every prayer day passed is the one shown on screen. */
internal class NovenaDetailActions(
    val onSetDone: (day: Int, done: Boolean, prayerDay: LocalDate) -> Unit,
    val onDayAction: (day: Int, action: DayAction, prayerDay: LocalDate) -> Unit,
    val onKeep: (LocalDate) -> Unit,
    val onContinue: (LocalDate) -> Unit,
    val onOpenRosary: (RosaryMystery) -> Unit,
    val onEditIntention: () -> Unit,
    val onArchive: () -> Unit,
    val onDelete: () -> Unit,
)

private enum class DetailView { GRID, CALENDAR }

private enum class Confirm { NONE, ARCHIVE, DELETE }

/**
 * One novena (design §5-5): today card → 기록이 없는 날 prompt → dates and counts → 54칸 or 달력
 * (every month stacked, review S4) with the legend → the selected day's panel → 일정 기록 →
 * 지향 메모 → 보관하기 / 삭제하기 with an inline confirmation (no dialog: CMP-9333).
 */
@Composable
internal fun NovenaDetailScreen(novena: Novena?, state: NovenaDetailUiState?, onBack: () -> Unit, actions: NovenaDetailActions) {
    val theme = OratioTheme
    var view by rememberSaveable { mutableStateOf(DetailView.GRID) }
    var selectedDay by rememberSaveable { mutableStateOf<Int?>(null) }
    var confirm by rememberSaveable { mutableStateOf(Confirm.NONE) }
    OratioScrollingScreen(title = state?.title ?: NovenaCopy.LIST_TITLE, onBack = onBack, verticalSpacing = theme.spacing.lg) {
        if (novena == null || state == null) return@OratioScrollingScreen
        val prayerDay = state.prayerDay

        TodayCardView(state.today, prayerDay, actions)
        state.prompt?.let { MissedDaysCard(it, onKeep = { actions.onKeep(prayerDay) }, onContinue = { actions.onContinue(prayerDay) }) }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xxs)) {
            OratioText(state.datesLine, theme.typography.bodyMedium, Modifier.semantics { contentDescription = state.spokenDatesLine })
            OratioText(
                state.countsLine,
                theme.typography.bodyMedium,
                Modifier.semantics { contentDescription = NovenaCopy.spoken(state.countsLine) },
                color = theme.colors.inkMuted,
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        ) {
            OratioChip(state.gridLabel, selected = view == DetailView.GRID, onClick = { view = DetailView.GRID }, role = Role.Tab)
            OratioChip(NovenaCopy.CALENDAR_VIEW, selected = view == DetailView.CALENDAR, onClick = { view = DetailView.CALENDAR }, role = Role.Tab)
        }
        val select: (Int) -> Unit = { day -> selectedDay = if (selectedDay == day) null else day }
        if (view == DetailView.GRID) {
            NovenaProgress(
                sections = state.sections.map { section -> section.toComponent(prayerDay, actions) },
                selectedDay = selectedDay,
                onDayClick = select,
            )
        } else {
            // The same day actions as the grid's cells, for screen readers (docs/03 §6-6).
            val actionsByDay = state.sections.flatMap { it.cells }.associate { cell -> cell.day to cell.actions }
            state.months.forEach { month ->
                MonthCalendar(
                    month,
                    selectedKey = selectedDay,
                    onSelect = select,
                    actions = { day -> actionsByDay[day].orEmpty().map { it.toComponent(day, prayerDay, actions) } },
                )
            }
        }
        NovenaLegend(NovenaCopy.legend)

        selectedDay?.takeIf { it in 1..novena.length }?.let { day -> DayPanelView(dayPanel(novena, day, prayerDay), prayerDay, actions) }

        if (state.history.isNotEmpty()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
                OratioSectionHeader(NovenaCopy.HISTORY_SECTION)
                state.history.forEach { line ->
                    OratioText(line.text, theme.typography.bodyMedium, Modifier.semantics { contentDescription = line.spokenText })
                }
            }
        }

        IntentionSection(state.intention, archived = state.archived, onEdit = actions.onEditIntention)
        ManageSection(state.archived, confirm, onConfirm = { confirm = it }, actions = actions)
    }
}

private fun DaySection.toComponent(prayerDay: LocalDate, actions: NovenaDetailActions) = NovenaCellSection(
    title = title,
    supporting = supporting,
    spokenTitle = spokenTitle,
    cells = cells.map { cell ->
        NovenaCell(
            day = cell.day,
            dayLabel = cell.day.toString(),
            markLabel = cell.markLabel,
            spokenLabel = cell.spokenLabel,
            mark = cell.mark,
            actions = cell.actions.map { it.toComponent(cell.day, prayerDay, actions) },
        )
    },
)

private fun DayAction.toComponent(day: Int, prayerDay: LocalDate, actions: NovenaDetailActions) =
    NovenaCellAction(label) { actions.onDayAction(day, this, prayerDay) }

@Composable
private fun TodayCardView(card: TodayCard, prayerDay: LocalDate, actions: NovenaDetailActions) {
    val theme = OratioTheme
    OratioCard(Modifier.fillMaxWidth()) {
        OratioText(card.heading, theme.typography.label, Modifier.semantics { contentDescription = card.spokenHeading }, color = theme.colors.inkMuted)
        card.title?.let { title ->
            OratioText(title, theme.typography.titleLarge, Modifier.semantics { heading(); contentDescription = NovenaCopy.spoken(title) })
        }
        card.mystery?.let { OratioText(it, theme.typography.bodyLarge) }
        card.guide?.let { OratioText(it, theme.typography.bodyMedium, color = theme.colors.inkMuted) }
        if (card.day != null && card.checkLabel != null) {
            TodayChecklistItem(
                label = card.checkLabel,
                checked = card.done,
                onCheckedChange = { done -> actions.onSetDone(card.day, done, prayerDay) },
            )
        }
        card.message?.let { OratioText(it, theme.typography.bodyMedium, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        card.rosary?.let { mystery ->
            OratioButton(
                NovenaCopy.rosaryLabel(mystery),
                onClick = { actions.onOpenRosary(mystery) },
                modifier = Modifier.fillMaxWidth(),
                variant = OratioButtonVariant.Secondary,
            )
            OratioText(NovenaCopy.ROSARY_HINT, theme.typography.bodyMedium, color = theme.colors.inkMuted)
        }
    }
}

/** The selected day. Scrolled into view when a cell is chosen (review N3); its status line is announced when it changes. */
@Composable
private fun DayPanelView(panel: DayPanel, prayerDay: LocalDate, actions: NovenaDetailActions) {
    val theme = OratioTheme
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(panel.day) { requester.bringIntoView() }
    OratioCard(Modifier.fillMaxWidth().bringIntoViewRequester(requester)) {
        OratioText(panel.heading, theme.typography.titleMedium, Modifier.semantics { heading(); contentDescription = panel.spokenHeading })
        panel.detail?.let { detail ->
            OratioText(
                detail,
                theme.typography.bodyMedium,
                Modifier.semantics { contentDescription = NovenaCopy.spoken(detail) },
                color = theme.colors.inkMuted,
            )
        }
        NovenaMarkBadge(panel.mark, panel.markLabel)
        panel.statusLine?.let { OratioText(it, theme.typography.bodyMedium, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        panel.actions.forEach { action ->
            OratioButton(
                action.label,
                onClick = { actions.onDayAction(panel.day, action, prayerDay) },
                modifier = Modifier.fillMaxWidth(),
                variant = OratioButtonVariant.Secondary,
            )
            action.hint?.let { OratioText(it, theme.typography.bodyMedium, color = theme.colors.inkMuted) }
        }
        panel.rosary?.let { mystery ->
            OratioButton(
                NovenaCopy.rosaryLabel(mystery),
                onClick = { actions.onOpenRosary(mystery) },
                modifier = Modifier.fillMaxWidth(),
                variant = OratioButtonVariant.Text,
            )
        }
    }
}

@Composable
private fun IntentionSection(intention: String?, archived: Boolean, onEdit: () -> Unit) {
    // An archived novena takes no memo, so the hint inviting one is not shown either.
    if (archived && intention == null) return
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
        OratioSectionHeader(NovenaCopy.INTENTION_HEADING)
        OratioText(intention ?: NovenaCopy.NO_MEMO, theme.typography.bodyLarge, color = if (intention == null) theme.colors.inkMuted else theme.colors.ink)
        if (!archived) {
            OratioButton(
                if (intention == null) NovenaCopy.WRITE_MEMO else NovenaCopy.EDIT_MEMO,
                onClick = onEdit,
                variant = OratioButtonVariant.Secondary,
            )
        }
    }
}

@Composable
private fun ManageSection(archived: Boolean, confirm: Confirm, onConfirm: (Confirm) -> Unit, actions: NovenaDetailActions) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
            if (!archived) OratioButton(NovenaCopy.ARCHIVE, onClick = { onConfirm(Confirm.ARCHIVE) }, variant = OratioButtonVariant.Text)
            OratioButton(NovenaCopy.DELETE, onClick = { onConfirm(Confirm.DELETE) }, variant = OratioButtonVariant.Text)
        }
        val question = when (confirm) {
            Confirm.ARCHIVE -> NovenaCopy.ARCHIVE_CONFIRM
            Confirm.DELETE -> NovenaCopy.DELETE_CONFIRM
            Confirm.NONE -> null
        }
        if (question != null) {
            OratioCard(Modifier.fillMaxWidth()) {
                OratioText(question, theme.typography.bodyLarge, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
                    OratioButton(
                        if (confirm == Confirm.ARCHIVE) NovenaCopy.ARCHIVE else NovenaCopy.DELETE,
                        onClick = {
                            if (confirm == Confirm.ARCHIVE) actions.onArchive() else actions.onDelete()
                            onConfirm(Confirm.NONE)
                        },
                    )
                    OratioButton(NovenaCopy.CANCEL, onClick = { onConfirm(Confirm.NONE) }, variant = OratioButtonVariant.Secondary)
                }
            }
        }
    }
}

@Composable
private fun DetailPreviewBody(novena: Novena) {
    NovenaDetailScreen(novena, previewDetailState(novena), onBack = {}, actions = PreviewDetailActions)
}

@Preview
@Composable
private fun NovenaDetailOngoingPreview() = OratioPreview { DetailPreviewBody(PreviewOngoing) }

@Preview
@Composable
private fun NovenaDetailMissedPreview() = OratioPreview { DetailPreviewBody(PreviewMissed) }

@Preview
@Composable
private fun NovenaDetailImportedShiftedPreview() = OratioPreview { DetailPreviewBody(PreviewImported) }

@Preview
@Composable
private fun NovenaDetailNineDonePreview() = OratioPreview { DetailPreviewBody(PreviewNineDone) }

@Preview
@Composable
private fun NovenaDetailArchivedDarkPreview() = OratioPreview(darkTheme = true) { DetailPreviewBody(PreviewArchived) }

@Preview
@Composable
private fun NovenaDetailMissedDarkPreview() = OratioPreview(darkTheme = true) { DetailPreviewBody(PreviewMissed) }
