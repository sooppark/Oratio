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
import io.github.sooppark.oratio.app.mvi.CollectEffects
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
import io.github.sooppark.oratio.core.designsystem.component.OratioQuoteCard
import io.github.sooppark.oratio.core.designsystem.component.OratioSectionHeader
import io.github.sooppark.oratio.core.designsystem.component.TodayChecklistItem
import io.github.sooppark.oratio.platform.LinkTarget
import io.github.sooppark.oratio.platform.OfficialLink
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** 오늘 탭: ViewModel은 탭의 루트 엔트리가 있는 동안(세션 내내) 산다. */
@Composable
internal fun TodayRoute(graph: AppGraph, onOpenMe: () -> Unit) {
    val viewModel = viewModel { TodayViewModel(graph.today, graph.settings, graph.prayerRecords, graph.officialLinks, graph.novenas) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            TodayEffect.OpenMe -> onOpenMe()
        }
    }
    TodayScreen(state, viewModel::onIntent)
}

/**
 * F1 오늘(docs/02 §8-2): 날짜 줄 → 전례일 머리 → 오늘의 한 말씀 → 신심 성월 → 기도일의 체크리스트
 * → 진행 중인 54일·9일기도(F3) → 매일미사·성경 바로가기.
 *
 * 지연 목록이 아닌 일반 스크롤 Column이다. 화면이 짧고, 지연 목록은 iOS VoiceOver가 너무 많이
 * 읽게 한다(CMP-10735). 상단 바는 없다. 날짜 줄이 화면을 열므로 화면이
 * 상태 표시줄을 스스로 패딩하고, 아래 탭 바가 하단 인셋을 맡는다.
 *
 * @param state 로딩 중(몇 밀리초)에는 null: 종이 바탕만 그린다.
 */
@Composable
internal fun TodayScreen(state: TodayUiState?, onIntent: (TodayIntent) -> Unit, modifier: Modifier = Modifier) {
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
        OratioQuoteCard(
            state.dailyWord.text,
            state.dailyWord.source,
            Modifier.fillMaxWidth(),
            label = "오늘의 한 말씀",
            // 날마다 번짐 모양이 바뀐다. 색은 테마 강조색(그날의 전례색)이다.
            backgroundSeed = state.calendarDate.toEpochDays().toInt(),
        )
        state.devotion?.let { DevotionCard(it) }
        ChecklistSection(state.checklist, onIntent)
        state.novenas?.let { TodayNovenaSectionView(it, onIntent) }
        ShortcutsSection(state.linkFailure, onIntent)
    }
}

