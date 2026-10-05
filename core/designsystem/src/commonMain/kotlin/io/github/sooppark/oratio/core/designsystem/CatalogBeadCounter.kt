package io.github.sooppark.oratio.core.designsystem

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.component.BeadCounter
import io.github.sooppark.oratio.core.designsystem.component.BeadMark
import io.github.sooppark.oratio.core.designsystem.component.BeadShape
import io.github.sooppark.oratio.core.designsystem.component.BeadStripItem

/**
 * BeadCounter in the 컴포넌트 section: one decade (a large bead and ten small ones) that a tap
 * moves through and wraps around. Strings are self-written placeholders; no prayer names or text.
 */
@Composable
internal fun BeadCounterSample() {
    val theme = OratioTheme
    var bead by rememberSaveable { mutableStateOf(0) }
    val position = if (bead == 0) "큰 알" else "${bead}번째 알"
    val strip = List(SAMPLE_BEADS) { index ->
        BeadStripItem(
            shape = if (index == 0) BeadShape.Large else BeadShape.Small,
            mark = when {
                index < bead -> BeadMark.Done
                index == bead -> BeadMark.Current
                else -> BeadMark.Upcoming
            },
        )
    }
    Column(Modifier.fillMaxWidth().padding(top = theme.spacing.xs), verticalArrangement = Arrangement.spacedBy(theme.spacing.xxs)) {
        Caption("BeadCounter — 영역 전체가 '다음 알' 버튼 하나, 위치는 라이브 영역으로 안내")
        BeadCounter(
            eyebrow = "자리표시 신비",
            title = "1단",
            position = position,
            prayersLabel = "지금 바칠 기도",
            prayers = listOf("기도 이름 자리표시"),
            beads = strip,
            stateDescription = "1단 $position, 기도 이름 자리표시",
            onAdvance = { bead = (bead + 1) % SAMPLE_BEADS },
            hint = "영역 어디든 누르면 다음 알로 넘어가요",
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .border(OratioElevation.CardBorder, theme.colors.line, theme.shapes.medium)
                .clip(theme.shapes.medium),
        )
    }
}

private const val SAMPLE_BEADS = 11
