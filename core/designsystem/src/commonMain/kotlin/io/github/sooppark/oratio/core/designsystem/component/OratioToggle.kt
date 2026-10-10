package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * 설정 스위치(docs/03 §6-9): 행 전체(≥ 48dp)가 토글된다.
 *
 * 켜짐 = 끝에 손잡이가 있는 강조색 트랙, 꺼짐 = 시작에 손잡이가 있는 inkSubtle 윤곽이며,
 * 눈에 보이는 켜짐/꺼짐 글도 말로 같은 것을 알려 준다.
 *
 * 접근성: Switch 역할의 노드 하나이며 글은 [label](+ [description])이고 상태 설명은
 * 명시적으로 켜짐/꺼짐이다. iOS VoiceOver는 "off"를 스스로 안내하지 않는다(CMP-10834).
 * 보이는 상태 글은 다시 읽히지 않는다.
 */
@Composable
fun OratioToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
) {
    val theme = OratioTheme
    val colors = theme.colors
    val typography = theme.typography
    val state = if (checked) "켜짐" else "꺼짐"
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = theme.spacing.minTouchTarget)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { stateDescription = state }
            .padding(vertical = theme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        Column(Modifier.weight(1f)) {
            // 비활성 글자는 inkSubtle을 쓴다(WCAG 1.4.3의 비활성 컴포넌트 예외, §2-4).
            OratioText(label, typography.bodyLarge, color = if (enabled) colors.ink else colors.inkSubtle)
            description?.let {
                OratioText(it, typography.bodyMedium, color = if (enabled) colors.inkMuted else colors.inkSubtle)
            }
        }
        OratioText(
            text = state,
            style = typography.label,
            color = if (enabled) colors.inkMuted else colors.inkSubtle,
            modifier = Modifier.clearAndSetSemantics {},
        )
        SwitchTrack(checked, enabled)
    }
}

/** 52 × 32 트랙. 장식용이며 시맨틱스는 행이 가진다. */
@Composable
private fun SwitchTrack(checked: Boolean, enabled: Boolean) {
    val theme = OratioTheme
    val colors = theme.colors
    val on = if (enabled) colors.accent else colors.inkSubtle
    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 32.dp)
            .background(if (checked) on else colors.paperRaised, theme.shapes.pill)
            .border(2.dp, if (checked) on else colors.inkSubtle, theme.shapes.pill)
            .padding(4.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(24.dp).background(if (checked) colors.onAccent else colors.inkSubtle, theme.shapes.pill))
    }
}

@Preview
@Composable
private fun OratioTogglePreview() = OratioPreview {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioToggle("켜진 항목", checked = true, onCheckedChange = {}, description = "직접 쓴 자리표시 설명이에요.")
        OratioToggle("꺼진 항목", checked = false, onCheckedChange = {})
        OratioToggle("비활성 항목", checked = false, onCheckedChange = {}, enabled = false)
    }
}

@Preview
@Composable
private fun OratioToggleDarkPreview() = OratioPreview(darkTheme = true) {
    OratioToggle("다크 테마", checked = true, onCheckedChange = {}, modifier = Modifier.padding(16.dp))
}
