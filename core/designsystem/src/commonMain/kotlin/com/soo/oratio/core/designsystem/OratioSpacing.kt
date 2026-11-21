package com.soo.oratio.core.designsystem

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

/** docs/03 §5의 모서리 모양(2026-10-11 Serene Tech: 더 둥글게). */
@Immutable
class OratioShapes internal constructor(
    /** 배지·작은 상자. */
    val small: Shape = RoundedCornerShape(8.dp),
    /** 버튼·카드 안의 묶음. */
    val medium: Shape = RoundedCornerShape(16.dp),
    /** 카드·시트. */
    val large: Shape = RoundedCornerShape(24.dp),
    val pill: Shape = RoundedCornerShape(percent = 50),
)

/**
 * docs/03 §5의 고도: 표면은 평평하다. 카드는 회색 캔버스(paper) 위의 흰 면(paperRaised)으로만 구별하고 테두리가 없다.
 * 고대비 모드에서만 [CardBorder] 테두리를 둔다. 그림자는 시트와 떠 있는 막대에만 쓴다.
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
