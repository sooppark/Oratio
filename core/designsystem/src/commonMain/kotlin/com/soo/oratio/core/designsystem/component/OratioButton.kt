package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme

/** [OratioButton]의 시각적 비중(docs/03 §6-7). */
enum class OratioButtonVariant {
    /** 강조색 채움 + onAccent 글자: 화면의 주된 동작. */
    Primary,

    /** 옅은 강조색 채움(accentContainer) + 강조색 글자: 보조 동작. */
    Secondary,

    /** 강조색 글자만: 비중이 낮은 동작. */
    Text,
}

/**
 * 버튼(docs/03 §6-7): 높이 52dp 이상, 16dp 모서리, 테두리 없음, Button 역할, 15sp SemiBold 글.
 *
 * 아이콘은 장식이다(글이 모든 것을 말한다). 비활성 버튼은 paperSunken 채움에 inkSubtle 글자를 그리고
 * (WCAG 1.4.3의 비활성 컴포넌트 예외, §2-4) 비활성으로 안내된다. 고대비 모드의 Secondary는 윤곽을 더한다.
 *
 * @param onClickLabel 글만으로는 동작을 알 수 없을 때 동작의 뜻(예: 버튼이 다른 앱을 연다는 것).
 *   스크린 리더가 이를 동작으로 읽는다.
 */
@Composable
fun OratioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: OratioButtonVariant = OratioButtonVariant.Primary,
    leadingIcon: OratioIcon? = null,
    trailingIcon: OratioIcon? = null,
    enabled: Boolean = true,
    onClickLabel: String? = null,
) {
    val theme = OratioTheme
    val colors = theme.colors
    val shape = theme.shapes.medium
    val content = when {
        !enabled -> colors.inkSubtle
        variant == OratioButtonVariant.Primary -> colors.onAccent
        else -> colors.accent
    }
    val container = when {
        variant == OratioButtonVariant.Text -> Color.Transparent
        !enabled -> colors.paperSunken
        variant == OratioButtonVariant.Primary -> colors.accent
        else -> colors.accentContainer
    }
    // 다크의 accentContainer는 paperRaised라 면이 보이지 않으므로, 고대비·다크의 Secondary는 윤곽으로 경계를 보인다.
    val outline = if (variant == OratioButtonVariant.Secondary && (colors.isHighContrast || colors.isDark)) colors.inkSubtle else Color.Transparent
    Row(
        modifier = modifier
            .defaultMinSize(
                minWidth = theme.spacing.minTouchTarget,
                minHeight = if (variant == OratioButtonVariant.Text) theme.spacing.minTouchTarget else 52.dp,
            )
            .clip(shape)
            .background(container, shape)
            .border(1.dp, outline, shape)
            .clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .padding(
                horizontal = if (variant == OratioButtonVariant.Text) theme.spacing.sm else theme.spacing.lg,
                vertical = theme.spacing.xs,
            ),
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingIcon?.let { OratioIconImage(it, contentDescription = null, tint = content, size = 18.dp) }
        OratioText(
            text,
            theme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
            color = content,
        )
        trailingIcon?.let { OratioIconImage(it, contentDescription = null, tint = content, size = 18.dp) }
    }
}

@Preview
@Composable
private fun OratioButtonPreview() = OratioPreview {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioButton("묵주기도 시작", onClick = {})
        OratioButton("오늘의 기도 보기", onClick = {}, variant = OratioButtonVariant.Secondary)
        OratioButton("나중에", onClick = {}, variant = OratioButtonVariant.Text)
        OratioButton("준비 중", onClick = {}, enabled = false)
    }
}
