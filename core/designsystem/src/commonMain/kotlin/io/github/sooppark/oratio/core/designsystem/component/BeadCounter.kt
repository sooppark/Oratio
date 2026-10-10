package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.OratioPreview
import io.github.sooppark.oratio.core.designsystem.OratioText
import io.github.sooppark.oratio.core.designsystem.OratioTheme

/** [BeadCounter] 띠에 있는 알의 모양이며, 실제 묵주처럼 보인다. */
enum class BeadShape { Cross, Large, Small, Medal }

/** 이미 바쳤거나, 지금 손가락 아래에 있거나, 아직 남아 있다. 색만이 아니라 크기와 채움으로도 구별한다. */
enum class BeadMark { Done, Current, Upcoming }

@Immutable
data class BeadStripItem(val shape: BeadShape, val mark: BeadMark)

/**
 * 화면 전체를 차지하는 알 세기(docs/03 §6-5, F2 묵주기도): 컴포저블 전체가 알 하나씩 넘기는 버튼 하나라서
 * 보지 않고도 쓸 수 있다. 크기는 호출하는 쪽이 정한다(기도 화면은 창의 나머지를,
 * 카탈로그는 고정 높이를 준다).
 *
 * 위에서 아래로 [eyebrow](신비의 묶음), [title](시작 / 2단 / 마침, 기도문 표시 크기),
 * [position](4번째 알), 현재 구간의 [beads] 띠, 이 알에서 바치는 [prayers]와 함께 [prayersLabel]
 * (이름만, 한 줄에 하나), [hint]를 보여 준다.
 *
 * - 눌림 표시도 애니메이션도 없다. 탭할 때마다 번쩍이면 밤에 차분하지 않고,
 *   바뀌는 띠와 위치가 곧 시각적 피드백이다(동작 줄이기에서 줄일 것이 없다).
 * - 내용은 화면에 맞지 않을 때(아주 큰 글자)만 스크롤된다. 그 밖에는 스크롤을 꺼서,
 *   조금 미끄러진 탭도 스크롤로 취급되지 않고 그대로 세어진다.
 *
 * 접근성: Button 역할의 노드 하나이며 라벨은 [advanceLabel]("다음 알"), 상태 설명은
 * [stateDescription](위치와 기도, 또는 안내)이다. [stateDescription]이 바뀔 때마다 안내된다.
 * 기본은 이 노드가 polite 라이브 리전이고(iOS: "다음 알, {상태}"), [announce]가 있으면
 * 그 함수가 대신 읽는다. 동작은 [advanceActionLabel]로 읽힌다.
 * 보이는 글과 띠는 따로 읽지 않는다.
 *
 * @param announce 새 [stateDescription]마다 읽어 준다(첫 번째는 제외하며, 그것은 알 세기에
 *   초점이 갈 때 읽힌다). 라이브 리전의 변경을 모두 읽지 않는 스크린 리더용이다.
 *   TalkBack은 같은 노드의 반복된 변경을 일정 간격으로만 읽으므로 Android에서는 라이브
 *   리전이 알 두 개에 한 번만 읽혔다(docs/09 §5-1). 이것을 지정하면 노드는 라이브 리전이 아니므로
 *   같은 변경이 두 번 읽히지 않는다.
 * @param contentPadding 스크롤되는 내용 안쪽 여백(기도 화면은 내비게이션 바 인셋을 넘겨,
 *   탭 영역은 화면 가장자리까지 닿고 글은 그 위에 머문다).
 */
@Composable
fun BeadCounter(
    eyebrow: String,
    title: String,
    position: String,
    prayersLabel: String,
    prayers: List<String>,
    beads: List<BeadStripItem>,
    stateDescription: String,
    onAdvance: () -> Unit,
    modifier: Modifier = Modifier,
    advanceLabel: String = "다음 알",
    advanceActionLabel: String = "다음 알로 넘기기",
    hint: String? = null,
    announce: ((String) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val theme = OratioTheme
    val colors = theme.colors
    val typography = theme.typography
    val scroll = rememberScrollState()
    val announced = remember { AnnouncedState(stateDescription) }
    SideEffect {
        if (stateDescription != announced.value) {
            announced.value = stateDescription
            announce?.invoke(stateDescription)
        }
    }
    Column(
        modifier = modifier
            .background(colors.paper)
            // 안쪽 modifier의 시맨틱스(clickable의 것)는 지우고, 이 노드가 버튼이다.
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = advanceLabel
                this.stateDescription = stateDescription
                if (announce == null) liveRegion = LiveRegionMode.Polite
                onClick(label = advanceActionLabel) {
                    onAdvance()
                    true
                }
            }
            .clickable(interactionSource = null, indication = null, onClick = onAdvance)
            .verticalScroll(scroll, enabled = scroll.canScrollForward || scroll.canScrollBackward)
            .padding(contentPadding)
            .padding(horizontal = theme.spacing.screenHorizontal)
            .padding(top = theme.spacing.xl, bottom = theme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
    ) {
        OratioText(eyebrow, typography.label, color = colors.inkMuted)
        OratioText(title, typography.prayerDisplay)
        OratioText(position, typography.titleMedium)
        BeadStrip(beads, Modifier.padding(vertical = theme.spacing.sm))
        OratioText(prayersLabel, typography.rubric)
        prayers.forEach { OratioText(it, typography.prayerBody) }
        hint?.let {
            OratioText(it, typography.bodyMedium, Modifier.padding(top = theme.spacing.md), color = colors.inkMuted)
        }
    }
}

/** 마지막으로 안내했던(또는 처음 보여 준) [BeadCounter] 상태. */
private class AnnouncedState(var value: String)

/** 현재 구간의 알을 한 줄로 늘어놓는다. 장식용이다. 알 세기의 상태 설명이 같은 내용을 말한다. */
@Composable
private fun BeadStrip(beads: List<BeadStripItem>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().height(StripHeight),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        beads.forEach { Bead(it) }
    }
}

