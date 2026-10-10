package io.github.sooppark.oratio.core.designsystem

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** WCAG 대비 비율·상대 휘도 계산을 확인한다. */
class ContrastRatioTest {

    /** 검정과 흰색의 대비는 21:1이다. */
    @Test
    fun blackOnWhiteIs21() {
        // when & then
        assertEquals(21.0, contrastRatio(Color.Black, Color.White), absoluteTolerance = 1e-9)
    }

    /** 같은 색끼리의 대비는 1:1이다. */
    @Test
    fun sameColourIs1() {
        // when & then
        assertEquals(1.0, contrastRatio(Color(0xFF5F564D), Color(0xFF5F564D)), absoluteTolerance = 1e-9)
    }

    /** 두 색의 순서를 바꿔도 대비 비율이 같다. */
    @Test
    fun isSymmetric() {
        // given
        val a = Color(0xFF2F6B4A)
        val b = Color(0xFFFAF7F0)

        // when & then
        assertEquals(contrastRatio(a, b), contrastRatio(b, a), absoluteTolerance = 1e-12)
    }

    /** 검정의 상대 휘도는 0, 흰색은 1이다. */
    @Test
    fun luminanceEndpoints() {
        // when & then
        assertEquals(0.0, relativeLuminance(Color.Black), absoluteTolerance = 1e-12)
        assertEquals(1.0, relativeLuminance(Color.White), absoluteTolerance = 1e-9)
    }

    /** AA 기준(4.5:1) 경계의 회색 값이 알려진 대비 값과 맞는다. */
    @Test
    fun knownGreysAroundTheAaThreshold() {
        // when & then
        // 잘 알려진 기준점: #767676은 흰색 위에서 4.5:1을 통과하는 가장 밝은 회색이고, #777777은 통과하지 못한다.
        assertTrue(abs(contrastRatio(Color(0xFF767676), Color.White) - 4.54) < 0.005)
        assertTrue(abs(contrastRatio(Color(0xFF777777), Color.White) - 4.48) < 0.005)
    }

    /** 투명한 색은 대비를 정할 수 없어 예외를 던진다. */
    @Test
    fun rejectsTranslucentColours() {
        // when & then
        assertFailsWith<IllegalArgumentException> { contrastRatio(Color.Black.copy(alpha = 0.5f), Color.White) }
    }
}
