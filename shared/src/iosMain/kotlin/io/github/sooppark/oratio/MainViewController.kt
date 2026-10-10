package io.github.sooppark.oratio

import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import io.github.sooppark.oratio.app.iosAppGraph
import platform.UIKit.UIViewController

/**
 * Entry point for iosApp (Swift: `MainViewControllerKt.MainViewController()`).
 *
 * The keyboard is left to the screens (OratioScrollingScreen fits its scrolling part above it), as on
 * Android with `adjustResize`. Compose's default (FocusableAboveKeyboard) would also shift the whole
 * view up whenever a focused field is under the keyboard: two adjustments for one keyboard.
 */
fun MainViewController(): UIViewController =
    ComposeUIViewController(configure = { onFocusBehavior = OnFocusBehavior.DoNothing }) { App(iosAppGraph) }
