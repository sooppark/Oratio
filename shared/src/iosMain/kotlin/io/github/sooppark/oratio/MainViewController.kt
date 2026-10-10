package io.github.sooppark.oratio

import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import io.github.sooppark.oratio.app.iosAppGraph
import platform.UIKit.UIViewController

/**
 * iosApp의 진입점(Swift: `MainViewControllerKt.MainViewController()`).
 *
 * 키보드는 화면에 맡긴다(OratioScrollingScreen이 스크롤 부분을 키보드 위에 맞춘다). Android의
 * `adjustResize`와 같다. Compose의 기본값(FocusableAboveKeyboard)은 포커스된 입력란이 키보드 아래에
 * 있을 때마다 뷰 전체도 위로 밀어 올린다. 키보드 하나에 조정이 두 번 일어난다.
 */
fun MainViewController(): UIViewController =
    ComposeUIViewController(configure = { onFocusBehavior = OnFocusBehavior.DoNothing }) { App(iosAppGraph) }
