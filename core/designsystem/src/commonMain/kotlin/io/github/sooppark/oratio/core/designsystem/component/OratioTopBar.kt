package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * 선택적인 뒤로 가기 버튼이 있는 화면 제목 바(docs/03 §6-11)이며 종이 배경 위에 둔다.
 *
 * 제목(titleLarge)은 제목 노드이고, 큰 글자에서는 잘리지 않고 여러 줄로 줄바꿈된다.
 * 뒤로 가기 버튼은 [backLabel]로 안내되는 48dp 버튼이다.
 *
 * @param showDivider 아래쪽에 선 구분선을 그린다(예: 내용이 그 아래로 스크롤될 때).
 * @param windowInsets 바 안쪽 여백이며 배경이 상태 바 아래까지 닿게 한다.
 * @param actions 뒤쪽 버튼들. [OratioTopBarAction]을 쓴다.
 */
@Composable
fun OratioTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backLabel: String = "뒤로",
    showDivider: Boolean = false,
    windowInsets: WindowInsets = WindowInsets.statusBars,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val theme = OratioTheme
    val colors = theme.colors
    Column(modifier.fillMaxWidth().background(colors.paper)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                .defaultMinSize(minHeight = 56.dp)
                .padding(start = if (onBack != null) theme.spacing.xxs else theme.spacing.screenHorizontal, end = theme.spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) OratioTopBarAction(OratioIcon.Back, backLabel, onBack)
            OratioText(
                text = title,
                style = theme.typography.titleLarge,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (onBack != null) theme.spacing.xxs else 0.dp, end = theme.spacing.md)
                    .padding(vertical = theme.spacing.xs)
                    .semantics { heading() },
            )
            actions()
        }
        if (showDivider) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
    }
}

/** 상단 바의 아이콘 버튼(뒤로 가기, 바 오른쪽 동작): 48dp 터치 영역, 스크린 리더는 [label]을 읽는다. */
@Composable
fun OratioTopBarAction(icon: OratioIcon, label: String, onClick: () -> Unit) {
    val theme = OratioTheme
    Box(
        modifier = Modifier
            .size(theme.spacing.minTouchTarget)
            .clip(theme.shapes.pill)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        OratioIconImage(icon, contentDescription = null)
    }
}

@Preview
@Composable
private fun OratioTopBarPreview() = OratioPreview {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OratioTopBar(title = "뒤로 가기가 있는 막대", onBack = {}, showDivider = true)
        OratioTopBar(title = "제목만 있는 막대")
        OratioTopBar(title = "오른쪽 동작이 있는 막대") { OratioTopBarAction(OratioIcon.Settings, "설정", onClick = {}) }
    }
}

@Preview
@Composable
private fun OratioTopBarDarkPreview() = OratioPreview(darkTheme = true) {
    OratioTopBar(title = "다크 테마", onBack = {}, showDivider = true)
}
