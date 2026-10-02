package io.github.sooppark.oratio.core.designsystem

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals

class OratioTypographyTest {

    private val serif = FontFamily.Serif
    private val sans = FontFamily.SansSerif

    private fun typography(prayerScale: Float, highContrast: Boolean = false): OratioTypography {
        val colors = oratioColors(OratioAccent.Green, darkTheme = false, highContrast = highContrast)
        return oratioTypography(serif, sans, colors.ink, colors.inkMuted, prayerScale)
    }

    private class Spec(val family: FontFamily, val weight: FontWeight, val size: Float, val lineHeight: Float)

    /** docs/03 §4-2 table. */
    private fun specs(t: OratioTypography): Map<String, Pair<TextStyle, Spec>> = mapOf(
        "prayerDisplay" to (t.prayerDisplay to Spec(serif, FontWeight.SemiBold, 28f, 40f)),
        "prayerBody" to (t.prayerBody to Spec(serif, FontWeight.Normal, 20f, 34f)),
        "prayerResponse" to (t.prayerResponse to Spec(serif, FontWeight.SemiBold, 20f, 34f)),
        "rubric" to (t.rubric to Spec(sans, FontWeight.Normal, 14f, 20f)),
        "titleLarge" to (t.titleLarge to Spec(sans, FontWeight.SemiBold, 22f, 30f)),
        "titleMedium" to (t.titleMedium to Spec(sans, FontWeight.SemiBold, 18f, 26f)),
        "bodyLarge" to (t.bodyLarge to Spec(sans, FontWeight.Normal, 17f, 26f)),
        "bodyMedium" to (t.bodyMedium to Spec(sans, FontWeight.Normal, 15f, 22f)),
        "label" to (t.label to Spec(sans, FontWeight.Medium, 13f, 18f)),
        "caption" to (t.caption to Spec(sans, FontWeight.Normal, 12f, 16f)),
    )

    private val prayerStyles = setOf("prayerDisplay", "prayerBody", "prayerResponse", "rubric")

    private fun assertStyles(prayerScale: Float, expectedPrayerFactor: Float) {
        specs(typography(prayerScale)).forEach { (name, pair) ->
            val (style, spec) = pair
            val factor = if (name in prayerStyles) expectedPrayerFactor else 1f
            assertEquals(spec.family, style.fontFamily, "$name family")
            assertEquals(spec.weight, style.fontWeight, "$name weight")
            assertEquals(spec.size * factor, style.fontSize.value, 1e-4f, "$name size @ $prayerScale")
            assertEquals(spec.lineHeight * factor, style.lineHeight.value, 1e-4f, "$name lineHeight @ $prayerScale")
            assertEquals(true, style.fontSize.isSp && style.lineHeight.isSp, "$name uses sp (system font scale)")
        }
    }

    @Test
    fun defaultScaleMatchesTypeTable() = assertStyles(prayerScale = 1f, expectedPrayerFactor = 1f)

    @Test
    fun prayerStylesScaleSizeAndLineHeightUiStylesDoNot() {
        assertStyles(prayerScale = 1.5f, expectedPrayerFactor = 1.5f)
        assertStyles(prayerScale = 2.0f, expectedPrayerFactor = 2.0f)
        assertStyles(prayerScale = 0.9f, expectedPrayerFactor = 0.9f)
    }

    @Test
    fun prayerScaleIsClampedTo0_9Through2_0() {
        assertStyles(prayerScale = 3.0f, expectedPrayerFactor = 2.0f)
        assertStyles(prayerScale = 0.5f, expectedPrayerFactor = 0.9f)
        assertStyles(prayerScale = Float.NaN, expectedPrayerFactor = 1.0f)
    }

    @Test
    fun prayerScaleCoerce() {
        assertEquals(0.9f, PrayerScale.coerce(0f))
        assertEquals(0.9f, PrayerScale.coerce(-1f))
        assertEquals(1.3f, PrayerScale.coerce(1.3f))
        assertEquals(2.0f, PrayerScale.coerce(Float.POSITIVE_INFINITY))
        assertEquals(1.0f, PrayerScale.coerce(Float.NaN))
    }

    @Test
    fun stylesCarryInkAndRubricCarriesInkMuted() {
        val colors = oratioColors(OratioAccent.Green, darkTheme = false)
        specs(typography(1f)).forEach { (name, pair) ->
            val expected = if (name == "rubric") colors.inkMuted else colors.ink
            assertEquals(expected, pair.first.color, "$name colour")
        }
    }

    @Test
    fun highContrastRubricBecomesInk() {
        val hc = oratioColors(OratioAccent.Green, darkTheme = false, highContrast = true)
        assertEquals(hc.ink, typography(1f, highContrast = true).rubric.color)
    }

    @Test
    fun stylesAreTaggedKorean() {
        specs(typography(1f)).forEach { (name, pair) ->
            assertEquals("ko-KR", pair.first.localeList?.first()?.toLanguageTag(), "$name locale")
        }
    }
}
