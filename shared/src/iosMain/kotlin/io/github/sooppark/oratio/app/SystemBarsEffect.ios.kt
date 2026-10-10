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
        // Compose 뷰는 첫 프레임 뒤에 창에 합류한다.
        var window = viewController.view.window
        while (window == null) {
            withFrameNanos { }
            window = viewController.view.window
        }
        // 뷰 컨트롤러가 아니라 창: 상태 막대 스타일은 루트(SwiftUI) 컨트롤러에서 온다.
        window.overrideUserInterfaceStyle = style
    }
}
