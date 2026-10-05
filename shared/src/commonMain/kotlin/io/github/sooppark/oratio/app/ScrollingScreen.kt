package io.github.sooppark.oratio.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.component.OratioTopBar

/**
 * A screen of the shell: [OratioTopBar] (it pads the status bar) over a vertically scrolling
 * column with the screen margins, on paper. The bar's divider appears once the content scrolls
 * under it; children are [verticalSpacing] apart. The bottom inset belongs to the tab bar, so it
 * is not padded here.
 *
 * A plain scrolling Column, not a lazy list: screens are short, and lazy lists make iOS
 * VoiceOver read too much (CMP-10735).
 */
@Composable
internal fun ScrollingScreen(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    verticalSpacing: Dp = OratioTheme.spacing.md,
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = OratioTheme
    val scroll = rememberScrollState()
    // Derived, so scrolling recomposes only when the divider appears or disappears.
    val scrolled by remember(scroll) { derivedStateOf { scroll.value > 0 } }
    Column(modifier.fillMaxSize().background(theme.colors.paper)) {
        OratioTopBar(title = title, onBack = onBack, showDivider = scrolled)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scroll)
                .padding(horizontal = theme.spacing.screenHorizontal)
                .padding(top = theme.spacing.xs, bottom = theme.spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            content = content,
        )
    }
}
