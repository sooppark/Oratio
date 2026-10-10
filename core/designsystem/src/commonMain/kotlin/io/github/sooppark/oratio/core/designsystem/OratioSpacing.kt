package io.github.sooppark.oratio.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** docs/03 §5의 4pt 간격 격자: 4 · 8 · 12 · 16 · 20 · 24 · 32 · 48. */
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
    /** 화면 좌우 여백(= [lg]). */
    val screenHorizontal: Dp = 20.dp,
    /** 모든 상호작용 요소의 최소 터치 영역(docs/03 §1, §7-1). */
    val minTouchTarget: Dp = 48.dp,
)

/** docs/03 §5의 모서리 모양. */
@Immutable
class OratioShapes internal constructor(
    val small: Shape = RoundedCornerShape(8.dp),
    /** 카드. */
    val medium: Shape = RoundedCornerShape(12.dp),
    /** 시트. */
    val large: Shape = RoundedCornerShape(20.dp),
    val pill: Shape = RoundedCornerShape(percent = 50),
)

/**
 * docs/03 §5의 고도: 표면은 기본적으로 평평하고, 카드는 그림자 대신 1dp 선 테두리를 쓴다.
 * 그림자는 시트와 대화상자에만 쓴다(값은 그 컴포넌트와 함께 정한다).
 */
object OratioElevation {
    val None: Dp = 0.dp
    val CardBorder: Dp = 1.dp
}

/**
 * docs/03 §3-5, §5의 모션: 전환은 200–300ms이며, 시스템 "동작 줄이기"
 * 설정에서는 즉시 바뀐다(`OratioTheme(reduceMotion = true)`).
 */
object OratioMotion {
    const val DURATION_MIN_MILLIS: Int = 200
    const val DURATION_MAX_MILLIS: Int = 300
    const val THEME_TRANSITION_MILLIS: Int = 250
}
