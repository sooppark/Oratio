package io.github.sooppark.oratio

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Entry point for iosApp (Swift: `MainViewControllerKt.MainViewController()`). */
fun MainViewController(): UIViewController = ComposeUIViewController { App() }
