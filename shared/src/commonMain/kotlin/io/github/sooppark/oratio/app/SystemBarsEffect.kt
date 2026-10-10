package io.github.sooppark.oratio.app

import androidx.compose.runtime.Composable
import io.github.sooppark.oratio.core.data.settings.ThemeMode

/**
 * 앱의 테마 모드가 기기 설정과 다를 때도 포함해 시스템 바를 앱 테마에 맞춘다
 * (docs/06 §6-1). 해결된 테마 안쪽 루트에서 한 번 호출한다.
 *
 * - Android: [darkTheme]에 맞는 아이콘의 투명 바로 edge-to-edge를 다시 적용한다.
 *   (MainActivity의 첫 호출은 시스템 설정을 써서 이것이 실행되기 전 프레임을 메운다.)
 * - iOS: [themeMode]로 창의 `overrideUserInterfaceStyle`을 정하고 상태 표시줄이 그것을 따른다.
 *   [ThemeMode.SYSTEM]은 지정하지 않고 둔다 — 덮어쓰면 `isSystemInDarkTheme()`가
 *   기기 설정이 아니라 덮어쓴 값을 보고하게 된다.
 */
@Composable
internal expect fun SystemBarsEffect(themeMode: ThemeMode, darkTheme: Boolean)
