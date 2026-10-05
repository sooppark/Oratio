package io.github.sooppark.oratio.app

import androidx.compose.runtime.Composable

/**
 * Whether the system asks apps to reduce motion — Android: animations removed (animator
 * duration scale 0, set by 접근성 › 애니메이션 삭제); iOS: 동작 줄이기 (Reduce Motion).
 * Read again whenever the app resumes, so a change in the system settings applies on return.
 * With it on, screen transitions and theme colour changes are instant (docs/03 §3-5).
 */
@Composable
internal expect fun rememberReduceMotion(): Boolean
