package io.github.sooppark.oratio.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Colour roles of the current theme (docs/03 §2).
 *
 * Slots are **roles**, not raw tokens: in high-contrast mode (§2-6) each neutral role is filled
 * with the next darker token — [inkMuted] holds ink, [inkSubtle] holds inkMuted, [line] holds
 * inkSubtle — while the accent set stays the same. Use them as follows:
 * - [ink] / [inkMuted]: text (≥ 4.5:1 on every paper surface).
 * - [inkSubtle]: disabled state and interactive boundaries only (≥ 3:1) — never hint/body text.
 * - [line]: decorative dividers only.
 * - [accent] text: never on [paperSunken] in light mode (Rose/Gold fall below 4.5:1, §2-4).
 * - [accentContainer]: barely distinguishable from paper (1.11–1.17:1) — always pair a selected
 *   container with an icon or text.
 *
 * Instances come from [oratioColors]; the values are covered by the contrast tests of §2-5.
 */
@Immutable
class OratioColors internal constructor(
    val paper: Color,
    val paperRaised: Color,
    val paperSunken: Color,
    val line: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val isDark: Boolean,
    val isHighContrast: Boolean,
)

/**
 * Builds the colour roles for [accent] in light or dark mode, optionally in high-contrast mode.
 *
 * The accent set follows docs/03 §2-3 and introduces no new hex values:
 * - onAccent = paperRaised (light) / paper (dark)
 * - accentContainer = container (light) / paperRaised (dark — no tinted surface at night)
 * - onAccentContainer = ink (light) / accent (dark)
 */
fun oratioColors(
    accent: OratioAccent,
    darkTheme: Boolean,
    highContrast: Boolean = false,
): OratioColors {
    val neutrals = ColorTokens.neutrals(darkTheme)
    val tokens = ColorTokens.accent(accent)
    val accentColor = if (darkTheme) tokens.accentDark else tokens.accentLight
    return OratioColors(
        paper = neutrals.paper,
        paperRaised = neutrals.paperRaised,
        paperSunken = neutrals.paperSunken,
        line = if (highContrast) neutrals.inkSubtle else neutrals.line,
        ink = neutrals.ink,
        inkMuted = if (highContrast) neutrals.ink else neutrals.inkMuted,
        inkSubtle = if (highContrast) neutrals.inkMuted else neutrals.inkSubtle,
        accent = accentColor,
        onAccent = if (darkTheme) neutrals.paper else neutrals.paperRaised,
        accentContainer = if (darkTheme) neutrals.paperRaised else tokens.containerLight,
        onAccentContainer = if (darkTheme) accentColor else neutrals.ink,
        isDark = darkTheme,
        isHighContrast = highContrast,
    )
}
