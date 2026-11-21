package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme

/**
 * 선택 칩(docs/03 §6-8): 알약 모양, 높이 48dp 이상.
 *
 * 선택됨 = accentContainer 채움 + 강조색 글자 + 체크 표시. 선택 안 됨 = 흰(paperRaised) 채움 + inkMuted 글자
 * (칩은 대개 회색 캔버스 위에 놓인다).
 * 채움만으로는 거의 구별되지 않으므로(1.02–1.14:1) 체크 표시가 항상 상태를 나타낸다. 고대비·다크에서는 윤곽을 더한다.
 *
 * 접근성: 읽히는 글은 라벨뿐이고 체크 표시와 [swatch]는 장식이다.
 * [Role.RadioButton](기본값. 칩을 `Modifier.selectableGroup()`에 둔다)이나
 * [Role.Tab]이면 칩은 선택 가능하다(선택됨 / 선택 안 됨). 여러 개를 고르는 묶음에서
 * [Role.Checkbox]나 [Role.Switch]이면 토글 가능하다(켜짐 / 꺼짐).
 *
 * @param swatch 라벨 앞의 선택적인 색 점(라벨도 색 이름을 밝혀야 한다).
 */
@Composable
fun OratioChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    swatch: Color? = null,
    enabled: Boolean = true,
    role: Role = Role.RadioButton,
) {
    val theme = OratioTheme
    val colors = theme.colors
    val shape = theme.shapes.pill
    val content = when {
        !enabled -> colors.inkSubtle
        selected -> colors.accent
        else -> colors.inkMuted
    }
    val outline = when {
        !(colors.isHighContrast || colors.isDark) -> Color.Transparent
        selected && enabled -> colors.accent
        else -> colors.inkSubtle
    }
    val selection = if (role == Role.Checkbox || role == Role.Switch) {
        Modifier.toggleable(value = selected, enabled = enabled, role = role, onValueChange = { onClick() })
    } else {
        Modifier.selectable(selected = selected, enabled = enabled, role = role, onClick = onClick)
    }
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = theme.spacing.minTouchTarget)
            .clip(shape)
            .background(if (selected) colors.accentContainer else colors.paperRaised, shape)
            .border(1.dp, outline, shape)
            .then(selection)
            .padding(horizontal = theme.spacing.md, vertical = theme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
    ) {
        if (selected) OratioIconImage(OratioIcon.Check, contentDescription = null, tint = content, size = 18.dp)
        swatch?.let {
            Box(Modifier.size(14.dp).background(it, shape).border(1.dp, colors.inkSubtle, shape))
        }
        OratioText(label, theme.typography.label, color = content)
    }
}

@Preview
@Composable
private fun OratioChipPreview() = OratioPreview {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioChip("선택됨", selected = true, onClick = {})
        OratioChip("선택 안 됨", selected = false, onClick = {})
        OratioChip("색 견본", selected = false, onClick = {}, swatch = Color(0xFF2E7D32))
        OratioChip("비활성", selected = false, onClick = {}, enabled = false)
    }
}

@Preview
@Composable
private fun OratioChipDarkPreview() = OratioPreview(darkTheme = true) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioChip("선택됨", selected = true, onClick = {})
        OratioChip("선택 안 됨", selected = false, onClick = {})
    }
}
