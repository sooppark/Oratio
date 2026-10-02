package io.github.sooppark.oratio.core.designsystem

import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak.WORD_JOINER
import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak.insertWordJoiners
import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak.removeWordJoiners
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

/** docs/03 §4-4. Every sample sentence here is self-written placeholder text. */
class KoreanLineBreakTest {

    /** `·` in expectations stands for U+2060 to keep them readable. */
    private fun j(readable: String): String = readable.replace('·', WORD_JOINER)

    private val samples = listOf(
        "",
        "   ",
        "\n\n",
        " \t\r\n ",
        "가",
        "기도",
        "오늘도 함께 기도해요",
        "Oratio로 2026년 10월에도, 함께!",
        "Hello 2026 world.",
        "Amen 아멘 OK",
        "— … !",
        "첫 줄\n둘째 줄\r\n셋째\t줄",
        "  기도  ",
        "“고요한” (아침)",
        "기도🙏",
        "감사❤️",
        "가족👨‍👩‍👧",
        "최고👍🏽",
        "한국🇰🇷🇰🇷",
        "1️⃣번",
        "café가",
        "각나",
        "ㅎㅎ 좋아요",
        "기도${ZWSP}시간",
        "기도${SHY}해요",
        "가${COMBINING_STEM}나",
        "天主",
        "天主께 Amen",
        "葛${VS17}城",
        "𠀀𠀁",
        "かな",
    )

    // --- insertion -----------------------------------------------------------------------------

    @Test
    fun emptyAndWhitespaceOnlyAreUnchanged() {
        listOf("", "   ", "\n\n", " \t\r\n ").forEach { assertEquals(it, insertWordJoiners(it)) }
    }

    @Test
    fun insertsBetweenCharactersOfAHangulWord() {
        assertEquals("가", insertWordJoiners("가"))
        assertEquals(j("기·도"), insertWordJoiners("기도"))
        assertEquals(j("오·늘·도 함·께 기·도·해·요"), insertWordJoiners("오늘도 함께 기도해요"))
    }

    @Test
    fun mixedWordsWithHangulAreJoinedEntirely() {
        assertEquals(
            j("O·r·a·t·i·o·로 2·0·2·6·년 1·0·월·에·도·, 함·께·!"),
            insertWordJoiners("Oratio로 2026년 10월에도, 함께!"),
        )
        assertEquals(j("“·고·요·한·” (·아·침·)"), insertWordJoiners("“고요한” (아침)"))
        assertEquals(j("ㅎ·ㅎ 좋·아·요"), insertWordJoiners("ㅎㅎ 좋아요"))
    }

    @Test
    fun wordsWithoutHangulOrHanjaAreUntouched() {
        assertEquals("Hello 2026 world.", insertWordJoiners("Hello 2026 world."))
        assertEquals(j("Amen 아·멘 OK"), insertWordJoiners("Amen 아멘 OK"))
        assertEquals("— … !", insertWordJoiners("— … !"))
        val joinedLatin = "a${WORD_JOINER}b c"
        assertEquals(joinedLatin, insertWordJoiners(joinedLatin))
        // Kana is out of scope: Japanese does not put spaces between words.
        assertEquals("かな カナ", insertWordJoiners("かな カナ"))
    }

    @Test
    fun hanjaWordsAreJoinedLikeHangulWords() {
        assertEquals(j("天·主"), insertWordJoiners("天主"))
        assertEquals(j("天·主·께 Amen"), insertWordJoiners("天主께 Amen"))
        assertEquals(j("(·聖·堂·)"), insertWordJoiners("(聖堂)"))
        assertEquals(j("豈·更"), insertWordJoiners("豈更")) // CJK Compatibility Ideographs
        // Extension B (supplementary plane) ideographs are surrogate pairs.
        assertEquals(j("𠀀·𠀁"), insertWordJoiners("𠀀𠀁"))
        // An ideographic variation sequence (base + VS17) stays one character.
        assertEquals(j("葛${VS17}·城"), insertWordJoiners("葛${VS17}城"))
    }

    @Test
    fun explicitBreakOpportunitiesAreKept() {
        // U+200B and U+00AD exist to allow a break: no joiner may sit next to them.
        assertEquals("가${ZWSP}나", insertWordJoiners("가${ZWSP}나"))
        assertEquals(j("기·도${ZWSP}시·간"), insertWordJoiners("기도${ZWSP}시간"))
        assertEquals(j("기·도${SHY}해·요"), insertWordJoiners("기도${SHY}해요"))
        assertEquals(j("${ZWSP}기·도${ZWSP}"), insertWordJoiners("${ZWSP}기도${ZWSP}"))
        // Joiners left around them by older input are dropped.
        assertEquals("가${ZWSP}나", insertWordJoiners(j("가·${ZWSP}·나")))
        assertEquals(j("기·도${SHY}해·요"), insertWordJoiners(j("기·도·${SHY}·해·요")))
    }

