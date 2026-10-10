package io.github.sooppark.oratio.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.component.OratioSectionHeader
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// DesignCatalog 전용 부품이다. 제품 컴포넌트는 `component` 패키지에 둔다(docs/03 §6).
// 모든 글은 OratioText를 거치므로 한국어는 어절 사이에서만 줄바꿈된다(docs/03 §4-4).

@Composable
internal fun SectionTitle(title: String) {
    OratioSectionHeader(title, Modifier.padding(top = OratioTheme.spacing.md))
}

@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    OratioText(text, theme.typography.caption, modifier, color = theme.colors.inkMuted)
}

/**
 * −/+ 스테퍼이며 버튼은 48dp다. 값 노드가 "라벨 값"을 가지고 바뀔 때마다 읽히고,
 * 보이는 라벨은 두 번 읽히지 않도록 시맨틱스에서 뺀다.
 */
@Composable
internal fun Stepper(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val theme = OratioTheme
    Row(
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = theme.spacing.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        OratioText(
            text = label,
            style = theme.typography.bodyLarge,
            modifier = Modifier.weight(1f).clearAndSetSemantics {},
        )
        StepButton(symbol = "−", description = "$label 줄이기", enabled = canDecrease, onClick = onDecrease)
        OratioText(
            text = valueText,
            style = theme.typography.titleMedium,
            modifier = Modifier
                .widthIn(min = 64.dp)
                .semantics {
                    contentDescription = "$label $valueText"
                    liveRegion = LiveRegionMode.Polite
                },
        )
        StepButton(symbol = "+", description = "$label 키우기", enabled = canIncrease, onClick = onIncrease)
    }
}

@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val theme = OratioTheme
    val colors = theme.colors
    // 비활성 글자는 inkSubtle을 쓴다(WCAG 1.4.3의 비활성 컴포넌트 예외, §2-4).
    val content = if (enabled) colors.ink else colors.inkSubtle
    Box(
        modifier = Modifier
            .sizeIn(minWidth = theme.spacing.minTouchTarget, minHeight = theme.spacing.minTouchTarget)
            .border(1.dp, colors.inkSubtle, theme.shapes.small)
            .background(colors.paperRaised, theme.shapes.small)
            // clickable은 자손을 버튼 노드로 합치므로 description이 유일한 라벨이다.
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        // 기호는 시각 요소일 뿐이고, 버튼은 [description]만으로 읽힌다(docs/06 §6-7).
        OratioText(symbol, theme.typography.titleLarge, Modifier.clearAndSetSemantics {}, color = content)
    }
}

/** 글자가 아닌 경계(inkSubtle ≥ 3:1)를 가진 색 사각형이며, 종이색 견본도 보이게 한다. */
@Composable
internal fun Swatch(color: Color, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    Box(modifier.size(40.dp).background(color, theme.shapes.small).border(1.dp, theme.colors.inkSubtle, theme.shapes.small))
}

/** [surface] 위에 [content] 색 글자를 그린 채워진 견본이며, 대비를 함께 적는다. */
@Composable
internal fun ContrastSample(text: String, content: Color, surface: Color, modifier: Modifier = Modifier) {
    val theme = OratioTheme
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .background(surface, theme.shapes.small)
            .border(1.dp, theme.colors.inkSubtle, theme.shapes.small)
            .padding(horizontal = theme.spacing.sm, vertical = theme.spacing.xs),
        contentAlignment = Alignment.CenterStart,
    ) {
        OratioText("$text ${formatRatio(contrastRatio(content, surface))}", theme.typography.label, color = content)
    }
}

/** 불투명한 색의 "#RRGGBB" 문자열. */
internal fun Color.hex(): String =
    "#" + (toArgb() and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')

/** 소수 둘째 자리까지 적은 "14.17:1" 문자열. */
internal fun formatRatio(ratio: Double): String {
    val hundredths = (ratio * 100).roundToLong()
    return "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}:1"
}

/** 소수 첫째 자리까지 적은 "20.0" 문자열. */
internal fun formatOneDecimal(value: Float): String {
    val tenths = (value * 10).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}
