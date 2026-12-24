package com.soo.oratio.platform

import androidx.compose.runtime.Composable

/**
 * 알림 권한 요청을 시작하는 함수를 돌려준다. 결과(허용 여부)는 [onResult]로 온다. 이미 허용돼 있거나 요청이
 * 필요 없는 환경(Android 12 이하)이면 곧바로 true를 알린다. 권한은 사용자가 알림을 켤 때만 요청한다 —
 * 첫 실행에는 부르지 않는다(docs/02 §8-6).
 *
 * Android는 Activity 결과 계약이 필요해 컴포저블로 만든다(KeepScreenOn과 같은 expect/actual 패턴).
 */
@Composable
internal expect fun rememberNotificationPermissionRequest(onResult: (allowed: Boolean) -> Unit): () -> Unit
