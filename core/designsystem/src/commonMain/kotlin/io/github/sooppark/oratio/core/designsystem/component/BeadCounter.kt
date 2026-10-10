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

/** The shape of a bead in the [BeadCounter] strip, as on a physical rosary. */
enum class BeadShape { Cross, Large, Small, Medal }

/** Prayed, under the finger now, or still ahead. Told apart by size and fill, not by colour alone. */
enum class BeadMark { Done, Current, Upcoming }

@Immutable
data class BeadStripItem(val shape: BeadShape, val mark: BeadMark)

/**
 * Full-area bead counter (docs/03 §6-5, F2 묵주기도): the whole composable is ONE button that
 * advances one bead, so it can be used without looking. The caller sizes it (the praying screen
 * gives it the rest of the window, the catalog a fixed height).
 *
 * Shows, top to bottom: [eyebrow] (the set of mysteries), [title] (시작 / 2단 / 마침, prayer
 * display size), [position] (4번째 알), a strip of the current section's [beads], [prayersLabel]
 * with the [prayers] said on this bead (names only, one per line), and [hint].
 *
 * - No press indication and no animation: a flash on every tap is not calm at night, and the
 *   changing strip and position are the visual feedback (nothing to reduce for reduce-motion).
 * - The content scrolls only when it does not fit (very large fonts). Otherwise scrolling is off,
 *   so a tap that slides a little still counts instead of being taken as a scroll.
 *
 * Accessibility: one node with the Button role, label [advanceLabel] ("다음 알") and
 * [stateDescription] (the position and prayers, or an announcement). Every change of
 * [stateDescription] is announced: by default the node is a polite live region (iOS: "다음 알,
 * {state}"); with [announce], that function speaks it instead. Its action is read as
 * [advanceActionLabel]. The visible texts and the strip are not read separately.
 *
 * @param announce speaks each new [stateDescription] (not the first one, which is read when the
 *   counter is focused). For a screen reader that does not read every change of a live region:
 *   TalkBack reads repeated changes of the same node at most every so often, so on Android a live
 *   region was read only every other bead (docs/09 §5-1). When set, the node is not a live region,
 *   so the change is not read twice.
 * @param contentPadding padding inside the scrolling content (the praying screen passes the
 *   navigation-bar inset so the tap area reaches the screen edge but the text stays above it).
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
            // Inner modifiers' semantics (the clickable's) are cleared; this node is the button.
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

/** The last [BeadCounter] state that was announced (or shown first). */
private class AnnouncedState(var value: String)

/** The current section's beads in a row. Decorative: the counter's state description says the same. */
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
    // Current = accent fill, larger, with an accentContainer ring; done = accent fill; upcoming = an
    // inkSubtle outline (≥ 3:1 against paper, so the strip stays visible).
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

/** A Latin cross, [height] tall and 60% as wide. */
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

// Tall enough for the current bead (20dp × 1.4 + the 3dp ring on both sides).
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
