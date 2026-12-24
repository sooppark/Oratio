package com.soo.oratio.feature.reminder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soo.oratio.app.AppGraph
import com.soo.oratio.app.mvi.CollectEffects
import com.soo.oratio.core.data.settings.AngelusSlot
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme
import com.soo.oratio.core.designsystem.component.OratioButton
import com.soo.oratio.core.designsystem.component.OratioButtonVariant
import com.soo.oratio.core.designsystem.component.OratioCard
import com.soo.oratio.core.designsystem.component.OratioScrollingScreen
import com.soo.oratio.core.designsystem.component.OratioSection
import com.soo.oratio.core.designsystem.component.OratioTimeStepper
import com.soo.oratio.core.designsystem.component.OratioToggle
import com.soo.oratio.core.designsystem.component.oratioCardSurface
import com.soo.oratio.platform.rememberNotificationPermissionRequest

/** 알림 설정(설정에서 연다): ViewModel은 이 화면의 백 스택 엔트리가 있는 동안 산다. */
@Composable
internal fun ReminderSettingsRoute(graph: AppGraph, onBack: () -> Unit) {
    val viewModel = viewModel {
        ReminderSettingsViewModel(graph.settings, graph.novenas, graph.today, graph.notifier, graph.reminders::refresh)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val requestPermission = rememberNotificationPermissionRequest { allowed ->
        viewModel.onIntent(ReminderSettingsIntent.PermissionAnswered(allowed))
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ReminderSettingsEffect.RequestPermission -> requestPermission()
        }
    }
    // 기기 설정에서 돌아오면 알림 허용 상태를 다시 읽는다.
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(ReminderSettingsIntent.ScreenResumed)
        onPauseOrDispose { }
    }
    ReminderSettingsScreen(state, viewModel::onIntent, onBack)
}

/**
 * 알림 설정: 삼종기도(슬롯마다 스위치), 묵주기도(스위치와 시각), 진행 중인 54일·9일기도(기도마다 스위치와 시각).
 * 기기에서 알림이 막혀 있거나 정확한 알람이 꺼져 있으면 안내 카드가 설정으로 안내한다. 바꿀 때마다 바로 저장한다.
 */
@Composable
internal fun ReminderSettingsScreen(state: ReminderSettingsUiState?, onIntent: (ReminderSettingsIntent) -> Unit, onBack: () -> Unit) {
    val theme = OratioTheme
    OratioScrollingScreen(title = ReminderSettingsCopy.TITLE, onBack = onBack, verticalSpacing = theme.spacing.xl) {
        if (state != null) {
            if (state.showBlockedCard) {
                NoticeCard(ReminderSettingsCopy.BLOCKED, ReminderSettingsCopy.OPEN_NOTIFICATION_SETTINGS) {
                    onIntent(ReminderSettingsIntent.OpenNotificationSettings)
                }
            }

            OratioSection(ReminderSettingsCopy.ANGELUS_SECTION, supporting = ReminderSettingsCopy.ANGELUS_SUPPORTING) {
                ToggleCard {
                    state.angelus.forEach { row ->
                        OratioToggle(
                            label = row.label,
                            checked = row.on,
                            onCheckedChange = { onIntent(ReminderSettingsIntent.AngelusToggled(row.slot, it)) },
                        )
                    }
                }
            }

            OratioSection(ReminderSettingsCopy.ROSARY_SECTION) {
                ToggleCard {
                    TimedReminder(
                        label = ReminderSettingsCopy.ROSARY_LABEL,
                        description = ReminderSettingsCopy.ROSARY_DESCRIPTION,
                        timeLabel = ReminderSettingsCopy.ROSARY_TIME_LABEL,
                        row = state.rosary,
                        onToggle = { onIntent(ReminderSettingsIntent.RosaryToggled(it)) },
                        onTime = { onIntent(ReminderSettingsIntent.RosaryTimeChanged(it)) },
                    )
                }
            }

            OratioSection(ReminderSettingsCopy.NOVENA_SECTION, supporting = ReminderSettingsCopy.NOVENA_SUPPORTING) {
                if (state.novenas.isEmpty()) {
                    OratioText(ReminderSettingsCopy.NOVENA_EMPTY, theme.typography.bodyMedium, color = theme.colors.inkMuted)
                } else {
                    ToggleCard {
                        state.novenas.forEach { row ->
                            TimedReminder(
                                label = row.title,
                                description = null,
                                timeLabel = ReminderSettingsCopy.novenaTimeLabel(row.title),
                                row = TimedRowUi(row.on, row.minutesOfDay),
                                onToggle = { onIntent(ReminderSettingsIntent.NovenaToggled(row.id, it)) },
                                onTime = { onIntent(ReminderSettingsIntent.NovenaTimeChanged(row.id, it)) },
                            )
                        }
                    }
                }
            }

            if (state.showExactAlarmCard) {
                NoticeCard(ReminderSettingsCopy.EXACT_ALARM, ReminderSettingsCopy.OPEN_EXACT_ALARM_SETTINGS) {
                    onIntent(ReminderSettingsIntent.OpenExactAlarmSettings)
                }
            }
        }
    }
}

