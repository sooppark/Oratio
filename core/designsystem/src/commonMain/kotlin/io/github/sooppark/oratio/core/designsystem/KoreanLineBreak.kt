package io.github.sooppark.oratio.core.designsystem

/**
 * Word-level line breaking for Korean (docs/03 §4-4).
 *
 * Compose Multiplatform on iOS breaks Hangul between syllables (CMP-10864); with the default
 * `LineBreak` Android does the same (seen on API 33, CMP 1.12.1). Inserting U+2060 WORD JOINER
 * between the characters of every space-delimited word (어절) that contains Hangul or Hanja leaves
 * the spaces as the only break opportunities, so lines break between words on both platforms.
 * A word longer than the line still wraps by character (no clipping).
 *
 * Apply it to **display strings only**. Copy, selection, accessibility semantics and search use
 * the original text — [removeWordJoiners] restores it.
 */
object KoreanLineBreak {

    const val WORD_JOINER: Char = '\u2060'

    /**
     * Returns [text] with [WORD_JOINER] between adjacent characters of each word containing
     * Hangul or Hanja (Han ideographs).
     *
     * - Words are maximal runs of characters other than whitespace, U+200B ZERO WIDTH SPACE and
     *   U+00AD SOFT HYPHEN. Those are copied unchanged with no joiner next to them, so the break
     *   opportunities they stand for survive.
     * - Words with neither Hangul nor Hanja (Latin, digits, emoji, kana) are copied unchanged.
     *   Kana is left alone on purpose: Japanese does not put spaces between words.
     * - Works on code points and keeps grapheme clusters together: surrogate pairs, combining
     *   marks (also above the BMP), variation selectors, emoji ZWJ / modifier / flag / tag
     *   sequences and conjoining Hangul jamo are never split.
     * - Idempotent: joiners already inside a Hangul or Hanja word are normalised, so applying it twice
     *   gives the same result.
     */
    fun insertWordJoiners(text: String): String {
        if (text.isEmpty()) return text
        val out = StringBuilder(text.length * 2)
        var start = 0
        while (start < text.length) {
            if (isWordSeparator(text[start])) {
                out.append(text[start])
                start++
                continue
            }
            var end = start
            while (end < text.length && !isWordSeparator(text[end])) end++
            appendWord(text, start, end, out)
            start = end
        }
        return out.toString()
    }

    /** Removes every [WORD_JOINER] — the inverse of [insertWordJoiners] for joiner-free input. */
    fun removeWordJoiners(text: String): String =
        if (text.indexOf(WORD_JOINER) < 0) text else text.replace(WORD_JOINER.toString(), "")

    private fun isWordSeparator(c: Char): Boolean = c.isWhitespace() || c == ZERO_WIDTH_SPACE || c == SOFT_HYPHEN

    private fun appendWord(text: String, start: Int, end: Int, out: StringBuilder) {
        if (!containsHangulOrHanja(text, start, end)) {
            out.appendRange(text, start, end)
            return
        }
        var previous = NONE
        var regionalIndicatorRun = 0 // consecutive regional indicators ending at `previous`
        var i = start
        while (i < end) {
            val codePoint = codePointAt(text, i, end)
            val length = charCount(codePoint)
            if (codePoint != WORD_JOINER.code) {
                if (previous != NONE && !continuesCluster(previous, codePoint, regionalIndicatorRun)) {
                    out.append(WORD_JOINER)
                }
                out.appendRange(text, i, i + length)
                regionalIndicatorRun = if (isRegionalIndicator(codePoint)) regionalIndicatorRun + 1 else 0
                previous = codePoint
            }
            i += length
        }
    }

    private fun containsHangulOrHanja(text: String, start: Int, end: Int): Boolean {
        var i = start
        while (i < end) {
            val codePoint = codePointAt(text, i, end)
            if (isHangul(codePoint) || isHan(codePoint)) return true
            i += charCount(codePoint)
        }
        return false
    }

    /** True when [codePoint] belongs to the same user-perceived character as [previous]. */
    private fun continuesCluster(previous: Int, codePoint: Int, regionalIndicatorRun: Int): Boolean = when {
        codePoint == ZERO_WIDTH_JOINER || previous == ZERO_WIDTH_JOINER -> true
        isExtend(codePoint) -> true
        isRegionalIndicator(previous) && isRegionalIndicator(codePoint) -> regionalIndicatorRun % 2 == 1
        else -> continuesHangulSyllable(previous, codePoint)
    }

