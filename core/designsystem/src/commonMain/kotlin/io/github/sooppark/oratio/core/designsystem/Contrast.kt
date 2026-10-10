package io.github.sooppark.oratio.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * 불투명한 색의 WCAG 2.x 상대 휘도이며 0.0(검정)–1.0(흰색) 범위다.
 *
 * 먼저 색을 sRGB로 바꾸고, 채널은 0.04045 임계값으로 선형화한다.
 */
fun relativeLuminance(color: Color): Double {
    require(color.alpha == 1f) { "Contrast is only defined for opaque colours: $color" }
    val srgb = color.convert(ColorSpaces.Srgb)
    return 0.2126 * linearize(srgb.red) + 0.7152 * linearize(srgb.green) + 0.0722 * linearize(srgb.blue)
}

/**
 * 불투명한 두 색 사이의 WCAG 2.x 대비 `(L1 + 0.05) / (L2 + 0.05)`이며 L1이 더 밝은 쪽이다.
 * 대칭이며 1.0(같은 색)에서 21.0(흰색 위의 검정)까지다.
 */
fun contrastRatio(a: Color, b: Color): Double {
    val la = relativeLuminance(a)
    val lb = relativeLuminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
}

private fun linearize(channel: Float): Double {
    val c = channel.toDouble()
    return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
}
