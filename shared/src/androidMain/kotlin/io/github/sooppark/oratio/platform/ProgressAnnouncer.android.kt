package io.github.sooppark.oratio.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

@Composable
internal actual fun rememberProgressAnnouncer(): ((String) -> Unit)? {
    val view = LocalView.current
    // API 36에서 라이브 리전으로 대체되며 deprecated되었다. TalkBack이 여기서 속도를 제한하는 쪽이 라이브 리전이다.
    @Suppress("DEPRECATION")
    return remember(view) { { text -> view.announceForAccessibility(text) } }
}
