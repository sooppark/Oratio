package io.github.sooppark.oratio.feature.me

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.ClockPreset
import io.github.sooppark.oratio.app.toOratioAccent
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.ThemeMode
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioButtonVariant
import io.github.sooppark.oratio.core.designsystem.component.OratioCard
import io.github.sooppark.oratio.core.designsystem.component.OratioChip
import io.github.sooppark.oratio.core.designsystem.component.OratioChipGroup
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen
import io.github.sooppark.oratio.core.designsystem.component.OratioSection
import io.github.sooppark.oratio.core.designsystem.component.OratioToggle
import io.github.sooppark.oratio.core.designsystem.oratioColors

/** The 나 tab: its ViewModel lives as long as the tab's root entry (the whole session). */
@Composable
internal fun MeRoute(graph: AppGraph, onOpenLicenses: () -> Unit, onOpenDesignCatalog: () -> Unit) {
    val viewModel = viewModel { MeViewModel(graph.settings, graph.debug) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val clock by viewModel.debugClock.collectAsStateWithLifecycle()
    MeScreen(
        state = state,
        onChecklistItemChange = viewModel::setChecklistItem,
        onThemeModeChange = viewModel::setThemeMode,
        onPinnedAccentChange = viewModel::setPinnedAccent,
        onOpenLicenses = onOpenLicenses,
        developer = if (viewModel.showsDeveloperSection) {
            DeveloperActions(
                clock = clock,
                clockPresets = viewModel.clockPresets,
                onOpenDesignCatalog = onOpenDesignCatalog,
                onApplyClockPreset = viewModel::applyClockPreset,
                onResetClock = viewModel::resetClock,
            )
        } else {
            null
        },
    )
}

/** What the 개발자 section shows and does; absent in release builds. */
internal class DeveloperActions(
    val clock: DebugClockStatus?,
    val clockPresets: List<ClockPreset>,
    val onOpenDesignCatalog: () -> Unit,
    val onApplyClockPreset: (ClockPreset) -> Unit,
    val onResetClock: () -> Unit,
)

/**
 * 나 v0: which prayers the 오늘 checklist shows, theme mode, pinned accent, the licences, and in
 * debug builds a 개발자 section (design catalog, clock presets). Each change is saved at once.
 */
@Composable
internal fun MeScreen(
    state: MeUiState?,
    onChecklistItemChange: (ChecklistItem, Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onPinnedAccentChange: (PinnedAccent?) -> Unit,
    onOpenLicenses: () -> Unit,
    developer: DeveloperActions?,
) {
    val theme = OratioTheme
    OratioScrollingScreen(title = "나", verticalSpacing = theme.spacing.xl) {
        if (state != null) {
            OratioSection("오늘의 기도", supporting = "켠 기도가 오늘 탭의 체크리스트에 나와요.") {
                // One toggle per row, no extra spacing: each row is already ≥ 48dp tall.
                Column {
                    state.checklist.forEach { row ->
                        OratioToggle(
                            label = row.label,
                            checked = row.enabled,
                            onCheckedChange = { onChecklistItemChange(row.item, it) },
                            description = row.description,
                        )
                    }
                }
            }

            OratioSection("화면 모드") {
                OratioChipGroup {
                    ThemeMode.entries.forEach { mode ->
                        OratioChip(label = mode.label, selected = mode == state.themeMode, onClick = { onThemeModeChange(mode) })
                    }
                }
            }

            OratioSection("테마 색", supporting = "자동으로 두면 그날의 전례색을 따라가요.") {
                val colors = theme.colors
                OratioChipGroup {
                    OratioChip(
                        label = AUTO_ACCENT_LABEL,
                        selected = state.pinnedAccent == null,
                        onClick = { onPinnedAccentChange(null) },
                    )
                    PinnedAccent.entries.forEach { accent ->
                        OratioChip(
                            label = accent.label,
                            selected = accent == state.pinnedAccent,
                            onClick = { onPinnedAccentChange(accent) },
                            swatch = oratioColors(accent.toOratioAccent(), colors.isDark, colors.isHighContrast).accent,
                        )
                    }
                }
            }

            OratioCard(Modifier.fillMaxWidth()) {
                OratioText("글자 크기·알림 같은 다른 설정은 곧 추가됩니다.", theme.typography.bodyMedium, color = theme.colors.inkMuted)
            }
        }

        OratioSection("앱 정보") {
            OratioButton(
                text = "오픈소스 라이선스",
                onClick = onOpenLicenses,
                variant = OratioButtonVariant.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        developer?.let { DeveloperSection(it) }
    }
}

@Composable
private fun DeveloperSection(actions: DeveloperActions) {
    val theme = OratioTheme
    OratioSection("개발자", supporting = "디버그 빌드에만 보여요. 전례일·성인 이름은 아직 검수 전 초안이에요(docs/07).") {
        OratioButton(
            text = "디자인 카탈로그",
            onClick = actions.onOpenDesignCatalog,
            variant = OratioButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
        OratioText("시계 프리셋", theme.typography.label)
        actions.clock?.let { clock ->
            OratioText(clock.summary, theme.typography.bodyMedium)
            OratioText(clock.note, theme.typography.caption, color = theme.colors.inkMuted)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        ) {
            actions.clockPresets.forEach { preset ->
                OratioButton(preset.label, onClick = { actions.onApplyClockPreset(preset) }, variant = OratioButtonVariant.Secondary)
            }
            OratioButton(
                text = "실제 시각으로",
                onClick = actions.onResetClock,
                variant = OratioButtonVariant.Text,
                enabled = actions.clock?.shifted == true,
            )
        }
    }
}

private val PreviewDeveloper = DeveloperActions(
    clock = DebugClockStatus(summary = "앱 시각 2026-10-03 02:59:41 · 기도일 2026-10-02", shifted = true),
    clockPresets = listOf(ClockPreset.TODAY_BEFORE_BOUNDARY),
    onOpenDesignCatalog = {},
    onApplyClockPreset = {},
    onResetClock = {},
)

@Composable
private fun MeScreenPreviewBody(state: MeUiState?, developer: DeveloperActions? = null) {
    MeScreen(
        state = state,
        onChecklistItemChange = { _, _ -> },
        onThemeModeChange = {},
        onPinnedAccentChange = {},
        onOpenLicenses = {},
        developer = developer,
    )
}

@Preview
@Composable
private fun MeScreenPreview() = OratioPreview {
    MeScreenPreviewBody(meUiState(AppSettings()))
}

@Preview
@Composable
private fun MeScreenPinnedAccentDarkPreview() = OratioPreview(accent = OratioAccent.Gold, darkTheme = true) {
    MeScreenPreviewBody(meUiState(AppSettings(themeMode = ThemeMode.DARK, pinnedAccent = PinnedAccent.GOLD)))
}

@Preview
@Composable
private fun MeScreenDeveloperPreview() = OratioPreview {
    MeScreenPreviewBody(meUiState(AppSettings()), PreviewDeveloper)
}

@Preview
@Composable
private fun MeScreenLoadingPreview() = OratioPreview { MeScreenPreviewBody(state = null) }
