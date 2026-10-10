package io.github.sooppark.oratio.feature.me

import androidx.compose.foundation.layout.Arrangement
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
import io.github.sooppark.oratio.app.mvi.CollectEffects
import io.github.sooppark.oratio.app.toOratioAccent
import io.github.sooppark.oratio.core.data.settings.AppSettings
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
import io.github.sooppark.oratio.core.designsystem.oratioColors

/** 설정(나 탭 오른쪽 위에서 연다). */
@Composable
internal fun SettingsRoute(graph: AppGraph, onBack: () -> Unit, onOpenLicenses: () -> Unit, onOpenDesignCatalog: () -> Unit) {
    val viewModel = viewModel { SettingsViewModel(graph.settings, graph.debug) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SettingsEffect.OpenLicenses -> onOpenLicenses()
            SettingsEffect.OpenDesignCatalog -> onOpenDesignCatalog()
        }
    }
    SettingsScreen(state, viewModel::onIntent, onBack)
}

/**
 * 설정: 화면 모드, 고정 강조색, 라이선스, 그리고 디버그 빌드에서는 개발자 섹션(디자인 카탈로그, 시계 프리셋).
 * 바꿀 때마다 바로 저장한다.
 */
@Composable
internal fun SettingsScreen(state: SettingsUiState?, onIntent: (SettingsIntent) -> Unit, onBack: () -> Unit) {
    val theme = OratioTheme
    OratioScrollingScreen(title = "설정", onBack = onBack, verticalSpacing = theme.spacing.xl) {
        if (state != null) {
            OratioSection("화면 모드") {
                OratioChipGroup {
                    ThemeMode.entries.forEach { mode ->
                        OratioChip(label = mode.label, selected = mode == state.themeMode, onClick = { onIntent(SettingsIntent.ThemeModeSelected(mode)) })
                    }
                }
            }

            OratioSection("테마 색", supporting = "자동으로 두면 그날의 전례색을 따라가요.") {
                val colors = theme.colors
                OratioChipGroup {
                    OratioChip(
                        label = AUTO_ACCENT_LABEL,
                        selected = state.pinnedAccent == null,
                        onClick = { onIntent(SettingsIntent.PinnedAccentSelected(null)) },
                    )
                    PinnedAccent.entries.forEach { accent ->
                        OratioChip(
                            label = accent.label,
                            selected = accent == state.pinnedAccent,
                            onClick = { onIntent(SettingsIntent.PinnedAccentSelected(accent)) },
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
                onClick = { onIntent(SettingsIntent.OpenLicenses) },
                variant = OratioButtonVariant.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        state?.developer?.let { DeveloperSection(it, onIntent) }
    }
}

@Composable
private fun DeveloperSection(developer: DeveloperUiState, onIntent: (SettingsIntent) -> Unit) {
    val theme = OratioTheme
    OratioSection("개발자", supporting = "디버그 빌드에만 보여요. 전례일·성인 이름은 아직 검수 전 초안이에요(docs/07).") {
        OratioButton(
            text = "디자인 카탈로그",
            onClick = { onIntent(SettingsIntent.OpenDesignCatalog) },
            variant = OratioButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
        OratioText("시계 프리셋", theme.typography.label)
        OratioText(developer.clock.summary, theme.typography.bodyMedium)
        OratioText(developer.clock.note, theme.typography.caption, color = theme.colors.inkMuted)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
        ) {
            developer.clockPresets.forEach { preset ->
                OratioButton(preset.label, onClick = { onIntent(SettingsIntent.ClockPresetSelected(preset)) }, variant = OratioButtonVariant.Secondary)
            }
            OratioButton(
                text = "실제 시각으로",
                onClick = { onIntent(SettingsIntent.ClockReset) },
                variant = OratioButtonVariant.Text,
                enabled = developer.clock.shifted,
            )
        }
    }
}

private val PreviewDeveloper = DeveloperUiState(
    clockPresets = listOf(ClockPreset.TODAY_BEFORE_BOUNDARY),
    clock = DebugClockStatus(summary = "앱 시각 2026-10-03 02:59:41 · 기도일 2026-10-02", shifted = true),
)

@Preview
@Composable
private fun SettingsScreenPreview() = OratioPreview {
    SettingsScreen(settingsUiState(AppSettings()), onIntent = {}, onBack = {})
}

@Preview
@Composable
private fun SettingsScreenPinnedAccentDarkPreview() = OratioPreview(accent = OratioAccent.Gold, darkTheme = true) {
    SettingsScreen(settingsUiState(AppSettings(themeMode = ThemeMode.DARK, pinnedAccent = PinnedAccent.GOLD)), onIntent = {}, onBack = {})
}

@Preview
@Composable
private fun SettingsScreenDeveloperPreview() = OratioPreview {
    SettingsScreen(settingsUiState(AppSettings(), PreviewDeveloper), onIntent = {}, onBack = {})
}

@Preview
@Composable
private fun SettingsScreenLoadingPreview() = OratioPreview { SettingsScreen(state = null, onIntent = {}, onBack = {}) }
