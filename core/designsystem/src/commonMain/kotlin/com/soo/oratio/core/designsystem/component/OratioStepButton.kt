package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme

/**
 * 한 단계 줄이거나 늘리는 정사각형 버튼(docs/03 §6-21): [symbol]("−", "+")을 보여 주는 최소 48dp 버튼이다.
 * 기호는 장식이고 스크린 리더는 [description]만 읽는다. 비활성이면 눌리지 않고 기호가 inkSubtle이 된다
 * (WCAG 1.4.3의 비활성 컴포넌트 예외, docs/03 §2-4). 54일기도의 일차 입력과 시각 입력([OratioTimeStepper])이 쓴다.
 */
@Composable
fun OratioStepButton(
    symbol: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val theme = OratioTheme
    val shape = theme.shapes.small
    Box(
        modifier = modifier
            .size(theme.spacing.minTouchTarget)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (enabled) {
                    onClick {
                        onClick()
                        true
                    }
                } else {
                    disabled()
                }
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .border(1.dp, theme.colors.inkSubtle, shape),
        contentAlignment = Alignment.Center,
    ) {
        // 기호는 장식이다. 병합 전 시맨틱스 트리에서도 낭독 대상이 되지 않게 글자 노드 자체에서 지운다(카탈로그 테스트).
        OratioText(
            text = symbol,
            style = theme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            color = if (enabled) theme.colors.accent else theme.colors.inkSubtle,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Preview
@Composable
private fun OratioStepButtonPreview() = OratioPreview {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioStepButton("−", "줄이기", onClick = {})
        OratioStepButton("+", "늘리기", onClick = {})
        OratioStepButton("+", "비활성", onClick = {}, enabled = false)
    }
}
