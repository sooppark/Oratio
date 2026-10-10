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

// 테마가 바뀌면 색이 애니메이션되므로 읽는 쪽이 추적하도록 compositionLocalOf를 쓴다.
private val LocalOratioColors = compositionLocalOf { DefaultColors }
private val LocalOratioTypography = compositionLocalOf {
    oratioTypography(FontFamily.Serif, FontFamily.SansSerif, DefaultColors.ink, DefaultColors.inkMuted, PrayerScale.DEFAULT)
}
private val LocalOratioSpacing = staticCompositionLocalOf { DefaultSpacing }
private val LocalOratioShapes = staticCompositionLocalOf { DefaultShapes }
private val LocalOratioPrayerScale = staticCompositionLocalOf { PrayerScale.DEFAULT }

/**
 * Oratio 테마 루트(docs/03 §2–§5, §8). Compose foundation만으로 만들며 Material은 쓰지 않는다.
 *
 * @param accent 시각적 강조색 묶음. `shared`가 전례색을 여기에 대응시킨다(docs/03 §3-1).
 * @param darkTheme 밤 기도용 팔레트.
 * @param highContrast 중립색 역할을 한 단계 더 어둡게 바꾼다(docs/03 §2-6). 호출하는 쪽은
 *   시스템의 "대비 높이기" 설정이 켜져 있으면 기본으로 켜야 한다.
 * @param prayerScale 앱 안 기도문 글자 배율이며 [PrayerScale.MIN]..[PrayerScale.MAX]로 제한된다.
 * @param reduceMotion true면 색 변화가 [OratioMotion.THEME_TRANSITION_MILLIS] 동안 애니메이션되지 않고
 *   즉시 적용된다(시스템의 "동작 줄이기" 설정을 넘긴다).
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

/** 가장 가까운 [OratioTheme]이 제공하는 값에 접근하는 객체. */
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

    /** [typography]의 기도문 스타일에 이미 적용된, 제한된 기도문 배율. */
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
