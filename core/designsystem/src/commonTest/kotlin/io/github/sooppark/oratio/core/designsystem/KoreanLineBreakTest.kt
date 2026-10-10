package io.github.sooppark.oratio.core.designsystem

import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak.WORD_JOINER
import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak.insertWordJoiners
import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak.removeWordJoiners
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

/** docs/03 §4-4. 예문은 모두 직접 쓴 자리표시 문장이다. */
class KoreanLineBreakTest {

    /** 기대값을 읽기 쉽게 하려고 `·`를 U+2060(WORD_JOINER)으로 쓴다. */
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

    // --- 삽입 -----------------------------------------------------------------------------

    /** 빈 문자열과 공백만 있는 문자열은 그대로 둔다. */
    @Test
    fun emptyAndWhitespaceOnlyAreUnchanged() {
        // when & then
        listOf("", "   ", "\n\n", " \t\r\n ").forEach { assertEquals(it, insertWordJoiners(it)) }
    }

    /** 한글 낱말의 글자 사이마다 WORD_JOINER를 넣는다. */
    @Test
    fun insertsBetweenCharactersOfAHangulWord() {
        // when & then
        assertEquals("가", insertWordJoiners("가"))
        assertEquals(j("기·도"), insertWordJoiners("기도"))
        assertEquals(j("오·늘·도 함·께 기·도·해·요"), insertWordJoiners("오늘도 함께 기도해요"))
    }

    /** 한글이 섞인 낱말은 라틴·숫자·기호까지 통째로 글자마다 연결한다. */
    @Test
    fun mixedWordsWithHangulAreJoinedEntirely() {
        // when & then
        assertEquals(
            j("O·r·a·t·i·o·로 2·0·2·6·년 1·0·월·에·도·, 함·께·!"),
            insertWordJoiners("Oratio로 2026년 10월에도, 함께!"),
        )
        assertEquals(j("“·고·요·한·” (·아·침·)"), insertWordJoiners("“고요한” (아침)"))
        assertEquals(j("ㅎ·ㅎ 좋·아·요"), insertWordJoiners("ㅎㅎ 좋아요"))
    }

    /** 한글·한자가 없는 낱말은 건드리지 않는다. 가나(일본어)는 대상이 아니다. */
    @Test
    fun wordsWithoutHangulOrHanjaAreUntouched() {
        // when & then
        assertEquals("Hello 2026 world.", insertWordJoiners("Hello 2026 world."))
        assertEquals(j("Amen 아·멘 OK"), insertWordJoiners("Amen 아멘 OK"))
        assertEquals("— … !", insertWordJoiners("— … !"))
        val joinedLatin = "a${WORD_JOINER}b c"
        assertEquals(joinedLatin, insertWordJoiners(joinedLatin))
        // 가나는 대상이 아니다. 일본어는 낱말 사이를 띄우지 않는다.
        assertEquals("かな カナ", insertWordJoiners("かな カナ"))
    }

    /** 한자 낱말도 한글 낱말처럼 연결한다. */
    @Test
    fun hanjaWordsAreJoinedLikeHangulWords() {
        // when & then
        assertEquals(j("天·主"), insertWordJoiners("天主"))
        assertEquals(j("天·主·께 Amen"), insertWordJoiners("天主께 Amen"))
        assertEquals(j("(·聖·堂·)"), insertWordJoiners("(聖堂)"))
        assertEquals(j("豈·更"), insertWordJoiners("豈更")) // CJK Compatibility Ideographs
        // 확장 B(보충 평면) 한자는 서로게이트 쌍이다.
        assertEquals(j("𠀀·𠀁"), insertWordJoiners("𠀀𠀁"))
        // 표의 문자 이체자 시퀀스(기본 글자 + VS17)는 한 글자로 본다.
        assertEquals(j("葛${VS17}·城"), insertWordJoiners("葛${VS17}城"))
    }

    /** 명시한 줄바꿈 기회(ZWSP, SHY)는 유지하고, 그 옆에는 WORD_JOINER를 두지 않는다. */
    @Test
    fun explicitBreakOpportunitiesAreKept() {
        // when & then
        // U+200B와 U+00AD는 줄바꿈을 허용하려는 문자라서 옆에 WORD_JOINER를 둘 수 없다.
        assertEquals("가${ZWSP}나", insertWordJoiners("가${ZWSP}나"))
        assertEquals(j("기·도${ZWSP}시·간"), insertWordJoiners("기도${ZWSP}시간"))
        assertEquals(j("기·도${SHY}해·요"), insertWordJoiners("기도${SHY}해요"))
        assertEquals(j("${ZWSP}기·도${ZWSP}"), insertWordJoiners("${ZWSP}기도${ZWSP}"))
        // 예전 입력이 그 주변에 남긴 WORD_JOINER는 버린다.
        assertEquals("가${ZWSP}나", insertWordJoiners(j("가·${ZWSP}·나")))
        assertEquals(j("기·도${SHY}해·요"), insertWordJoiners(j("기·도·${SHY}·해·요")))
    }

    /** 공백과 줄바꿈은 그대로 보존한다. */
    @Test
    fun whitespaceAndNewlinesArePreserved() {
        // when & then
        assertEquals(j("첫 줄\n둘·째 줄\r\n셋·째\t줄"), insertWordJoiners("첫 줄\n둘째 줄\r\n셋째\t줄"))
        assertEquals(j("  기·도  "), insertWordJoiners("  기도  "))
        assertEquals(j("기·도 시·간"), insertWordJoiners("기도 시간"))
    }