    @Test
    fun whitespaceAndNewlinesArePreserved() {
        assertEquals(j("첫 줄\n둘·째 줄\r\n셋·째\t줄"), insertWordJoiners("첫 줄\n둘째 줄\r\n셋째\t줄"))
        assertEquals(j("  기·도  "), insertWordJoiners("  기도  "))
        assertEquals(j("기·도 시·간"), insertWordJoiners("기도 시간"))
    }

    @Test
    fun emojiSequencesStayIntact() {
        assertEquals(j("기·도·🙏"), insertWordJoiners("기도🙏"))
        assertEquals(j("감·사·❤️"), insertWordJoiners("감사❤️"))
        assertEquals(j("가·족·👨‍👩‍👧"), insertWordJoiners("가족👨‍👩‍👧"))
        assertEquals(j("최·고·👍🏽"), insertWordJoiners("최고👍🏽"))
        assertEquals(j("한·국·🇰🇷·🇰🇷"), insertWordJoiners("한국🇰🇷🇰🇷"))
        assertEquals(j("1️⃣·번"), insertWordJoiners("1️⃣번"))
    }

    @Test
    fun combiningMarksAndConjoiningJamoStayWithTheirBase() {
        assertEquals(j("c·a·f·é·가"), insertWordJoiners("café가"))
        // Old-style conjoining jamo L V T form one syllable block, then L V another.
        assertEquals("각${WORD_JOINER}나", insertWordJoiners("각나"))
        // Precomposed LV syllable + trailing T jamo is one block too.
        assertEquals("각", insertWordJoiners("각"))
    }

    @Test
    fun supplementaryCombiningMarksStayWithTheirBase() {
        // U+1D165 MUSICAL SYMBOL COMBINING STEM (Mc) and U+11000 BRAHMI SIGN CANDRABINDU (Mc).
        assertEquals(j("가${COMBINING_STEM}·나"), insertWordJoiners("가${COMBINING_STEM}나"))
        assertEquals(j("가𑀀·나"), insertWordJoiners("가𑀀나"))
        // U+1D164 next to it is a symbol (So), not a mark: it is a character of its own.
        assertEquals(j("가·𝅘𝅥𝅲"), insertWordJoiners("가𝅘𝅥𝅲"))
    }

    @Test
    fun neverSplitsSurrogatePairs() {
        samples.forEach { sample ->
            val out = insertWordJoiners(sample)
            out.forEachIndexed { index, c ->
                if (c == WORD_JOINER && index > 0) {
                    assertFalse(out[index - 1].isHighSurrogate(), "joiner after high surrogate in \"$sample\"")
                }
                if (c == WORD_JOINER && index + 1 < out.length) {
                    assertFalse(out[index + 1].isLowSurrogate(), "joiner before low surrogate in \"$sample\"")
                }
            }
        }
    }

    @Test
    fun loneSurrogatesDoNotCrash() {
        assertEquals("가$WORD_JOINER\uD83D", insertWordJoiners("가\uD83D"))
        assertEquals("\uDC00$WORD_JOINER", insertWordJoiners("\uDC00$WORD_JOINER"))
    }

    // --- idempotence & already-joined input ----------------------------------------------------

    @Test
    fun isIdempotent() {
        samples.forEach { sample ->
            val once = insertWordJoiners(sample)
            assertEquals(once, insertWordJoiners(once), "idempotence for \"$sample\"")
        }
    }

    @Test
    fun alreadyJoinedInputIsNormalised() {
        assertEquals(insertWordJoiners("기도해요"), insertWordJoiners("기${WORD_JOINER}도해요"))
        assertEquals(j("기·도"), insertWordJoiners("기$WORD_JOINER${WORD_JOINER}도"))
        assertEquals(j("기·도"), insertWordJoiners("${WORD_JOINER}기도$WORD_JOINER"))
    }

    // --- inverse -------------------------------------------------------------------------------

    @Test
    fun removeRestoresTheOriginal() {
        samples.forEach { sample ->
            assertEquals(sample, removeWordJoiners(insertWordJoiners(sample)), "round trip for \"$sample\"")
        }
    }

    @Test
    fun removeStripsEveryJoinerAndKeepsTheRest() {
        assertEquals("", removeWordJoiners(""))
        assertEquals("기도 Amen\n", removeWordJoiners(j("기·도 A·men\n")))
        val plain = "joiner-free 문장"
        assertSame(plain, removeWordJoiners(plain))
    }

    @Test
    fun onlyJoinersAreAdded() {
        samples.forEach { sample ->
            val out = insertWordJoiners(sample)
            assertEquals(sample.length + out.count { it == WORD_JOINER }, out.length, "only U+2060 added to \"$sample\"")
        }
    }

    @Test
    fun wordJoinerIsU2060() {
        assertEquals(0x2060, WORD_JOINER.code)
    }

    private companion object {
        const val ZWSP = "​"
        const val SHY = "­"
        const val COMBINING_STEM = "𝅥" // U+1D165
        const val VS17 = "󠄀" // U+E0100
    }
}
