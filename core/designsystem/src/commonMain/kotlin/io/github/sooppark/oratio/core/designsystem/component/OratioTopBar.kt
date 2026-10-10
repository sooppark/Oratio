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
 * Screen title bar with an optional back button (docs/03 §6-11), on the paper background.
 *
 * The title (titleLarge) is a heading and wraps to more lines at large font sizes instead of
 * being cut. The back button is a 48dp button announced as [backLabel].
 *
 * @param showDivider draws the line divider at the bottom (e.g. once the content scrolls under it).
 * @param windowInsets padding inside the bar so its background reaches under the status bar.
 * @param actions trailing buttons; give each a 48dp touch target and a label.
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
            if (onBack != null) {
                Box(
                    modifier = Modifier
                        .size(theme.spacing.minTouchTarget)
                        .clip(theme.shapes.pill)
                        .clickable(role = Role.Button, onClick = onBack)
                        .semantics { contentDescription = backLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    OratioIconImage(OratioIcon.Back, contentDescription = null)
                }
            }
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

@Preview
@Composable
private fun OratioTopBarPreview() = OratioPreview {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OratioTopBar(title = "뒤로 가기가 있는 막대", onBack = {}, showDivider = true)
        OratioTopBar(title = "제목만 있는 막대")
    }
}

@Preview
@Composable
private fun OratioTopBarDarkPreview() = OratioPreview(darkTheme = true) {
    OratioTopBar(title = "다크 테마", onBack = {}, showDivider = true)
}
