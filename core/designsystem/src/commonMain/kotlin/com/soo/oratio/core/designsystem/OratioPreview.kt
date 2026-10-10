package com.soo.oratio.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 모든 `@Preview`의 틀(CLAUDE.md "Compose UI 규칙", docs/03 §9): 종이 위에 앱 테마를 씌워
 * 미리보기가 앱처럼 보이게 한다. 미리보기에는 가짜 상태만 넘긴다. ViewModel, 저장소, 네트워크는 쓰지 않는다.
 *
 * ```
 * @Preview
 * @Composable
 * private fun FooPreview() = OratioPreview { Foo(state = sample) }
 * ```
 *
 * Android Studio는 Android 대상에서 미리보기를 그린다(Compose Multiplatform은 iOS 미리보기를 그리지 않는다).
 */
@Composable
fun OratioPreview(
    accent: OratioAccent = OratioAccent.Green,
    darkTheme: Boolean = false,
    highContrast: Boolean = false,
    prayerScale: Float = PrayerScale.DEFAULT,
    content: @Composable () -> Unit,
) {
    OratioTheme(accent = accent, darkTheme = darkTheme, highContrast = highContrast, prayerScale = prayerScale, reduceMotion = true) {
        Box(Modifier.background(OratioTheme.colors.paper)) { content() }
    }
}
