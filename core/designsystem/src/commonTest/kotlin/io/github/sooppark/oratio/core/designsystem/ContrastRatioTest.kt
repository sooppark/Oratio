package io.github.sooppark.oratio.core.designsystem

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ContrastRatioTest {

    @Test
    fun blackOnWhiteIs21() {
        assertEquals(21.0, contrastRatio(Color.Black, Color.White), absoluteTolerance = 1e-9)
    }

    @Test
    fun sameColourIs1() {
        assertEquals(1.0, contrastRatio(Color(0xFF5F564D), Color(0xFF5F564D)), absoluteTolerance = 1e-9)
    }

    @Test
    fun isSymmetric() {
        val a = Color(0xFF2F6B4A)
        val b = Color(0xFFFAF7F0)
        assertEquals(contrastRatio(a, b), contrastRatio(b, a), absoluteTolerance = 1e-12)
    }

    @Test
    fun luminanceEndpoints() {
        assertEquals(0.0, relativeLuminance(Color.Black), absoluteTolerance = 1e-12)
        assertEquals(1.0, relativeLuminance(Color.White), absoluteTolerance = 1e-9)
    }

    @Test
    fun knownGreysAroundTheAaThreshold() {
        // Well-known reference points: #767676 is the lightest grey passing 4.5:1 on white, #777777 fails.
        assertTrue(abs(contrastRatio(Color(0xFF767676), Color.White) - 4.54) < 0.005)
        assertTrue(abs(contrastRatio(Color(0xFF777777), Color.White) - 4.48) < 0.005)
    }

    @Test
    fun rejectsTranslucentColours() {
        assertFailsWith<IllegalArgumentException> { contrastRatio(Color.Black.copy(alpha = 0.5f), Color.White) }
    }
}
