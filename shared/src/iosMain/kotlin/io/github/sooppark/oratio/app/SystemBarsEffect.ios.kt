package io.github.sooppark.oratio.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.uikit.LocalUIViewController
import io.github.sooppark.oratio.core.data.settings.ThemeMode
import platform.UIKit.UIUserInterfaceStyle

@Composable
internal actual fun SystemBarsEffect(themeMode: ThemeMode, darkTheme: Boolean) {
    val viewController = LocalUIViewController.current
    LaunchedEffect(viewController, themeMode) {
        val style = when (themeMode) {
            ThemeMode.SYSTEM -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
            ThemeMode.LIGHT -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
            ThemeMode.DARK -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
        }
        // The Compose view joins its window after the first frame.
        var window = viewController.view.window
        while (window == null) {
            withFrameNanos { }
            window = viewController.view.window
        }
        // The window, not the view controller: the status bar style comes from the root (SwiftUI) controller.
        window.overrideUserInterfaceStyle = style
    }
}
