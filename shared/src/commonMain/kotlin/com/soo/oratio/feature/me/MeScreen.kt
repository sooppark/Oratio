package com.soo.oratio.feature.me

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soo.oratio.app.AppGraph
import com.soo.oratio.app.mvi.CollectEffects
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.data.settings.ChecklistItem
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioTheme
import com.soo.oratio.core.designsystem.component.OratioIcon
import com.soo.oratio.core.designsystem.component.OratioScrollingScreen
import com.soo.oratio.core.designsystem.component.OratioSection
import com.soo.oratio.core.designsystem.component.OratioToggle
import com.soo.oratio.core.designsystem.component.OratioTopBarAction
import com.soo.oratio.core.designsystem.component.oratioCardSurface

/** 나 탭: ViewModel은 탭의 뿌리 엔트리가 있는 동안(세션 내내) 산다. */
@Composable
internal fun MeRoute(graph: AppGraph, onOpenSettings: () -> Unit) {
    val viewModel = viewModel { MeViewModel(graph.settings) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MeEffect.OpenSettings -> onOpenSettings()
        }
    }
    MeScreen(state, viewModel::onIntent)
}

/** 나: 오늘 체크리스트에 보일 기도(바꿀 때마다 바로 저장한다). 화면 모드·테마 색·앱 정보는 오른쪽 위 설정에 있다. */
@Composable
internal fun MeScreen(state: MeUiState?, onIntent: (MeIntent) -> Unit) {
    val theme = OratioTheme
    OratioScrollingScreen(
        title = "나",
        verticalSpacing = theme.spacing.xl,
        actions = { OratioTopBarAction(OratioIcon.Settings, "설정", onClick = { onIntent(MeIntent.OpenSettings) }) },
    ) {
        if (state != null) {
            OratioSection("오늘의 기도", supporting = "켠 기도가 오늘 탭의 체크리스트에 나와요.") {
                // 행마다 토글 하나, 추가 간격 없음: 각 행이 이미 48dp 이상이다. 흰 카드 하나에 묶는다.
                Column(Modifier.fillMaxWidth().oratioCardSurface().padding(horizontal = theme.spacing.lg, vertical = theme.spacing.xs)) {
                    state.checklist.forEach { row ->
                        OratioToggle(
                            label = row.label,
                            checked = row.enabled,
                            onCheckedChange = { onIntent(MeIntent.ChecklistItemChanged(row.item, it)) },
                            description = row.description,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun MeScreenPreview() = OratioPreview {
    MeScreen(meUiState(AppSettings()), onIntent = {})
}

@Preview
@Composable
private fun MeScreenEmptyDarkPreview() = OratioPreview(darkTheme = true) {
    MeScreen(meUiState(AppSettings(enabledChecklist = emptySet<ChecklistItem>())), onIntent = {})
}

@Preview
@Composable
private fun MeScreenLoadingPreview() = OratioPreview { MeScreen(state = null, onIntent = {}) }
