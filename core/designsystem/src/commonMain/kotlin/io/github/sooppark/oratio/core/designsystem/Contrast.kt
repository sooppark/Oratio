package io.github.sooppark.oratio.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * WCAG 2.x relative luminance of an opaque colour, in 0.0 (black) .. 1.0 (white).
 *
 * The colour is converted to sRGB first; channels are linearised with the 0.04045 threshold.
 */
fun relativeLuminance(color: Color): Double {
    require(color.alpha == 1f) { "Contrast is only defined for opaque colours: $color" }
    val srgb = color.convert(ColorSpaces.Srgb)
    return 0.2126 * linearize(srgb.red) + 0.7152 * linearize(srgb.green) + 0.0722 * linearize(srgb.blue)
}

/**
 * WCAG 2.x contrast ratio `(L1 + 0.05) / (L2 + 0.05)` between two opaque colours, where L1 is the
 * lighter one. Symmetric; ranges from 1.0 (same colour) to 21.0 (black on white).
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
