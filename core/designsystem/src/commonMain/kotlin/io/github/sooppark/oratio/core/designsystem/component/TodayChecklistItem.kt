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
import androidx.compose.ui.graphics.Color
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
 * 오늘 기도 체크리스트의 한 행(docs/03 §6-4).
 *
 * 행 전체(≥ 48dp)가 토글된다. 완료는 채워진 상자의 체크 표시와 눈에 보이는
 * [checkedLabel] 글로 나타내며, 색에만 기대지 않는다.
 *
 * 접근성: Checkbox 역할의 노드 하나이며 글은 [label](+ [timeLabel] · [detail])이고
 * 상태 설명은 [checkedLabel] / [uncheckedLabel]이다. 체크 표시와 눈에 보이는 상태 글은
 * 따로 읽지 않는다.
 *
 * @param label 예: 삼종기도 (부활 시기엔 부활 삼종기도).
 * @param detail 예: 54일기도 12일째.
 * @param timeLabel 예: 정오.
 */
@Composable
fun TodayChecklistItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    timeLabel: String? = null,
    enabled: Boolean = true,
    checkedLabel: String = "완료됨",
    uncheckedLabel: String = "완료 안 됨",
) {
    val theme = OratioTheme
    val colors = theme.colors
    val typography = theme.typography
    val state = if (checked) checkedLabel else uncheckedLabel
    val secondLine = listOfNotNull(timeLabel, detail).filter { it.isNotBlank() }.joinToString(" · ")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = theme.spacing.minTouchTarget)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
            .semantics { stateDescription = state }
            .padding(vertical = theme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        CheckBox(checked, enabled)
        Column(Modifier.weight(1f)) {
            // 비활성 글자는 inkSubtle을 쓴다(WCAG 1.4.3의 비활성 컴포넌트 예외, §2-4).
            OratioText(label, typography.bodyLarge, color = if (enabled) colors.ink else colors.inkSubtle)
            if (secondLine.isNotEmpty()) {
                OratioText(secondLine, typography.bodyMedium, color = if (enabled) colors.inkMuted else colors.inkSubtle)
            }
        }
        if (checked) {
            OratioText(
                text = checkedLabel,
                style = typography.label,
                color = if (enabled) colors.inkMuted else colors.inkSubtle,
                // stateDescription으로 한 번만 안내한다.
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

/** 24dp 상자: 완료 전에는 inkSubtle 윤곽, 완료되면 강조색 채움 + 체크 표시. 장식용이다. */
@Composable
private fun CheckBox(checked: Boolean, enabled: Boolean) {
    val theme = OratioTheme
    val colors = theme.colors
    val shape = theme.shapes.small
    val fill = when {
        !checked -> Color.Transparent
        enabled -> colors.accent
        else -> colors.inkSubtle
    }
    Box(
        modifier = Modifier
            .size(24.dp)
            .background(fill, shape)
            .border(2.dp, if (checked) fill else colors.inkSubtle, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) OratioIconImage(OratioIcon.Check, contentDescription = null, tint = colors.onAccent, size = 20.dp)
    }
}

@Preview
@Composable
private fun TodayChecklistItemPreview() = OratioPreview {
    OratioCard(Modifier.padding(16.dp)) {
        TodayChecklistItem("완료한 기도", checked = true, onCheckedChange = {}, timeLabel = "정오")
        TodayChecklistItem("아직 안 한 기도", checked = false, onCheckedChange = {}, detail = "직접 쓴 자리표시 설명")
        TodayChecklistItem("비활성 항목", checked = false, onCheckedChange = {}, enabled = false)
    }
}

@Preview
@Composable
private fun TodayChecklistItemDarkPreview() = OratioPreview(darkTheme = true) {
    OratioCard(Modifier.padding(16.dp)) {
        TodayChecklistItem("완료한 기도", checked = true, onCheckedChange = {})
        TodayChecklistItem("아직 안 한 기도", checked = false, onCheckedChange = {})
    }
}
