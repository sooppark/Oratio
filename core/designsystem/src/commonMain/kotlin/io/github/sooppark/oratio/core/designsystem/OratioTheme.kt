package io.github.sooppark.oratio.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

private val DefaultColors = oratioColors(OratioAccent.Green, darkTheme = false)
private val DefaultSpacing = OratioSpacing()
private val DefaultShapes = OratioShapes()

// Colours animate on theme changes, so readers are tracked (compositionLocalOf).
private val LocalOratioColors = compositionLocalOf { DefaultColors }
private val LocalOratioTypography = compositionLocalOf {
    oratioTypography(FontFamily.Serif, FontFamily.SansSerif, DefaultColors.ink, DefaultColors.inkMuted, PrayerScale.DEFAULT)
}
private val LocalOratioSpacing = staticCompositionLocalOf { DefaultSpacing }
private val LocalOratioShapes = staticCompositionLocalOf { DefaultShapes }
private val LocalOratioPrayerScale = staticCompositionLocalOf { PrayerScale.DEFAULT }

/**
 * Oratio theme root (docs/03 §2–§5, §8). Built on Compose foundation only — no Material.
 *
 * @param accent visual accent set; `shared` maps the liturgical colour to it (docs/03 §3-1).
 * @param darkTheme night-prayer palette.
 * @param highContrast swaps neutral roles one step darker (docs/03 §2-6). Callers should turn it
 *   on by default when the system "increase contrast" setting is on.
 * @param prayerScale in-app prayer text scale, clamped to [PrayerScale.MIN]..[PrayerScale.MAX].
 * @param reduceMotion when true, colour changes apply instantly instead of animating over
 *   [OratioMotion.THEME_TRANSITION_MILLIS] (pass the system "reduce motion" setting).
 */
@Composable
fun OratioTheme(
    accent: OratioAccent,
    darkTheme: Boolean = isSystemInDarkTheme(),
    highContrast: Boolean = false,
    prayerScale: Float = PrayerScale.DEFAULT,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val target = oratioColors(accent, darkTheme, highContrast)
    val colors = if (reduceMotion) target else animateColors(target)
    val scale = PrayerScale.coerce(prayerScale)
    val serif = oratioSerifFontFamily()
    val sans = oratioSansFontFamily()
    val typography = remember(serif, sans, colors.ink, colors.inkMuted, scale) {
        oratioTypography(serif, sans, colors.ink, colors.inkMuted, scale)
    }
    CompositionLocalProvider(
        LocalOratioColors provides colors,
        LocalOratioTypography provides typography,
        LocalOratioSpacing provides DefaultSpacing,
        LocalOratioShapes provides DefaultShapes,
        LocalOratioPrayerScale provides scale,
        content = content,
    )
}

/** Accessors for the values provided by the nearest [OratioTheme]. */
object OratioTheme {
    val colors: OratioColors
        @Composable @ReadOnlyComposable
        get() = LocalOratioColors.current

    val typography: OratioTypography
        @Composable @ReadOnlyComposable
        get() = LocalOratioTypography.current

    val spacing: OratioSpacing
        @Composable @ReadOnlyComposable
        get() = LocalOratioSpacing.current

    val shapes: OratioShapes
        @Composable @ReadOnlyComposable
        get() = LocalOratioShapes.current

    /** Clamped prayer scale already applied to the prayer styles of [typography]. */
    val prayerScale: Float
        @Composable @ReadOnlyComposable
        get() = LocalOratioPrayerScale.current
}

@Composable
private fun animate(color: Color, label: String): Color {
    val value by animateColorAsState(color, tween(OratioMotion.THEME_TRANSITION_MILLIS), label = label)
    return value
}

@Composable
private fun animateColors(target: OratioColors): OratioColors =
    OratioColors(
        paper = animate(target.paper, "paper"),
        paperRaised = animate(target.paperRaised, "paperRaised"),
        paperSunken = animate(target.paperSunken, "paperSunken"),
        line = animate(target.line, "line"),
        ink = animate(target.ink, "ink"),
        inkMuted = animate(target.inkMuted, "inkMuted"),
        inkSubtle = animate(target.inkSubtle, "inkSubtle"),
        accent = animate(target.accent, "accent"),
        onAccent = animate(target.onAccent, "onAccent"),
        accentContainer = animate(target.accentContainer, "accentContainer"),
        onAccentContainer = animate(target.onAccentContainer, "onAccentContainer"),
        isDark = target.isDark,
        isHighContrast = target.isHighContrast,
    )
