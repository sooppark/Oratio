package com.soo.oratio.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

/**
 * 알림과 소리 권한을 요청한다. 배지 권한은 요청하지 않는다(빨간 배지 금지, docs/02 §8-6). 이미 허용돼 있으면
 * 시스템이 묻지 않고 곧바로 true를 주고, 이미 거부했다면 묻지 않고 false를 준다. 결과는 컴포지션의 메인
 * 스레드에서 [onResult]로 알린다. 요청이 돌아오기 전에 화면이 사라지면 결과를 버린다 — 앱이 돌아올 때
 * 권한을 다시 읽는다.
 */
@Composable
internal actual fun rememberNotificationPermissionRequest(onResult: (allowed: Boolean) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    // 응답은 한참 뒤에 오므로 요청을 시작할 때의 콜백이 아니라 그때의 최신 콜백을 부른다.
    val currentOnResult by rememberUpdatedState(onResult)
    return remember(scope) {
        val request: () -> Unit = { scope.launch { currentOnResult(requestAuthorization()) } }
        request
    }
}

private suspend fun requestAuthorization(): Boolean = suspendCancellableCoroutine { continuation ->
    UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
        UNAuthorizationOptionAlert or UNAuthorizationOptionSound,
    ) { granted, _ -> if (continuation.isActive) continuation.resume(granted) }
}
