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
        // 기기 확인을 위한 시뮬레이터 증거(유휴 타이머 자체는 거기서 관찰할 수 없다).
        if (Platform.isDebugBinary) println("Oratio keepScreenOn=$on")
    }
}