/** 스위치 줄들을 흰 카드 하나로 묶는다(나 탭과 같은 모양). 줄마다 이미 48dp 이상이다. */
@Composable
private fun ToggleCard(content: @Composable ColumnScope.() -> Unit) {
    val theme = OratioTheme
    Column(
        modifier = Modifier.fillMaxWidth().oratioCardSurface().padding(horizontal = theme.spacing.lg, vertical = theme.spacing.xs),
        content = content,
    )
}

/** 스위치 하나와, 켜져 있을 때만 보이는 시각 입력. */
@Composable
private fun TimedReminder(
    label: String,
    description: String?,
    timeLabel: String,
    row: TimedRowUi,
    onToggle: (Boolean) -> Unit,
    onTime: (Int) -> Unit,
) {
    val theme = OratioTheme
    OratioToggle(label = label, checked = row.on, onCheckedChange = onToggle, description = description)
    if (row.on) {
        OratioTimeStepper(timeLabel, row.minutesOfDay, onTime, modifier = Modifier.padding(bottom = theme.spacing.sm))
    }
}

/** 설명 한 줄과 설정으로 가는 버튼 하나가 있는 카드. */
@Composable
private fun NoticeCard(text: String, buttonText: String, onClick: () -> Unit) {
    val theme = OratioTheme
    OratioCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(theme.spacing.sm)) {
            OratioText(text, theme.typography.bodyMedium, color = theme.colors.ink)
            OratioButton(buttonText, onClick, modifier = Modifier.fillMaxWidth(), variant = OratioButtonVariant.Secondary)
        }
    }
}

private val previewOn = ReminderSettingsUiState(
    angelus = AngelusSlot.entries.map { AngelusRowUi(it, ReminderSettingsCopy.angelusLabel(it), on = it != AngelusSlot.NOON) },
    rosary = TimedRowUi(on = true, minutesOfDay = 20 * 60 + 30),
    novenas = listOf(NovenaRowUi(1, "54일기도", on = true, minutesOfDay = 21 * 60), NovenaRowUi(2, "9일기도", on = false, minutesOfDay = 20 * 60)),
    showBlockedCard = false,
    showExactAlarmCard = false,
)

private val previewOff = ReminderSettingsUiState(
    angelus = AngelusSlot.entries.map { AngelusRowUi(it, ReminderSettingsCopy.angelusLabel(it), on = false) },
    rosary = TimedRowUi(on = false, minutesOfDay = 20 * 60),
    novenas = emptyList(),
    showBlockedCard = false,
    showExactAlarmCard = false,
)

@Preview
@Composable
private fun ReminderSettingsOnPreview() = OratioPreview { ReminderSettingsScreen(previewOn, onIntent = {}, onBack = {}) }

@Preview
@Composable
private fun ReminderSettingsOffDarkPreview() = OratioPreview(darkTheme = true) { ReminderSettingsScreen(previewOff, onIntent = {}, onBack = {}) }

@Preview
@Composable
private fun ReminderSettingsBlockedPreview() = OratioPreview {
    ReminderSettingsScreen(previewOn.copy(showBlockedCard = true), onIntent = {}, onBack = {})
}

@Preview
@Composable
private fun ReminderSettingsExactAlarmPreview() = OratioPreview {
    ReminderSettingsScreen(previewOn.copy(showExactAlarmCard = true), onIntent = {}, onBack = {})
}

@Preview(fontScale = 2f)
@Composable
private fun ReminderSettingsLargeTextPreview() = OratioPreview { ReminderSettingsScreen(previewOn, onIntent = {}, onBack = {}) }

@Preview
@Composable
private fun ReminderSettingsLoadingPreview() = OratioPreview { ReminderSettingsScreen(state = null, onIntent = {}, onBack = {}) }
