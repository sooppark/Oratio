package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fitInside
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.WindowInsetsRulers
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/**
 * A screen of the shell (docs/03 §6-17): [OratioTopBar] (it pads the status bar) over a vertically scrolling
 * column with the screen margins, on paper. The bar's divider appears once the content scrolls
 * under it; children are [verticalSpacing] apart. The bottom inset belongs to the tab bar, so it
 * is not padded here.
 *
 * A plain scrolling Column, not a lazy list: screens are short, and lazy lists make iOS
 * VoiceOver read too much (CMP-10735).
 *
 * The keyboard (F3's forms): the scrolling part ends where the keyboard begins
 * ([WindowInsetsRulers.Ime], so the tab bar under the screen is not counted twice), so the end of
 * the form — its button — can always be scrolled into view, and a focused field that the keyboard
 * would cover is scrolled up into view. A tap that nothing on the screen takes (a heading, a gap)
 * clears focus, which closes the keyboard: the iOS number pad has no key for that. Both platforms
 * leave the keyboard to this screen — Android `adjustResize`, iOS `OnFocusBehavior.DoNothing`.
 */
@Composable
fun OratioScrollingScreen(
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
    val focusManager = LocalFocusManager.current
    Column(modifier.fillMaxSize().background(theme.colors.paper)) {
        OratioTopBar(title = title, onBack = onBack, showDivider = scrolled)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .fitInside(WindowInsetsRulers.Ime.current)
                .clearFocusOnTap(focusManager)
                .verticalScroll(scroll)
                .padding(horizontal = theme.spacing.screenHorizontal)
                .padding(top = theme.spacing.xs, bottom = theme.spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            content = content,
        )
    }
}

/** Clears focus on a tap that no child consumed (children's clickables and text fields take theirs). */
private fun Modifier.clearFocusOnTap(focusManager: FocusManager): Modifier =
    pointerInput(focusManager) { detectTapGestures(onTap = { focusManager.clearFocus() }) }

@Preview
@Composable
private fun OratioScrollingScreenPreview() = OratioPreview {
    OratioScrollingScreen(title = "화면 제목", onBack = {}) {
        repeat(3) { OratioText("${it + 1}번째 줄 — 직접 쓴 자리표시 내용이에요.", OratioTheme.typography.bodyLarge) }
    }
}

@Preview
@Composable
private fun OratioScrollingScreenDarkPreview() = OratioPreview(darkTheme = true) {
    OratioScrollingScreen(title = "다크 화면") {
        OratioText("뒤로 가기 없이 제목만 있는 화면이에요.", OratioTheme.typography.bodyLarge)
    }
}
