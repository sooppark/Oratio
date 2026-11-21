package com.soo.oratio.core.designsystem

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals

/** [oratioTypography]가 docs/03 §4-2의 글자 크기 표와 기도문 배율 규칙을 따르는지 확인한다. */
class OratioTypographyTest {

    private val sans = FontFamily.SansSerif

    private fun typography(prayerScale: Float, highContrast: Boolean = false): OratioTypography {
        val colors = oratioColors(OratioAccent.Green, darkTheme = false, highContrast = highContrast)
        return oratioTypography(sans, colors.ink, colors.inkMuted, prayerScale)
    }

    private class Spec(val family: FontFamily, val weight: FontWeight, val size: Float, val lineHeight: Float)

    /** docs/03 §4-2 표. */
    private fun specs(t: OratioTypography): Map<String, Pair<TextStyle, Spec>> = mapOf(
        "prayerDisplay" to (t.prayerDisplay to Spec(sans, FontWeight.SemiBold, 28f, 36f)),
        "prayerBody" to (t.prayerBody to Spec(sans, FontWeight.Normal, 20f, 34f)),
        "prayerResponse" to (t.prayerResponse to Spec(sans, FontWeight.SemiBold, 20f, 34f)),
        "rubric" to (t.rubric to Spec(sans, FontWeight.Normal, 14f, 20f)),
        "titleLarge" to (t.titleLarge to Spec(sans, FontWeight.SemiBold, 24f, 32f)),
        "titleMedium" to (t.titleMedium to Spec(sans, FontWeight.SemiBold, 18f, 26f)),
        "bodyLarge" to (t.bodyLarge to Spec(sans, FontWeight.Normal, 17f, 26f)),
        "bodyMedium" to (t.bodyMedium to Spec(sans, FontWeight.Normal, 15f, 22f)),
        "label" to (t.label to Spec(sans, FontWeight.SemiBold, 13f, 18f)),
        "caption" to (t.caption to Spec(sans, FontWeight.Normal, 13f, 18f)),
    )

    private val prayerStyles = setOf("prayerDisplay", "prayerBody", "prayerResponse", "rubric")

    private fun assertStyles(prayerScale: Float, expectedPrayerFactor: Float) {
        specs(typography(prayerScale)).forEach { (name, pair) ->
            val (style, spec) = pair
            val factor = if (name in prayerStyles) expectedPrayerFactor else 1f
            assertEquals(spec.family, style.fontFamily, "$name family")
            assertEquals(spec.weight, style.fontWeight, "$name weight")
            assertEquals(spec.size * factor, style.fontSize.value, 1e-4f, "$name size @ $prayerScale")
            val lineHeight = if (name in prayerStyles) prayerLineHeight(spec.size, spec.lineHeight, PrayerScale.coerce(prayerScale)) else spec.lineHeight
            assertEquals(lineHeight * factor, style.lineHeight.value, 1e-4f, "$name lineHeight @ $prayerScale")
            assertEquals(true, style.fontSize.isSp && style.lineHeight.isSp, "$name uses sp (system font scale)")
        }
    }

    /** 기본 배율(1.0)이면 글자 크기 표와 같다. */
    @Test
    fun defaultScaleMatchesTypeTable() {
        // when & then
        assertStyles(prayerScale = 1f, expectedPrayerFactor = 1f)
    }

    /** 기도문 스타일만 글자 크기와 줄 높이가 배율만큼 커지고, UI 스타일은 그대로다. */
    @Test
    fun prayerStylesScaleSizeAndLineHeightUiStylesDoNot() {
        // when & then
        assertStyles(prayerScale = 1.5f, expectedPrayerFactor = 1.5f)
        assertStyles(prayerScale = 2.0f, expectedPrayerFactor = 2.0f)
        assertStyles(prayerScale = 0.9f, expectedPrayerFactor = 0.9f)
    }

