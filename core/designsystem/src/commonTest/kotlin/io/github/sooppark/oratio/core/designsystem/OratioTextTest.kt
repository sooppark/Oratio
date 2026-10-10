package io.github.sooppark.oratio.core.designsystem

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak.WORD_JOINER
import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak.insertWordJoiners
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** [OratioText]의 화면 표시 문자열과 접근성(semantics) 문자열을 확인한다. 예문은 모두 직접 쓴 것이다. */
class OratioTextTest {

    /** 기대값의 `·`는 U+2060(WORD_JOINER)을 뜻한다. */
    private fun j(readable: String): String = readable.replace('·', WORD_JOINER)

    private val korean = LocaleList("ko-KR")

    private val samples = listOf(
        "",
        "켜짐",
        "줄바꿈 보정 켜짐",
        "검증용 하네스입니다. 예문은 모두 직접 쓴 자리표시 문장입니다.",
        "Green · 녹색",
        "다크 모드 (밤 기도)",
        "기도문 배율 100%",
        "Pretendard — OFL 1.1 · 4400자\nCopyright 2021",
        "onAccent 4.50:1",
        "가족👨‍👩‍👧 함께",
    )

    /** 낱말 보호가 켜져 있으면 한글 글자 사이에 WORD_JOINER를 넣어 그려 준다. */
    @Test
    fun displayKeepsKoreanWordsByDefault() {
        // when & then
        assertEquals(j("줄·바·꿈 보·정 켜·짐"), oratioTextDisplay("줄바꿈 보정 켜짐", keepKoreanWords = true))
        assertEquals(j("문·장·입·니·다·."), oratioTextDisplay("문장입니다.", keepKoreanWords = true))
        samples.forEach { assertEquals(insertWordJoiners(it), oratioTextDisplay(it, keepKoreanWords = true), it) }
    }

    /** 낱말 보호가 꺼져 있으면 문자열을 그대로 그린다. */
    @Test
    fun displayIsUnchangedWhenKeepKoreanWordsIsOff() {
        // when & then
        samples.forEach { assertEquals(it, oratioTextDisplay(it, keepKoreanWords = false), it) }
    }

    /** 한글이 없는 문자열은 낱말 보호가 켜져 있어도 그대로 그린다. */
    @Test
    fun latinOnlyTextIsDrawnAsGiven() {
        // when & then
        assertEquals("onAccent 4.50:1", oratioTextDisplay("onAccent 4.50:1", keepKoreanWords = true))
    }

    /** 접근성 문자열은 원문을 담고, 표시 문자열에서 WORD_JOINER를 빼면 원문과 같다. */
    @Test
    fun semanticsCarryTheOriginalText() {
        samples.forEach { original ->
            // given
            val display = oratioTextDisplay(original, keepKoreanWords = true)

            // when & then
            assertEquals(original, oratioTextSemantics(original, korean).text, original)
            assertEquals(original, KoreanLineBreak.removeWordJoiners(display), original)
        }
    }

    /** 이미 WORD_JOINER가 들어간 입력이어도 접근성 문자열에는 WORD_JOINER가 없다. */
    @Test
    fun semanticsNeverContainWordJoinersEvenForPreJoinedInput() {
        samples.forEach { original ->
            // when
            val semantics = oratioTextSemantics(insertWordJoiners(original), korean).text

            // then
            assertFalse(WORD_JOINER in semantics, original)
            assertEquals(original, semantics, original)
        }
    }

    /** 접근성 문자열 전체에 스타일의 로케일이 붙는다. */
    @Test
    fun semanticsAreTaggedWithTheStyleLocaleOverTheWholeText() {
        // when
        val semantics = oratioTextSemantics("줄바꿈 보정 켜짐", korean)
        val span = semantics.spanStyles.single()

        // then
        assertEquals(0, span.start)
        assertEquals(semantics.length, span.end)
        assertEquals("ko-KR", span.item.localeList?.first()?.toLanguageTag())
    }

    /** 로케일이 없으면 접근성 문자열에 span이 없다. */
    @Test
    fun semanticsWithoutLocaleHaveNoSpans() {
        // when
        val semantics = oratioTextSemantics("켜짐", localeList = null)

        // then
        assertEquals(AnnotatedString("켜짐"), semantics)
        assertTrue(semantics.spanStyles.isEmpty())
    }
}
