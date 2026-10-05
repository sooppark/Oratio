package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 48dp cells at every width and font scale (docs/02 §8-1, docs/03 §6-6). */
class NovenaLayoutRulesTest {
    @Test
    fun gridColumnsFollowWidthAndFontScale() {
        assertEquals(3, novenaGridColumns(300.dp, 1f))
        assertEquals(3, novenaGridColumns(307.dp, 1f))
        assertEquals(6, novenaGridColumns(308.dp, 1f)) // 6 × 48 + 5 × 4
        assertEquals(6, novenaGridColumns(463.dp, 1f))
        assertEquals(9, novenaGridColumns(464.dp, 1f)) // 9 × 48 + 8 × 4
        assertEquals(6, novenaGridColumns(320.dp, 1.15f))
        assertEquals(3, novenaGridColumns(600.dp, 1.3f))
        assertEquals(3, novenaGridColumns(320.dp, 2.0f))
        assertEquals(2, novenaGridColumns(320.dp, 3.1f))
        // Every choice leaves at least 48dp per cell on a 320dp column.
        listOf(1f, 1.15f, 1.3f, 2f, 3.1f).forEach { scale ->
            val columns = novenaGridColumns(320.dp, scale)
            assertTrue((320.dp - CELL_GAP * (columns - 1)) / columns >= 48.dp, "scale $scale")
        }
    }

    @Test
    fun monthGridNeeds48dpCells() {
        assertTrue(monthGridFits(312.dp, 1f)) // (312 + 24) / 7 = 48
        assertFalse(monthGridFits(311.dp, 1f))
        assertTrue(monthGridFits(320.dp, 1.15f))
        assertFalse(monthGridFits(600.dp, 1.3f))
        assertFalse(monthGridFits(600.dp, 2f))
    }
}
