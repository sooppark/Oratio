package io.github.sooppark.oratio.feature.placeholder

import androidx.compose.runtime.Composable
import io.github.sooppark.oratio.app.ScrollingScreen
import io.github.sooppark.oratio.core.designsystem.component.EmptyState
import io.github.sooppark.oratio.core.designsystem.component.OratioButton
import io.github.sooppark.oratio.core.designsystem.component.OratioButtonVariant

/** 기도 tab until F2·F3 (묵주기도, 54일·9일기도) arrive: an invitation back to today's prayers. */
@Composable
internal fun PrayPlaceholder(onOpenToday: () -> Unit) {
    ScrollingScreen(title = "기도") {
        EmptyState(
            title = "묵주기도와 54일기도를 준비하고 있어요",
            message = "곧 이곳에서 묵주알을 넘기며 기도하고, 54일기도의 하루하루를 이어 갈 수 있어요. " +
                "그동안 오늘 바칠 기도부터 함께 챙겨 볼까요?",
            action = {
                OratioButton("오늘의 기도 보기", onClick = onOpenToday, variant = OratioButtonVariant.Secondary)
            },
        )
    }
}

/** 함께 tab until F4 (영적 예물) arrives: an invitation to choose one's own prayers first. */
@Composable
internal fun TogetherPlaceholder(onOpenMe: () -> Unit) {
    ScrollingScreen(title = "함께") {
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
