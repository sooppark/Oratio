package io.github.sooppark.oratio.core.designsystem

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak.WORD_JOINER
import io.github.sooppark.oratio.core.designsystem.KoreanLineBreak.insertWordJoiners
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Display and semantics strings of [OratioText]. Sample strings are self-written. */
class OratioTextTest {

    /** `·` in expectations stands for U+2060. */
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

    @Test
    fun displayKeepsKoreanWordsByDefault() {
        assertEquals(j("줄·바·꿈 보·정 켜·짐"), oratioTextDisplay("줄바꿈 보정 켜짐", keepKoreanWords = true))
        assertEquals(j("문·장·입·니·다·."), oratioTextDisplay("문장입니다.", keepKoreanWords = true))
        samples.forEach { assertEquals(insertWordJoiners(it), oratioTextDisplay(it, keepKoreanWords = true), it) }
    }

    @Test
    fun displayIsUnchangedWhenKeepKoreanWordsIsOff() {
        samples.forEach { assertEquals(it, oratioTextDisplay(it, keepKoreanWords = false), it) }
    }

    @Test
    fun latinOnlyTextIsDrawnAsGiven() {
        assertEquals("onAccent 4.50:1", oratioTextDisplay("onAccent 4.50:1", keepKoreanWords = true))
    }

    @Test
    fun semanticsCarryTheOriginalText() {
        samples.forEach { original ->
            val display = oratioTextDisplay(original, keepKoreanWords = true)
            assertEquals(original, oratioTextSemantics(original, korean).text, original)
            assertEquals(original, KoreanLineBreak.removeWordJoiners(display), original)
        }
    }

    @Test
    fun semanticsNeverContainWordJoinersEvenForPreJoinedInput() {
        samples.forEach { original ->
            val semantics = oratioTextSemantics(insertWordJoiners(original), korean).text
            assertFalse(WORD_JOINER in semantics, original)
            assertEquals(original, semantics, original)
        }
    }

    @Test
    fun semanticsAreTaggedWithTheStyleLocaleOverTheWholeText() {
        val semantics = oratioTextSemantics("줄바꿈 보정 켜짐", korean)
        val span = semantics.spanStyles.single()
        assertEquals(0, span.start)
        assertEquals(semantics.length, span.end)
        assertEquals("ko-KR", span.item.localeList?.first()?.toLanguageTag())
    }

    @Test
    fun semanticsWithoutLocaleHaveNoSpans() {
        val semantics = oratioTextSemantics("켜짐", localeList = null)
        assertEquals(AnnotatedString("켜짐"), semantics)
        assertTrue(semantics.spanStyles.isEmpty())
    }
}
