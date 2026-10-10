package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 어떤 너비와 글자 배율에서도 칸이 48dp 이상이어야 한다(docs/02 §8-1, docs/03 §6-6). */
class NovenaLayoutRulesTest {
    /** 격자 열 수는 너비와 글자 배율을 따른다. */
    @Test
    fun gridColumnsFollowWidthAndFontScale() {
        // when & then
        assertEquals(3, novenaGridColumns(300.dp, 1f))
        assertEquals(3, novenaGridColumns(307.dp, 1f))
        assertEquals(6, novenaGridColumns(308.dp, 1f)) // 6 × 48 + 5 × 4
        assertEquals(6, novenaGridColumns(463.dp, 1f))
        assertEquals(9, novenaGridColumns(464.dp, 1f)) // 9 × 48 + 8 × 4
        assertEquals(6, novenaGridColumns(320.dp, 1.15f))
        assertEquals(3, novenaGridColumns(600.dp, 1.3f))
        assertEquals(3, novenaGridColumns(320.dp, 2.0f))
        assertEquals(2, novenaGridColumns(320.dp, 3.1f))
        // 어떤 선택이든 320dp 열에서 칸마다 48dp 이상이 남는다.
        listOf(1f, 1.15f, 1.3f, 2f, 3.1f).forEach { scale ->
            val columns = novenaGridColumns(320.dp, scale)
            assertTrue((320.dp - CELL_GAP * (columns - 1)) / columns >= 48.dp, "scale $scale")
        }
    }

    /** 달력 격자는 칸이 48dp 이상일 때만 쓴다. */
    @Test
    fun monthGridNeeds48dpCells() {
        // when & then
        assertTrue(monthGridFits(312.dp, 1f)) // (312 + 24) / 7 = 48
        assertFalse(monthGridFits(311.dp, 1f))
        assertTrue(monthGridFits(320.dp, 1.15f))
        assertFalse(monthGridFits(600.dp, 1.3f))
        assertFalse(monthGridFits(600.dp, 2f))
    }
}