@Composable
private fun Bead(item: BeadStripItem) {
    val colors = OratioTheme.colors
    val base = when (item.shape) {
        BeadShape.Large -> 20.dp
        BeadShape.Small -> 14.dp
        BeadShape.Cross -> 20.dp
        BeadShape.Medal -> 16.dp
    }
    val current = item.mark == BeadMark.Current
    val size = if (current) base * CURRENT_SCALE else base
    val filled = item.mark != BeadMark.Upcoming
    // 현재 알 = 강조색 채움, 더 큼, accentContainer 고리. 지난 알 = 강조색 채움. 남은 알 =
    // inkSubtle 윤곽(종이 위에서 ≥ 3:1이라 띠가 계속 보인다).
    val ring = if (current) Modifier.border(3.dp, colors.accentContainer, CircleShape).padding(3.dp) else Modifier
    Box(ring, contentAlignment = Alignment.Center) {
        when (item.shape) {
            BeadShape.Cross -> CrossMark(size, filled, colors.accent, colors.inkSubtle)
            BeadShape.Medal -> Dot(size, filled, RoundedCornerShape(4.dp), colors.accent, colors.inkSubtle)
            BeadShape.Large, BeadShape.Small -> Dot(size, filled, CircleShape, colors.accent, colors.inkSubtle)
        }
    }
}

@Composable
private fun Dot(size: Dp, filled: Boolean, shape: Shape, fill: Color, outline: Color) {
    val modifier = Modifier.size(size)
    Box(if (filled) modifier.background(fill, shape) else modifier.border(1.5.dp, outline, shape))
}

/** 높이가 [height]이고 너비는 그의 60%인 라틴 십자가. */
@Composable
private fun CrossMark(height: Dp, filled: Boolean, fill: Color, outline: Color) {
    Canvas(Modifier.size(width = height * 0.6f, height = height)) {
        val stroke = if (filled) size.width * 0.34f else 1.5.dp.toPx()
        val color = if (filled) fill else outline
        val centerX = size.width / 2
        drawLine(color, Offset(centerX, 0f), Offset(centerX, size.height), stroke)
        drawLine(color, Offset(0f, size.height * 0.3f), Offset(size.width, size.height * 0.3f), stroke)
    }
}

private const val CURRENT_SCALE = 1.4f

// 현재 알(20dp × 1.4 + 양쪽 3dp 고리)이 들어갈 만큼 높다.
private val StripHeight = 36.dp

private fun previewBeads(current: Int, count: Int = 11) = List(count) { index ->
    BeadStripItem(
        shape = if (index == 0) BeadShape.Large else BeadShape.Small,
        mark = when {
            index < current -> BeadMark.Done
            index == current -> BeadMark.Current
            else -> BeadMark.Upcoming
        },
    )
}

@Composable
private fun BeadCounterPreviewBody(current: Int) {
    BeadCounter(
        eyebrow = "자리표시 신비",
        title = "1단",
        position = if (current == 0) "큰 알" else "${current}번째 알",
        prayersLabel = "지금 바칠 기도",
        prayers = listOf("기도 이름 자리표시"),
        beads = previewBeads(current),
        stateDescription = "1단 ${current}번째, 기도 이름 자리표시",
        onAdvance = {},
        hint = "화면을 누르면 다음 알로 넘어가요",
        contentPadding = PaddingValues(16.dp),
    )
}

@Preview
@Composable
private fun BeadCounterStartPreview() = OratioPreview { BeadCounterPreviewBody(current = 0) }

@Preview
@Composable
private fun BeadCounterMiddleDarkPreview() = OratioPreview(darkTheme = true) { BeadCounterPreviewBody(current = 6) }
