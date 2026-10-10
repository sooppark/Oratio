package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * 제목이 붙은 묶음(docs/03 §6-17): [OratioSectionHeader]([title], 선택적인 [supporting]) 아래에
 * [content]가 [spacing] 간격으로 온다. 너비를 채운다.
 */
@Composable
fun OratioSection(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    spacing: Dp = OratioTheme.spacing.sm,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing)) {
        OratioSectionHeader(title, supporting = supporting)
        content()
    }
}

/**
 * 큰 글자에서 줄바꿈되는 단일 선택 [OratioChip]들이며 스크린 리더용 선택 묶음이다(docs/03 §6-17).
 * 칩은 기본 `Role.RadioButton`으로 안에 둔다.
 */
@Composable
fun OratioChipGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val spacing = OratioTheme.spacing
    FlowRow(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        content()
    }
}

@Preview
@Composable
private fun OratioSectionPreview() = OratioPreview {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OratioSection("화면 모드", supporting = "직접 쓴 자리표시 설명이에요.") {
            var selected by remember { mutableStateOf("시스템") }
            OratioChipGroup {
                listOf("시스템", "라이트", "다크").forEach { OratioChip(it, selected = it == selected, onClick = { selected = it }) }
            }
        }
        OratioSection("제목만 있는 묶음") {
            OratioText("묶음 안의 내용이에요.", OratioTheme.typography.bodyMedium)
        }
    }
}

@Preview
@Composable
private fun OratioSectionDarkPreview() = OratioPreview(darkTheme = true) {
    OratioSection("다크 테마", Modifier.padding(16.dp), supporting = "직접 쓴 자리표시 설명이에요.") {
        OratioChipGroup {
            OratioChip("선택됨", selected = true, onClick = {})
            OratioChip("선택 안 됨", selected = false, onClick = {})
        }
    }
}
