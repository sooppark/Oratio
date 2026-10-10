package io.github.sooppark.oratio.core.designsystem

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** BMP 밖 결합 문자 범위 표와 [isSupplementaryCombiningMark]를 확인한다. */
class CombiningMarksTest {

    /** 표는 정렬되어 있고, 서로 겹치지도 맞닿지도 않는 닫힌 구간 쌍이며, 모두 BMP 위에 있다. */
    @Test
    fun tableIsSortedDisjointInclusivePairsAboveTheBmp() {
        // given
        val table = SUPPLEMENTARY_MARK_RANGES

        // when & then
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

    /** 알려진 결합 문자는 표에서 찾는다. */
    @Test
    fun knownMarksAreFound() {
        // given
        val marks = listOf(
            0x101FD, // 첫 항목: PHAISTOS DISC SIGN COMBINING OBLIQUE STROKE (Mn)
            0x11000, // BRAHMI SIGN CANDRABINDU (Mc)
            0x1D165, // MUSICAL SYMBOL COMBINING STEM (Mc)
            0x1D169, // 구간의 끝
            0x1E944, // ADLAM ALIF LENGTHENER (Mn)
            0xE0100, // VARIATION SELECTOR-17 (Mn)
            0xE01EF, // VARIATION SELECTOR-256 (Mn), 마지막 항목
        )

        // when & then
        marks.forEach { assertTrue(isSupplementaryCombiningMark(it), "U+${it.toString(16).uppercase()}") }
    }

    /** 결합 문자가 아닌 코드 포인트는 표에서 찾지 못한다. */
    @Test
    fun nonMarksAreNotFound() {
        // given
        val nonMarks = listOf(
            0x0301, // BMP 결합 문자: 이 표의 대상이 아니다
            0x10000,
            0x101FC,
            0x1D164, // MUSICAL SYMBOL ONE HUNDRED TWENTY-EIGHTH NOTE (So)
            0x1D16A,
            0x1F3FB, // 이모지 수정자 (Sk)
            0x1F64F, // 이모지
            0x20000, // CJK 한자 확장 B
            0xE0001, // LANGUAGE TAG (Cf)
            0xE01F0,
            0x10FFFF,
        )

        // when & then
        nonMarks.forEach { assertFalse(isSupplementaryCombiningMark(it), "U+${it.toString(16).uppercase()}") }
    }
}
