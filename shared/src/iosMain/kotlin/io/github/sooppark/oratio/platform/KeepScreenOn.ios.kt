package io.github.sooppark.oratio.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIApplication
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
@Composable
internal actual fun rememberKeepScreenOnFlag(): (Boolean) -> Unit = remember {
    { on ->
        UIApplication.sharedApplication.idleTimerDisabled = on
        // Simulator evidence for the device check (the idle timer itself cannot be observed there).
        if (Platform.isDebugBinary) println("Oratio keepScreenOn=$on")
    }
}
