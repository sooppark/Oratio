package io.github.sooppark.oratio.feature.rosary

import androidx.compose.runtime.Composable
import io.github.sooppark.oratio.feature.pray.PrayFeatureCard

/** F2's card on the 기도 home. */
@Composable
internal fun RosaryHomeCard(onOpen: () -> Unit) {
    PrayFeatureCard(
        title = "묵주기도",
        description = "화면 어디든 눌러 한 알씩 넘기고, 진동으로 단이 바뀐 것을 알 수 있어요.",
        actionLabel = "묵주기도 시작",
        onAction = onOpen,
    )
}
