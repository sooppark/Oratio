package io.github.sooppark.oratio.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.sp

/**
 * In-app prayer text scale (docs/03 §4-3). Applied on top of the system font scale to the prayer
 * styles only: prayer size = system font scale × prayer scale.
 */
object PrayerScale {
    const val MIN: Float = 0.9f
    const val MAX: Float = 2.0f
    const val DEFAULT: Float = 1.0f
    const val STEP: Float = 0.1f

    /** Clamps [scale] to [MIN]..[MAX]; NaN falls back to [DEFAULT]. */
    fun coerce(scale: Float): Float = if (scale.isNaN()) DEFAULT else scale.coerceIn(MIN, MAX)
}

/**
 * Type styles of docs/03 §4-2. Serif = Noto Serif KR, Sans = Pretendard.
 *
 * - Prayer styles ([prayerDisplay], [prayerBody], [prayerResponse], [rubric]) multiply font size
 *   and line height by the theme's prayer scale (0.9–2.0); UI styles follow the system font
 *   scale only (they are plain `sp`).
 * - Styles carry their default text colour (ink; rubric = inkMuted, which is ink in high-contrast
 *   mode) so `BasicText(text, style = …)` is readable in both themes without extra arguments.
 * - All styles are tagged `ko-KR` (screen-reader language and CJK glyph selection).
 */
@Immutable
class OratioTypography internal constructor(
    /** Serif SemiBold 28/40 — prayer title. */
    val prayerDisplay: TextStyle,
    /** Serif Regular 20/34 — prayer body. */
    val prayerBody: TextStyle,
    /** Serif SemiBold 20/34 — response (told apart by weight, never by colour alone). */
    val prayerResponse: TextStyle,
    /** Sans Regular 14/20, inkMuted — rubric inside prayer text. */
    val rubric: TextStyle,
    /** Sans SemiBold 22/30 — screen title. */
    val titleLarge: TextStyle,
    /** Sans SemiBold 18/26 — section and card title. */
    val titleMedium: TextStyle,
    /** Sans Regular 17/26 — UI body. */
    val bodyLarge: TextStyle,
    /** Sans Regular 15/22 — UI body. */
    val bodyMedium: TextStyle,
    /** Sans Medium 13/18 — buttons, chips. */
    val label: TextStyle,
    /** Sans Regular 12/16 — metadata. */
    val caption: TextStyle,
)

private val KoreanLocale = LocaleList("ko-KR")

internal fun oratioTypography(
    serif: FontFamily,
    sans: FontFamily,
    ink: Color,
    inkMuted: Color,
    prayerScale: Float,
): OratioTypography {
    val scale = PrayerScale.coerce(prayerScale)

    fun style(family: FontFamily, weight: FontWeight, size: Float, lineHeight: Float, color: Color, factor: Float) =
        TextStyle(
            color = color,
            fontSize = (size * factor).sp,
            fontWeight = weight,
            fontFamily = family,
            lineHeight = (lineHeight * factor).sp,
            localeList = KoreanLocale,
        )

    fun prayer(family: FontFamily, weight: FontWeight, size: Float, lineHeight: Float, color: Color = ink) =
        style(family, weight, size, lineHeight, color, scale)

    fun ui(weight: FontWeight, size: Float, lineHeight: Float) =
        style(sans, weight, size, lineHeight, ink, factor = 1f)

    return OratioTypography(
        prayerDisplay = prayer(serif, FontWeight.SemiBold, 28f, 40f),
        prayerBody = prayer(serif, FontWeight.Normal, 20f, 34f),
        prayerResponse = prayer(serif, FontWeight.SemiBold, 20f, 34f),
        rubric = prayer(sans, FontWeight.Normal, 14f, 20f, color = inkMuted),
        titleLarge = ui(FontWeight.SemiBold, 22f, 30f),
        titleMedium = ui(FontWeight.SemiBold, 18f, 26f),
        bodyLarge = ui(FontWeight.Normal, 17f, 26f),
        bodyMedium = ui(FontWeight.Normal, 15f, 22f),
        label = ui(FontWeight.Medium, 13f, 18f),
        caption = ui(FontWeight.Normal, 12f, 16f),
    )
}
