package io.github.sooppark.oratio.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 4pt spacing grid of docs/03 §5: 4 · 8 · 12 · 16 · 20 · 24 · 32 · 48. */
@Immutable
class OratioSpacing internal constructor(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val xxxl: Dp = 48.dp,
    /** Left/right screen margin (= [lg]). */
    val screenHorizontal: Dp = 20.dp,
    /** Minimum touch target for every interactive element (docs/03 §1, §7-1). */
    val minTouchTarget: Dp = 48.dp,
)

/** Corner shapes of docs/03 §5. */
@Immutable
class OratioShapes internal constructor(
    val small: Shape = RoundedCornerShape(8.dp),
    /** Cards. */
    val medium: Shape = RoundedCornerShape(12.dp),
    /** Sheets. */
    val large: Shape = RoundedCornerShape(20.dp),
    val pill: Shape = RoundedCornerShape(percent = 50),
)

/**
 * Elevation of docs/03 §5: surfaces are flat by default; cards use a 1dp line border instead of
 * a shadow. Shadows are reserved for sheets and dialogs (values are set with those components).
 */
object OratioElevation {
    val None: Dp = 0.dp
    val CardBorder: Dp = 1.dp
}

/**
 * Motion of docs/03 §3-5 and §5: transitions take 200–300ms; with the system "reduce motion"
 * setting they switch instantly (`OratioTheme(reduceMotion = true)`).
 */
object OratioMotion {
    const val DURATION_MIN_MILLIS: Int = 200
    const val DURATION_MAX_MILLIS: Int = 300
    const val THEME_TRANSITION_MILLIS: Int = 250
}
