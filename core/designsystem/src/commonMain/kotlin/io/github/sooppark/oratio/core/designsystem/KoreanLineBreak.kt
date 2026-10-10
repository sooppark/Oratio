package io.github.sooppark.oratio.core.designsystem

/**
 * 한국어 어절 단위 줄바꿈(docs/03 §4-4).
 *
 * iOS의 Compose Multiplatform은 한글을 음절 사이에서 줄바꿈하고(CMP-10864), 기본 `LineBreak`를 쓰는
 * Android도 같다(API 33, CMP 1.12.1에서 확인). 한글이나 한자가 든 공백 구분 단어(어절)의 글자 사이에
 * U+2060 WORD JOINER를 넣으면 공백만 줄바꿈 후보로 남아, 두 플랫폼 모두 어절 사이에서 줄이 바뀐다.
 * 줄보다 긴 어절은 여전히 글자 단위로 줄바꿈된다(잘리지 않는다).
 *
 * **표시용 문자열에만** 적용한다. 복사, 선택, 접근성 시맨틱스, 검색은 원문을 쓰며
 * [removeWordJoiners]가 원문으로 되돌린다.
 */
object KoreanLineBreak {

    const val WORD_JOINER: Char = '\u2060'

    /**
     * 한글이나 한자(Han 표의문자)가 든 각 어절의 인접한 글자 사이에 [WORD_JOINER]를 넣은 [text]를 돌려준다.
     *
     * - 어절은 공백, U+200B ZERO WIDTH SPACE, U+00AD SOFT HYPHEN이 아닌 문자의 최대 연속이다. 이 문자들은
     *   그대로 복사하고 옆에 joiner를 넣지 않으므로, 이들이 뜻하는 줄바꿈 후보가 유지된다.
     * - 한글도 한자도 없는 어절(라틴 문자, 숫자, 이모지, 가나)은 그대로 복사한다.
     *   가나를 두지 않는 것은 일부러다. 일본어는 단어 사이에 공백을 쓰지 않는다.
     * - 코드 포인트 단위로 처리하며 자소 클러스터를 묶어 둔다. 서로게이트 쌍, 결합 표지(BMP 위 포함),
     *   변이 선택자, 이모지 ZWJ·수정자·깃발·태그 시퀀스, 조합형 한글 자모는 나누지 않는다.
     * - 멱등이다. 한글·한자 어절 안에 이미 있는 joiner는 정규화하므로 두 번 적용해도 결과가 같다.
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

    /** 모든 [WORD_JOINER]를 지운다. joiner가 없던 입력에 대해 [insertWordJoiners]의 역연산이다. */
    fun removeWordJoiners(text: String): String =
        if (text.indexOf(WORD_JOINER) < 0) text else text.replace(WORD_JOINER.toString(), "")

    private fun isWordSeparator(c: Char): Boolean = c.isWhitespace() || c == ZERO_WIDTH_SPACE || c == SOFT_HYPHEN

    private fun appendWord(text: String, start: Int, end: Int, out: StringBuilder) {
        if (!containsHangulOrHanja(text, start, end)) {
            out.appendRange(text, start, end)
            return
        }
        var previous = NONE
        var regionalIndicatorRun = 0 // `previous`로 끝나는 연속 지역 표시 문자(regional indicator) 수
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

    /** [codePoint]가 [previous]와 같은 사용자 인식 글자에 속하면 true다. */
    private fun continuesCluster(previous: Int, codePoint: Int, regionalIndicatorRun: Int): Boolean = when {
        codePoint == ZERO_WIDTH_JOINER || previous == ZERO_WIDTH_JOINER -> true
        isExtend(codePoint) -> true
        isRegionalIndicator(previous) && isRegionalIndicator(codePoint) -> regionalIndicatorRun % 2 == 1
        else -> continuesHangulSyllable(previous, codePoint)
    }

    // 결합 표지(Mn / Mc / Me, 변이 선택자 포함)와, 표지는 아니지만
    // 클러스터를 이어 주는 다른 문자들.
    private fun isExtend(codePoint: Int): Boolean = when (codePoint) {
        ZERO_WIDTH_NON_JOINER -> true
        in 0x1F3FB..0x1F3FF -> true // 이모지 피부색 수정자 (Sk)
        in 0xE0020..0xE007F -> true // 이모지 태그 시퀀스 (Cf)
        else -> if (codePoint < 0x10000) {
            codePoint.toChar().category in COMBINING_CATEGORIES
        } else {
            isSupplementaryCombiningMark(codePoint)
        }
    }

    private fun isRegionalIndicator(codePoint: Int): Boolean = codePoint in 0x1F1E6..0x1F1FF

    // 조합형 자모(L, V, T)와 완성형 LV / LVT에 대한 유니코드 자소 규칙 GB6–GB8.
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
            codePoint in 0x1100..0x11FF || // 한글 자모
            codePoint in 0x3130..0x318F || // 한글 호환 자모
            codePoint in 0xA960..0xA97F || // 한글 자모 확장-A
            codePoint in 0xD7B0..0xD7FF || // 한글 자모 확장-B
            codePoint in 0xFFA0..0xFFDC // 반각 한글

    private fun isHan(codePoint: Int): Boolean =
        codePoint in 0x4E00..0x9FFF || // CJK 통합 한자
            codePoint in 0x3400..0x4DBF || // 확장 A
            codePoint in 0xF900..0xFAFF || // CJK 호환 한자
            codePoint in 0x20000..0x3FFFF // 평면 2·3: 확장 B 이후와 호환 보충

    /** [index]의 코드 포인트이며, 짝이 없는 서로게이트는 그대로 돌려준다. */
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