@Composable
private fun DayHeader(state: TodayUiState) {
    val theme = OratioTheme
    val header = state.header
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        OratioText(state.dateLabel, theme.typography.label, color = theme.colors.inkMuted)
        // 제목 노드 하나. 스크린 리더는 예컨대 "연중 시기, 녹색, 연중 제26주간 토요일"이라 말한다.
        LiturgicalDayHeader(
            seasonLabel = header.seasonLabel,
            colorLabel = header.colorLabel,
            colorAccent = header.colorAccent,
            dayLabel = header.dayLabel,
            celebration = header.celebration,
            rankLabel = header.rankLabel,
            emphasis = header.emphasis,
            // 신심 성월에는 자기 카드가 있다.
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

/** 신심 성월을 말로만 보인다(docs/03 §3-4). 한 구절로 읽는다. */
@Composable
private fun DevotionCard(text: String) {
    val theme = OratioTheme
    OratioCard(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        OratioText("이달의 성월", theme.typography.caption, color = theme.colors.inkMuted)
        OratioText(text, theme.typography.bodyLarge)
    }
}

@Composable
private fun ChecklistSection(checklist: TodayChecklist, onIntent: (TodayIntent) -> Unit) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        OratioSectionHeader(checklist.title, supporting = checklist.note)
        if (checklist.rows.isEmpty()) {
            EmptyState(
                title = "매일 바칠 기도를 골라 볼까요?",
                message = "나 탭에서 삼종기도나 묵주기도를 켜면 이곳에서 하루하루 체크할 수 있어요.",
                action = {
                    OratioButton("기도 고르기", onClick = { onIntent(TodayIntent.OpenMe) }, variant = OratioButtonVariant.Secondary)
                },
            )
        } else {
            OratioCard(Modifier.fillMaxWidth()) {
                checklist.rows.forEach { row ->
                    TodayChecklistItem(
                        label = row.label,
                        checked = row.done,
                        onCheckedChange = { done -> onIntent(TodayIntent.CheckChanged(checklist.prayerDay, row.item, done)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutsSection(failure: OfficialLink?, onIntent: (TodayIntent) -> Unit) {
    val theme = OratioTheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
        OratioSectionHeader("바로가기", supporting = "공식 앱이 있으면 앱으로, 없으면 웹으로 열립니다")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
            OfficialLink.entries.forEach { link ->
                OratioButton(
                    text = link.label,
                    onClick = { onIntent(TodayIntent.OpenOfficial(link, LinkTarget.AUTO)) },
                    modifier = Modifier.weight(1f),
                    variant = OratioButtonVariant.Secondary,
                    trailingIcon = OratioIcon.OpenExternal,
                    onClickLabel = "공식 앱이나 웹에서 열기",
                )
            }
        }
        failure?.let { LinkFailureCard(it, onIntent) }
    }
}

/** 아무것도 열 수 없을 때 오류 화면 대신 보인다(docs/02 §8-2). 나타날 때 안내된다. */
@Composable
private fun LinkFailureCard(link: OfficialLink, onIntent: (TodayIntent) -> Unit) {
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
            OratioButton("웹에서 열기", onClick = { onIntent(TodayIntent.OpenOfficial(link, LinkTarget.WEB)) }, variant = OratioButtonVariant.Secondary)
            OratioButton("스토어에서 받기", onClick = { onIntent(TodayIntent.OpenOfficial(link, LinkTarget.STORE)) }, variant = OratioButtonVariant.Secondary)
            OratioButton("닫기", onClick = { onIntent(TodayIntent.DismissLinkFailure) }, variant = OratioButtonVariant.Text)
        }
    }
}

/** 공식 링크의 버튼 이름. */
internal val OfficialLink.label: String
    get() = when (this) {
        OfficialLink.DAILY_MISSAL -> "매일미사"
        OfficialLink.BIBLE -> "성경"
    }

/** 실패 카드의 제목(목적격 조사는 이름에 따라 다르다: 매일미사를 · 성경을). */
internal val OfficialLink.failureTitle: String
    get() = when (this) {
        OfficialLink.DAILY_MISSAL -> "매일미사를 열지 못했어요"
        OfficialLink.BIBLE -> "성경을 열지 못했어요"
    }

/** 기도일 경계 이후 [date]에 TodayViewModel이 보여 주는 것, 실제 전례 엔진에서 나온다. */
private fun previewState(date: LocalDate, done: Set<ChecklistItem> = emptySet()): TodayUiState =
    buildTodayUiState(TodaySnapshot(date, date, TimeZone.UTC, AppSettings.DEFAULT_PRAYER_DAY_BOUNDARY), AppSettings(), done)

@Preview
@Composable
private fun TodayScreenPreview() = OratioPreview {
    TodayScreen(previewState(LocalDate(2026, 10, 3), done = setOf(ChecklistItem.ANGELUS)), onIntent = {})
}

@Preview
@Composable
private fun TodayScreenSolemnityDarkPreview() = OratioPreview(accent = OratioAccent.Gold, darkTheme = true) {
    TodayScreen(previewState(LocalDate(2026, 12, 25)), onIntent = {})
}

@Preview(fontScale = 2f)
@Composable
private fun TodayScreenLargeFontPreview() = OratioPreview {
    TodayScreen(previewState(LocalDate(2026, 10, 3), done = ChecklistItem.entries.toSet()), onIntent = {})
}
