package com.soo.oratio.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soo.oratio.core.designsystem.OratioPreview
import com.soo.oratio.core.designsystem.OratioText
import com.soo.oratio.core.designsystem.OratioTheme

/**
 * 시각 입력(docs/03 §6-21): "오후 8시 30분" 한 줄과 시·분을 각각 줄이고 늘리는 버튼 네 개다. 자판이 없어서
 * iOS 숫자 자판을 닫지 못하던 문제(F3)를 피하고 스크린 리더로도 쉽게 맞춘다. 하루 안의 분([minutesOfDay],
 * 0..1439)만 다루므로 기능의 도메인 타입을 모른다.
 *
 * 시는 한 시간씩이고 23시 다음은 0시로 돈다. 분은 [MINUTE_STEP]분씩이고 59분을 넘으면 같은 시의 0분으로 돈다
 * (시가 함께 바뀌지 않는다).
 *
 * 접근성: 값 노드가 "[label] 오후 8시 30분"으로 읽히고 바뀔 때마다 다시 읽힌다. 버튼은 "[label] 시 줄이기"처럼
 * 라벨을 붙여 읽는다(한 화면에 시각 입력이 여럿일 수 있다). 버튼은 48dp, 글자가 커지면 줄이 바뀐다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OratioTimeStepper(
    label: String,
    minutesOfDay: Int,
    onMinutesOfDayChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val theme = OratioTheme
    val minutes = minutesOfDay.coerceIn(0, MINUTES_PER_DAY - 1)
    val text = formatKoreanTime(minutes)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
        OratioText(
            text = text,
            style = theme.typography.titleMedium,
            color = if (enabled) theme.colors.ink else theme.colors.inkSubtle,
            modifier = Modifier.semantics {
                contentDescription = "$label $text"
                liveRegion = LiveRegionMode.Polite
            },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            StepPair("시", label, enabled, onDown = { onMinutesOfDayChange(stepHour(minutes, -1)) }, onUp = { onMinutesOfDayChange(stepHour(minutes, +1)) })
            StepPair("분", label, enabled, onDown = { onMinutesOfDayChange(stepMinute(minutes, -1)) }, onUp = { onMinutesOfDayChange(stepMinute(minutes, +1)) })
        }
    }
}

/** "시" 또는 "분" 이름 옆의 −/+ 버튼 한 쌍. 이름 글자는 낭독에서 빼고 버튼 설명이 대신 읽는다. */
@Composable
private fun StepPair(unit: String, label: String, enabled: Boolean, onDown: () -> Unit, onUp: () -> Unit) {
    val theme = OratioTheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs)) {
        OratioText(
            text = unit,
            style = theme.typography.bodyLarge,
            color = if (enabled) theme.colors.ink else theme.colors.inkSubtle,
            modifier = Modifier.clearAndSetSemantics {},
        )
        OratioStepButton("−", "$label $unit 줄이기", onClick = onDown, enabled = enabled)
        OratioStepButton("+", "$label $unit 늘리기", onClick = onUp, enabled = enabled)
    }
}

/** 분 버튼이 한 번에 움직이는 크기. */
internal const val MINUTE_STEP = 5

private const val MINUTES_PER_DAY = 24 * 60

/** 하루 안의 분을 "오후 8시 30분"으로. 0분이면 "오후 8시"이고, 0시는 "오전 12시", 12시는 "오후 12시"다. */
internal fun formatKoreanTime(minutesOfDay: Int): String {
    val minutes = minutesOfDay.coerceIn(0, MINUTES_PER_DAY - 1)
    val hour = minutes / 60
    val minute = minutes % 60
    val period = if (hour < 12) "오전" else "오후"
    val clock = if (hour % 12 == 0) 12 else hour % 12
    return if (minute == 0) "$period ${clock}시" else "$period ${clock}시 ${minute}분"
}

/** 시를 [delta]시간 옮긴다. 분은 그대로이고 0..23 안에서 돈다(23시 + 1 = 0시). */
internal fun stepHour(minutesOfDay: Int, delta: Int): Int {
    val hour = (minutesOfDay / 60 + delta).mod(24)
    return hour * 60 + minutesOfDay % 60
}

/** 분을 [delta]단계([MINUTE_STEP]분씩) 옮긴다. 시는 그대로이고 0..59 안에서 돈다(55분 + 1 = 같은 시의 0분). */
internal fun stepMinute(minutesOfDay: Int, delta: Int): Int {
    val minute = (minutesOfDay % 60 + delta * MINUTE_STEP).mod(60)
    return minutesOfDay / 60 * 60 + minute
}

@Preview
@Composable
private fun OratioTimeStepperPreview() = OratioPreview {
    var minutes by remember { mutableIntStateOf(20 * 60 + 30) }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OratioTimeStepper("묵주기도 알림 시각", minutes, { minutes = it })
        OratioTimeStepper("비활성 예시", 6 * 60, {}, enabled = false)
    }
}

@Preview
@Composable
private fun OratioTimeStepperDarkPreview() = OratioPreview(darkTheme = true) {
    OratioTimeStepper("묵주기도 알림 시각", 23 * 60 + 5, {}, modifier = Modifier.padding(16.dp))
}
