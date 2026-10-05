package io.github.sooppark.oratio.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

@Composable
internal actual fun rememberKeepScreenOnFlag(): (Boolean) -> Unit {
    val view = LocalView.current
    return remember(view) { { on -> view.keepScreenOn = on } }
}
