package com.soo.oratio.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

// M0 골격: 실제 권한 요청(POST_NOTIFICATIONS 런처)은 Android 실행기 단계에서 채운다.
@Composable
internal actual fun rememberNotificationPermissionRequest(onResult: (allowed: Boolean) -> Unit): () -> Unit =
    remember(onResult) { { onResult(true) } }
