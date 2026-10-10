package io.github.sooppark.oratio.app

import androidx.compose.runtime.Composable

/**
 * 시스템이 앱에 동작 줄이기를 요청하는지 — Android: 애니메이션 제거(animator
 * duration scale 0, 접근성 › 애니메이션 삭제로 설정), iOS: 동작 줄이기(Reduce Motion).
 * 앱이 재개될 때마다 다시 읽어서 시스템 설정 변경이 돌아왔을 때 적용된다.
 * 켜져 있으면 화면 전환과 테마 색 변화가 즉시 일어난다(docs/03 §3-5).
 */
@Composable
internal expect fun rememberReduceMotion(): Boolean
