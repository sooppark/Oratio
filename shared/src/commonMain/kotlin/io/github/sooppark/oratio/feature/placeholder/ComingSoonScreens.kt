package io.github.sooppark.oratio.feature.placeholder

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.component.EmptyState
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioButtonVariant
import io.github.sooppark.oratio.core.designsystem.component.OratioScrollingScreen

/** 함께 tab until F4 (영적 예물) arrives: an invitation to choose one's own prayers first. */
@Composable
internal fun TogetherPlaceholder(onOpenMe: () -> Unit) {
    OratioScrollingScreen(title = "함께") {
        EmptyState(
            title = "함께 기도하는 자리를 마련하고 있어요",
            message = "누군가를 위해 바친 기도를 모아 영적 예물로 전하는 공간이 곧 열려요. " +
                "먼저 매일 바치고 싶은 기도를 골라 볼까요?",
            action = {
                OratioButton("기도 목록 고르기", onClick = onOpenMe, variant = OratioButtonVariant.Secondary)
            },
        )
    }
}

@Preview
@Composable
private fun TogetherPlaceholderPreview() = OratioPreview { TogetherPlaceholder(onOpenMe = {}) }

@Preview
@Composable
private fun TogetherPlaceholderDarkPreview() = OratioPreview(darkTheme = true) { TogetherPlaceholder(onOpenMe = {}) }
