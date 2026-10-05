package io.github.sooppark.oratio.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The frame of every `@Preview` (CLAUDE.md "Compose UI 규칙", docs/03 §9): the app theme on paper,
 * so a preview looks like the app. Previews pass fake state only — no ViewModel, storage or network.
 *
 * ```
 * @Preview
 * @Composable
 * private fun FooPreview() = OratioPreview { Foo(state = sample) }
 * ```
 *
 * Android Studio renders previews on the Android target (Compose Multiplatform does not render iOS previews).
 */
@Composable
fun OratioPreview(
    accent: OratioAccent = OratioAccent.Green,
    darkTheme: Boolean = false,
    highContrast: Boolean = false,
    content: @Composable () -> Unit,
) {
    OratioTheme(accent = accent, darkTheme = darkTheme, highContrast = highContrast, reduceMotion = true) {
        Box(Modifier.background(OratioTheme.colors.paper)) { content() }
    }
}
