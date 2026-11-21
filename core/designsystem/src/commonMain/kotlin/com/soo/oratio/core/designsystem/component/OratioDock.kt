package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.OratioElevation
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme

/**
 * 화면 아래에 떠 있는 막대(docs/03 §6-20): 흰 면, 큰 모서리, 아주 옅은 그림자. 기도하는 동안 손이 닿는 아래쪽에
 * 자주 쓰는 조작(글자 크기)을 둔다. 다크에서는 그림자가 보이지 않으므로 윤곽(line)으로 경계를 보인다.
 * 자식은 가운데 정렬되고 8dp 간격이다.
 */
@Composable
fun OratioDock(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val theme = OratioTheme
    val colors = theme.colors
    val shape = theme.shapes.large
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = theme.spacing.md, vertical = theme.spacing.xs)
            .shadow(12.dp, shape, ambientColor = colors.ink.copy(alpha = 0.06f), spotColor = colors.ink.copy(alpha = 0.06f))
            .then(
                if (colors.isDark && !colors.isHighContrast) Modifier.border(OratioElevation.CardBorder, colors.line, shape) else Modifier,
            )
            .oratioCardSurface()
            .padding(theme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Preview
@Composable
private fun OratioDockPreview() = OratioPreview {
    OratioDock {
        OratioButton("글자 작게", onClick = {}, variant = OratioButtonVariant.Secondary)
        OratioText("글자 100%", OratioTheme.typography.label, color = OratioTheme.colors.inkMuted)
        OratioButton("글자 크게", onClick = {}, variant = OratioButtonVariant.Secondary)
    }
}

@Preview
@Composable
private fun OratioDockDarkPreview() = OratioPreview(darkTheme = true) {
    OratioDock {
        OratioButton("글자 작게", onClick = {}, variant = OratioButtonVariant.Secondary)
        OratioText("글자 100%", OratioTheme.typography.label, color = OratioTheme.colors.inkMuted)
        OratioButton("글자 크게", onClick = {}, variant = OratioButtonVariant.Secondary)
    }
}