    /** 이모지 시퀀스(ZWJ, 피부색, 국기, 키캡)는 쪼개지 않는다. */
    @Test
    fun emojiSequencesStayIntact() {
        // when & then
        assertEquals(j("기·도·🙏"), insertWordJoiners("기도🙏"))
        assertEquals(j("감·사·❤️"), insertWordJoiners("감사❤️"))
        assertEquals(j("가·족·👨‍👩‍👧"), insertWordJoiners("가족👨‍👩‍👧"))
        assertEquals(j("최·고·👍🏽"), insertWordJoiners("최고👍🏽"))
        assertEquals(j("한·국·🇰🇷·🇰🇷"), insertWordJoiners("한국🇰🇷🇰🇷"))
        assertEquals(j("1️⃣·번"), insertWordJoiners("1️⃣번"))
    }

    /** 결합 문자와 조합형 자모는 기본 글자에 붙어 있다. */
    @Test
    fun combiningMarksAndConjoiningJamoStayWithTheirBase() {
        // when & then
        assertEquals(j("c·a·f·é·가"), insertWordJoiners("café가"))
        // 옛 조합형 자모 L V T는 음절 블록 하나가 되고, 이어지는 L V는 다른 블록이 된다.
        assertEquals("각${WORD_JOINER}나", insertWordJoiners("각나"))
        // 완성형 LV 음절 + 뒤따르는 T 자모도 한 블록이다.
        assertEquals("각", insertWordJoiners("각"))
    }

    /** BMP 밖 결합 문자도 기본 글자에 붙어 있다. */
    @Test
    fun supplementaryCombiningMarksStayWithTheirBase() {
        // when & then
        // U+1D165 MUSICAL SYMBOL COMBINING STEM (Mc)와 U+11000 BRAHMI SIGN CANDRABINDU (Mc).
        assertEquals(j("가${COMBINING_STEM}·나"), insertWordJoiners("가${COMBINING_STEM}나"))
        assertEquals(j("가𑀀·나"), insertWordJoiners("가𑀀나"))
        // 바로 옆 U+1D164는 결합 문자가 아니라 기호(So)라서 독립된 한 글자다.
        assertEquals(j("가·𝅘𝅥𝅲"), insertWordJoiners("가𝅘𝅥𝅲"))
    }

    /** 서로게이트 쌍 사이에는 WORD_JOINER를 넣지 않는다. */
    @Test
    fun neverSplitsSurrogatePairs() {
        samples.forEach { sample ->
            // when
            val out = insertWordJoiners(sample)

            // then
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

    /** 짝 없는 서로게이트가 있어도 예외 없이 처리한다. */
    @Test
    fun loneSurrogatesDoNotCrash() {
        // when & then
        assertEquals("가$WORD_JOINER\uD83D", insertWordJoiners("가\uD83D"))
        assertEquals("\uDC00$WORD_JOINER", insertWordJoiners("\uDC00$WORD_JOINER"))
    }

    // --- 멱등성과 이미 연결된 입력 ----------------------------------------------------

    /** 두 번 적용해도 결과가 같다. */
    @Test
    fun isIdempotent() {
        samples.forEach { sample ->
            // when
            val once = insertWordJoiners(sample)

            // then
            assertEquals(once, insertWordJoiners(once), "idempotence for \"$sample\"")
        }
    }

    /** 이미 WORD_JOINER가 들어간 입력은 정규화해 같은 결과를 낸다. */
    @Test
    fun alreadyJoinedInputIsNormalised() {
        // when & then
        assertEquals(insertWordJoiners("기도해요"), insertWordJoiners("기${WORD_JOINER}도해요"))
        assertEquals(j("기·도"), insertWordJoiners("기$WORD_JOINER${WORD_JOINER}도"))
        assertEquals(j("기·도"), insertWordJoiners("${WORD_JOINER}기도$WORD_JOINER"))
    }

    // --- 역변환 -------------------------------------------------------------------------------

    /** 삽입 뒤 제거하면 원문으로 돌아온다. */
    @Test
    fun removeRestoresTheOriginal() {
        samples.forEach { sample ->
            // when & then
            assertEquals(sample, removeWordJoiners(insertWordJoiners(sample)), "round trip for \"$sample\"")
        }
    }

    /** 제거는 WORD_JOINER만 모두 없애고 나머지는 둔다. WORD_JOINER가 없으면 같은 객체를 돌려준다. */
    @Test
    fun removeStripsEveryJoinerAndKeepsTheRest() {
        // given
        val plain = "joiner-free 문장"

        // when & then
        assertEquals("", removeWordJoiners(""))
        assertEquals("기도 Amen\n", removeWordJoiners(j("기·도 A·men\n")))
        assertSame(plain, removeWordJoiners(plain))
    }

    /** 삽입으로 늘어나는 것은 U+2060뿐이다. */
    @Test
    fun onlyJoinersAreAdded() {
        samples.forEach { sample ->
            // when
            val out = insertWordJoiners(sample)

            // then
            assertEquals(sample.length + out.count { it == WORD_JOINER }, out.length, "only U+2060 added to \"$sample\"")
        }
    }

    /** WORD_JOINER는 U+2060이다. */
    @Test
    fun wordJoinerIsU2060() {
        // when & then
        assertEquals(0x2060, WORD_JOINER.code)
    }

    private companion object {
        const val ZWSP = "​"
        const val SHY = "­"
        const val COMBINING_STEM = "𝅥" // U+1D165
        const val VS17 = "󠄀" // U+E0100
    }
}
