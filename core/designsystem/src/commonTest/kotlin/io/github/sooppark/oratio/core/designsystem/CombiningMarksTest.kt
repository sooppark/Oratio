package io.github.sooppark.oratio.core.designsystem

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CombiningMarksTest {

    @Test
    fun tableIsSortedDisjointInclusivePairsAboveTheBmp() {
        val table = SUPPLEMENTARY_MARK_RANGES
        assertEquals(0, table.size % 2, "pairs")
        assertTrue(table[0] >= 0x10000, "starts above the BMP")
        assertTrue(table.last() <= 0x10FFFF, "ends inside Unicode")
        for (pair in 0 until table.size / 2) {
            val start = table[2 * pair]
            val end = table[2 * pair + 1]
            assertTrue(start <= end, "range ${start.toString(16)}..${end.toString(16)}")
            if (pair > 0) {
                assertTrue(table[2 * pair - 1] + 1 < start, "ranges ${pair - 1} and $pair overlap or touch")
            }
        }
    }

    @Test
    fun knownMarksAreFound() {
        listOf(
            0x101FD, // first entry: PHAISTOS DISC SIGN COMBINING OBLIQUE STROKE (Mn)
            0x11000, // BRAHMI SIGN CANDRABINDU (Mc)
            0x1D165, // MUSICAL SYMBOL COMBINING STEM (Mc)
            0x1D169, // end of a range
            0x1E944, // ADLAM ALIF LENGTHENER (Mn)
            0xE0100, // VARIATION SELECTOR-17 (Mn)
            0xE01EF, // VARIATION SELECTOR-256 (Mn), last entry
        ).forEach { assertTrue(isSupplementaryCombiningMark(it), "U+${it.toString(16).uppercase()}") }
    }

    @Test
    fun nonMarksAreNotFound() {
        listOf(
            0x0301, // a BMP mark: outside this table's scope
            0x10000,
            0x101FC,
            0x1D164, // MUSICAL SYMBOL ONE HUNDRED TWENTY-EIGHTH NOTE (So)
            0x1D16A,
            0x1F3FB, // emoji modifier (Sk)
            0x1F64F, // emoji
            0x20000, // CJK ideograph extension B
            0xE0001, // LANGUAGE TAG (Cf)
            0xE01F0,
            0x10FFFF,
        ).forEach { assertFalse(isSupplementaryCombiningMark(it), "U+${it.toString(16).uppercase()}") }
    }
}