    // Combining marks (Mn / Mc / Me, which includes the variation selectors) plus the other
    // characters that extend a cluster without being marks.
    private fun isExtend(codePoint: Int): Boolean = when (codePoint) {
        ZERO_WIDTH_NON_JOINER -> true
        in 0x1F3FB..0x1F3FF -> true // emoji skin-tone modifiers (Sk)
        in 0xE0020..0xE007F -> true // emoji tag sequences (Cf)
        else -> if (codePoint < 0x10000) {
            codePoint.toChar().category in COMBINING_CATEGORIES
        } else {
            isSupplementaryCombiningMark(codePoint)
        }
    }

    private fun isRegionalIndicator(codePoint: Int): Boolean = codePoint in 0x1F1E6..0x1F1FF

    // Unicode grapheme rules GB6–GB8 for conjoining jamo (L, V, T) and precomposed LV / LVT.
    private fun continuesHangulSyllable(previous: Int, codePoint: Int): Boolean {
        val next = jamoType(codePoint)
        return when (jamoType(previous)) {
            JamoType.L -> next == JamoType.L || next == JamoType.V || next == JamoType.LV || next == JamoType.LVT
            JamoType.V, JamoType.LV -> next == JamoType.V || next == JamoType.T
            JamoType.T, JamoType.LVT -> next == JamoType.T
            JamoType.None -> false
        }
    }

    private enum class JamoType { None, L, V, T, LV, LVT }

    private fun jamoType(codePoint: Int): JamoType = when (codePoint) {
        in 0x1100..0x115F, in 0xA960..0xA97C -> JamoType.L
        in 0x1160..0x11A7, in 0xD7B0..0xD7C6 -> JamoType.V
        in 0x11A8..0x11FF, in 0xD7CB..0xD7FB -> JamoType.T
        in HANGUL_SYLLABLES -> if ((codePoint - HANGUL_SYLLABLES.first) % 28 == 0) JamoType.LV else JamoType.LVT
        else -> JamoType.None
    }

    private fun isHangul(codePoint: Int): Boolean =
        codePoint in HANGUL_SYLLABLES ||
            codePoint in 0x1100..0x11FF || // Hangul Jamo
            codePoint in 0x3130..0x318F || // Hangul Compatibility Jamo
            codePoint in 0xA960..0xA97F || // Hangul Jamo Extended-A
            codePoint in 0xD7B0..0xD7FF || // Hangul Jamo Extended-B
            codePoint in 0xFFA0..0xFFDC // Halfwidth Hangul

    private fun isHan(codePoint: Int): Boolean =
        codePoint in 0x4E00..0x9FFF || // CJK Unified Ideographs
            codePoint in 0x3400..0x4DBF || // Extension A
            codePoint in 0xF900..0xFAFF || // CJK Compatibility Ideographs
            codePoint in 0x20000..0x3FFFF // planes 2 and 3: Extensions B and later, Compatibility Supplement

    /** Code point at [index]; an unpaired surrogate is returned as itself. */
    private fun codePointAt(text: String, index: Int, end: Int): Int {
        val high = text[index]
        if (high.isHighSurrogate() && index + 1 < end) {
            val low = text[index + 1]
            if (low.isLowSurrogate()) {
                return ((high.code - 0xD800) shl 10) + (low.code - 0xDC00) + 0x10000
            }
        }
        return high.code
    }

    private fun charCount(codePoint: Int): Int = if (codePoint >= 0x10000) 2 else 1

    private const val NONE = -1
    private const val ZERO_WIDTH_JOINER = 0x200D
    private const val ZERO_WIDTH_NON_JOINER = 0x200C
    private const val ZERO_WIDTH_SPACE = '\u200B'
    private const val SOFT_HYPHEN = '\u00AD'
    private val HANGUL_SYLLABLES = 0xAC00..0xD7A3
    private val COMBINING_CATEGORIES = setOf(
        CharCategory.NON_SPACING_MARK,
        CharCategory.COMBINING_SPACING_MARK,
        CharCategory.ENCLOSING_MARK,
    )
}