    /** 배율 1.5부터 본문·응답 행간은 글자 크기의 1.5배로 줄고, 원래 더 좁은 제목·지시문 행간은 그대로다. */
    @Test
    fun largeScaleTightensPrayerLineHeight() {
        // when
        val below = typography(1.4f)
        val large = typography(1.5f)
        val max = typography(2.0f)

        // then
        assertEquals(34f * 1.4f, below.prayerBody.lineHeight.value, 1e-4f)
        assertEquals(20f * 1.5f * 1.5f, large.prayerBody.lineHeight.value, 1e-4f)
        assertEquals(20f * 2.0f * 1.5f, max.prayerResponse.lineHeight.value, 1e-4f)
        assertEquals(36f * 2.0f, max.prayerDisplay.lineHeight.value, 1e-4f)
        assertEquals(20f * 2.0f, max.rubric.lineHeight.value, 1e-4f)
    }

    /** 제목 스타일만 자간을 좁히고, 기도문 본문과 UI 본문의 자간은 0이다(KRDS 본문 자간 0). */
    @Test
    fun onlyTitlesAreTrackedTighter() {
        // when
        val t = typography(1f)

        // then
        assertEquals(-0.025f, t.prayerDisplay.letterSpacing.value, 1e-6f)
        assertEquals(-0.02f, t.titleLarge.letterSpacing.value, 1e-6f)
        assertEquals(-0.01f, t.titleMedium.letterSpacing.value, 1e-6f)
        listOf(t.prayerBody, t.prayerResponse, t.rubric, t.bodyLarge, t.bodyMedium, t.label, t.caption).forEach {
            assertEquals(0f, it.letterSpacing.value, 1e-6f)
        }
    }

    /** 기도문 배율은 0.9 이상 2.0 이하로 맞춘다. NaN은 1.0이다. */
    @Test
    fun prayerScaleIsClampedTo0_9Through2_0() {
        // when & then
        assertStyles(prayerScale = 3.0f, expectedPrayerFactor = 2.0f)
        assertStyles(prayerScale = 0.5f, expectedPrayerFactor = 0.9f)
        assertStyles(prayerScale = Float.NaN, expectedPrayerFactor = 1.0f)
    }

    /** [PrayerScale.coerce]는 범위 밖·무한대·NaN 값을 허용 범위로 맞춘다. */
    @Test
    fun prayerScaleCoerce() {
        // when & then
        assertEquals(0.9f, PrayerScale.coerce(0f))
        assertEquals(0.9f, PrayerScale.coerce(-1f))
        assertEquals(1.3f, PrayerScale.coerce(1.3f))
        assertEquals(2.0f, PrayerScale.coerce(Float.POSITIVE_INFINITY))
        assertEquals(1.0f, PrayerScale.coerce(Float.NaN))
    }

    /** 모든 스타일은 ink 색을 쓰고, 예식 지시문(rubric)만 inkMuted 색을 쓴다. */
    @Test
    fun stylesCarryInkAndRubricCarriesInkMuted() {
        // given
        val colors = oratioColors(OratioAccent.Green, darkTheme = false)

        // when & then
        specs(typography(1f)).forEach { (name, pair) ->
            val expected = if (name == "rubric") colors.inkMuted else colors.ink
            assertEquals(expected, pair.first.color, "$name colour")
        }
    }

    /** 고대비에서는 예식 지시문도 ink 색이 된다. */
    @Test
    fun highContrastRubricBecomesInk() {
        // given
        val hc = oratioColors(OratioAccent.Green, darkTheme = false, highContrast = true)

        // when & then
        assertEquals(hc.ink, typography(1f, highContrast = true).rubric.color)
    }

    /** 모든 스타일에 한국어(ko-KR) 로케일이 붙는다. */
    @Test
    fun stylesAreTaggedKorean() {
        // when & then
        specs(typography(1f)).forEach { (name, pair) ->
            assertEquals("ko-KR", pair.first.localeList?.first()?.toLanguageTag(), "$name locale")
        }
    }
}
