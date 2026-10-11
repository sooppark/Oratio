package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.OratioElevation
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme

/**
 * 기도 목록의 한 줄(docs/03 §6-3): 줄 전체가 버튼 하나이고 높이는 48dp 이상이다.
 *
 * 접근성: 읽히는 글은 [title]과 [subtitle]이며(제목 → 부제 순서), 기본 [trailing]의 `›`는 장식이라 읽지 않는다.
 * 글이 늘면(시스템 큰 글자) 줄 높이가 따라 늘어난다. [enabled]가 false면 눌러도 반응하지 않고 글은 inkSubtle이다.
 * 한국어는 [OratioText]로 그려서 어절 단위로 줄이 바뀐다.
 *
 * @param subtitle 분류·상태 같은 보조 줄. 상태를 색만으로 나타내지 않도록 글로 쓴다.
 * @param leading 제목 앞의 아이콘 같은 장식(선택).
 * @param trailing 줄 끝의 표시. 기본은 `›`이고, 진행 중인 기도는 일차 같은 글을 넘긴다. null이면 비운다.
 * @param showDivider 줄 아래에 얇은 구분선을 그린다.
 * @param onClickLabel 글만으로는 누르면 무엇이 되는지 모를 때 동작의 뜻(예: 다른 앱을 연다). 스크린 리더가 읽는다.
 */
@Composable
fun PrayerListItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = { PrayerListItemChevron() },
    enabled: Boolean = true,
    showDivider: Boolean = true,
    onClickLabel: String? = null,
) {
    val theme = OratioTheme
    val colors = theme.colors
    val lineColor = colors.line
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                if (showDivider) {
                    val stroke = OratioElevation.CardBorder.toPx()
                    drawLine(lineColor, Offset(0f, size.height - stroke / 2), Offset(size.width, size.height - stroke / 2), stroke)
                }
            }
            .defaultMinSize(minHeight = 56.dp)
            .clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .padding(vertical = theme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            OratioText(
                title,
                theme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (enabled) colors.ink else colors.inkSubtle,
            )
            if (!subtitle.isNullOrBlank()) {
                OratioText(subtitle, theme.typography.bodyMedium, color = if (enabled) colors.inkMuted else colors.inkSubtle)
            }
        }
        trailing?.invoke()
    }
}

/** 기본 끝 표시 `›`. 장식이라 스크린 리더에는 읽히지 않는다(docs/03 §6 공통). */
@Composable
private fun PrayerListItemChevron() {
    OratioText(
        text = "›",
        style = OratioTheme.typography.titleMedium,
        color = OratioTheme.colors.inkSubtle,
        modifier = Modifier.clearAndSetSemantics {},
    )
}

@Preview
@Composable
private fun PrayerListItemPreview() = OratioPreview {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        PrayerListItem("자리표시 기도", onClick = {})
        PrayerListItem("부제가 있는 자리표시 기도", onClick = {}, subtitle = "본문은 준비 중이에요")
        PrayerListItem(
            "진행 중인 자리표시 기도",
            onClick = {},
            subtitle = "직접 쓴 자리표시 설명",
            trailing = { OratioText("3일째", OratioTheme.typography.label, color = OratioTheme.colors.inkMuted) },
        )
        PrayerListItem("비활성 줄", onClick = {}, enabled = false)
    }
}

@Preview
@Composable
private fun PrayerListItemDarkPreview() = OratioPreview(darkTheme = true) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        PrayerListItem("다크 테마의 줄", onClick = {}, subtitle = "직접 쓴 자리표시 부제예요")
        PrayerListItem("한국어 줄바꿈을 확인하려고 일부러 아주 길게 써 놓은 자리표시 기도 이름이에요", onClick = {})
    }
}
