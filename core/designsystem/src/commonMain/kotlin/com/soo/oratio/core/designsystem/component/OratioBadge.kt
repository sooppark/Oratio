package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme

/** [OratioBadge]의 색조. */
enum class OratioBadgeTone {
    /** accentContainer 채움 + 강조색 글자: 진행·완료 수 같은 긍정 상태. */
    Accent,

    /** 흰(paperRaised) 채움 + inkMuted 글자: 분류·준비 중 같은 중립 정보. 회색 캔버스 위에 놓인다. */
    Neutral,
}

/**
 * 알약 배지(docs/03 §6-19): 짧은 상태·분류 글. 누를 수 없고 글로만 상태를 말한다(색에 기대지 않는다).
 * 다크·고대비에서는 채움이 카드와 비슷해지므로 윤곽(line)을 더한다.
 */
@Composable
fun OratioBadge(text: String, modifier: Modifier = Modifier, tone: OratioBadgeTone = OratioBadgeTone.Accent) {
    val theme = OratioTheme
    val colors = theme.colors
    val shape = theme.shapes.pill
    val (fill, content) = when (tone) {
        OratioBadgeTone.Accent -> colors.accentContainer to colors.accent
        OratioBadgeTone.Neutral -> colors.paperRaised to colors.inkMuted
    }
    Row(
        modifier
            .background(fill, shape)
            .border(1.dp, if (colors.isDark || colors.isHighContrast) colors.line else Color.Transparent, shape)
            .padding(horizontal = 10.dp, vertical = theme.spacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.xxs),
    ) {
        OratioText(text, theme.typography.label, color = content)
    }
}

@Preview
@Composable
private fun OratioBadgePreview() = OratioPreview {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioBadge("1/3 완료")
        OratioBadge("준비 중", tone = OratioBadgeTone.Neutral)
    }
}

@Preview
@Composable
private fun OratioBadgeDarkPreview() = OratioPreview(darkTheme = true) {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OratioBadge("1/3 완료")
        OratioBadge("준비 중", tone = OratioBadgeTone.Neutral)
    }
}
