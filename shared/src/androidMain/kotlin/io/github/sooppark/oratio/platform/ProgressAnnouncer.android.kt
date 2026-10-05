package io.github.sooppark.oratio.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

@Composable
internal actual fun rememberProgressAnnouncer(): ((String) -> Unit)? {
    val view = LocalView.current
    // Deprecated in API 36 in favour of live regions, which are what TalkBack rate-limits here.
    @Suppress("DEPRECATION")
    return remember(view) { { text -> view.announceForAccessibility(text) } }
}
