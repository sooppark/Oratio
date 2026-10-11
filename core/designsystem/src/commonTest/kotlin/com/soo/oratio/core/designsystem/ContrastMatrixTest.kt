package com.soo.oratio.core.designsystem

import kotlin.math.roundToLong
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * docs/03 §2-5: 아래 모든 색 쌍이 기준을 통과해야 하며, 하나라도 못 미치면 빌드가 실패한다.
 * §2-4에 적은 측정값과, 문서에 적은 금지·제한 쌍도 함께 고정한다.
 */
class ContrastMatrixTest {

    private class Check(val label: String, val ratio: Double, val minimum: Double) {
        val passes: Boolean get() = ratio >= minimum
    }

    private val modes = listOf(false, true)

    private fun mode(darkTheme: Boolean) = if (darkTheme) "D" else "L"

    private fun surfaces(colors: OratioColors) = listOf(
        "paper" to colors.paper,
        "paperRaised" to colors.paperRaised,
        "paperSunken" to colors.paperSunken,
    )

    private fun neutralText(highContrast: Boolean): List<Check> = modes.flatMap { dark ->
        val colors = oratioColors(OratioAccent.Green, dark, highContrast)
        listOf("ink" to colors.ink, "inkMuted" to colors.inkMuted).flatMap { (text, fg) ->
            surfaces(colors).map { (surface, bg) ->
                Check("$text/$surface (${mode(dark)})", contrastRatio(fg, bg), 4.5)
            }
        }
    }

    private fun accentSet(highContrast: Boolean): List<Check> = OratioAccent.entries.flatMap { accent ->
        modes.flatMap { dark ->
            val c = oratioColors(accent, dark, highContrast)
            listOf(
                Check("$accent onAccent/accent (${mode(dark)})", contrastRatio(c.onAccent, c.accent), 4.5),
                Check(
                    "$accent onAccentContainer/accentContainer (${mode(dark)})",
                    contrastRatio(c.onAccentContainer, c.accentContainer),
                    4.5,
                ),
            )
        }
    }

    private fun accentText(highContrast: Boolean): List<Check> = OratioAccent.entries.flatMap { accent ->
        modes.flatMap { dark ->
            val c = oratioColors(accent, dark, highContrast)
            listOf(
                Check("$accent accent/paper (${mode(dark)})", contrastRatio(c.accent, c.paper), 4.5),
                Check("$accent accent/paperRaised (${mode(dark)})", contrastRatio(c.accent, c.paperRaised), 4.5),
            )
        }
    }

    private fun nonTextBoundary(highContrast: Boolean): List<Check> = modes.flatMap { dark ->
        val colors = oratioColors(OratioAccent.Green, dark, highContrast)
        surfaces(colors).map { (surface, bg) ->
            Check("inkSubtle/$surface (${mode(dark)})", contrastRatio(colors.inkSubtle, bg), 3.0)
        }
    }

    private fun assertAllPass(checks: List<Check>, expectedCount: Int) {
        assertEquals(expectedCount, checks.size, "matrix size")
        val failures = checks.filterNot { it.passes }
        if (failures.isNotEmpty()) {
            fail(failures.joinToString(prefix = "Contrast below minimum:\n", separator = "\n") {
                "  ${it.label}: ${it.ratio.round2()} < ${it.minimum}"
            })
        }
    }

    // --- §2-5 대비 표 -------------------------------------------------------------------------

    /** ink·inkMuted 글자는 모든 바탕에서 4.5:1 이상이다. */
    @Test
    fun neutralTextMeets4_5OnEverySurface() {
        // when & then
        assertAllPass(neutralText(highContrast = false), 12)
    }

    /** 강조색 세트(onAccent/accent, onAccentContainer/accentContainer)는 4.5:1 이상이다. */
    @Test
    fun accentSetPairsMeet4_5() {
        // when & then
        assertAllPass(accentSet(highContrast = false), 24)
    }

    /** 강조색 글자는 paper·paperRaised 위에서 4.5:1 이상이다. */
    @Test
    fun accentTextMeets4_5OnPaperAndPaperRaised() {
        // when & then
        assertAllPass(accentText(highContrast = false), 24)
    }

    /** inkSubtle은 글자가 아닌 경계로서 3:1 이상이다. */
    @Test
    fun inkSubtleMeets3_0AsNonTextBoundary() {
        // when & then
        assertAllPass(nonTextBoundary(highContrast = false), 6)
    }

    /** 고대비 모드에서도 대비 표 전체가 통과한다. */
    @Test
    fun highContrastModeKeepsTheWholeMatrixPassing() {
        // when & then
        assertAllPass(neutralText(highContrast = true), 12)
        assertAllPass(accentSet(highContrast = true), 24)
        assertAllPass(accentText(highContrast = true), 24)
        assertAllPass(nonTextBoundary(highContrast = true), 6)
    }

    /** 고대비에서 구분선은 글자가 아닌 요소의 대비(3:1)에 이른다. */
    @Test
    fun highContrastDividerReachesNonTextContrast() {
        // given
        // §2-6은 line을 inkSubtle로 바꾸므로 구분선이 실제 3:1 경계가 된다.
        val checks = modes.flatMap { dark ->
            val colors = oratioColors(OratioAccent.Green, dark, highContrast = true)
            surfaces(colors).map { (surface, bg) ->
                Check("line(HC)/$surface (${mode(dark)})", contrastRatio(colors.line, bg), 3.0)
            }
        }

        // when & then
        assertAllPass(checks, 6)
    }

    // --- §2-3 / §2-6 역할 매핑 ---------------------------------------------------------------

    /** 강조색 세트는 기존 토큰만으로 만든다. */
    @Test
    fun accentSetIsBuiltFromExistingTokensOnly() {
        // given
        val light = ColorTokens.NeutralsLight
        val dark = ColorTokens.NeutralsDark
        OratioAccent.entries.forEach { accent ->
            val tokens = ColorTokens.accent(accent)

            // when
            val l = oratioColors(accent, darkTheme = false)
            val d = oratioColors(accent, darkTheme = true)

            // then
            assertEquals(tokens.accentLight, l.accent, "$accent accent L")
            assertEquals(light.paperRaised, l.onAccent, "$accent onAccent L")
            assertEquals(tokens.containerLight, l.accentContainer, "$accent accentContainer L")
            assertEquals(light.ink, l.onAccentContainer, "$accent onAccentContainer L")

            assertEquals(tokens.accentDark, d.accent, "$accent accent D")
            assertEquals(dark.paper, d.onAccent, "$accent onAccent D")
            assertEquals(dark.paperRaised, d.accentContainer, "$accent accentContainer D")
            assertEquals(tokens.accentDark, d.onAccentContainer, "$accent onAccentContainer D")
        }
    }

    /** 고대비는 중립색 역할을 한 단계 진하게 바꾸고 강조색은 그대로 둔다. */
    @Test
    fun highContrastSwapsNeutralRolesOneStepDarkerAndKeepsAccents() {
        modes.forEach { dark ->
            // given
            val n = ColorTokens.neutrals(dark)
            OratioAccent.entries.forEach { accent ->
                // when
                val base = oratioColors(accent, dark, highContrast = false)
                val hc = oratioColors(accent, dark, highContrast = true)

                // then
                assertEquals(n.inkMuted, base.inkMuted)
                assertEquals(n.ink, hc.inkMuted, "secondary text -> ink")
                assertEquals(n.inkMuted, hc.inkSubtle, "disabled/boundary -> inkMuted")
                assertEquals(n.inkSubtle, hc.line, "divider -> inkSubtle")
                assertEquals(base.ink, hc.ink)
                assertEquals(base.paper, hc.paper)
                assertEquals(base.paperRaised, hc.paperRaised)
                assertEquals(base.paperSunken, hc.paperSunken)
                assertEquals(base.accent, hc.accent)
                assertEquals(base.onAccent, hc.onAccent)
                assertEquals(base.accentContainer, hc.accentContainer)
                assertEquals(base.onAccentContainer, hc.onAccentContainer)
                assertTrue(hc.isHighContrast && !base.isHighContrast)
                assertEquals(dark, hc.isDark)
            }
        }
    }

    // --- §2-4 측정값(금지·제한 쌍 포함) ------------------------------------

    /** 중립색의 대비 측정값이 §2-4와 같다. */
    @Test
    fun neutralMeasurementsMatchSection2_4() {
        // given
        val expected = mapOf(
            "ink L" to listOf(15.02, 16.56, 15.02),
            "ink D" to listOf(15.37, 13.76, 16.33),
            "inkMuted L" to listOf(6.45, 7.11, 6.45),
            "inkMuted D" to listOf(8.91, 7.98, 9.47),
            "inkSubtle L" to listOf(3.26, 3.6, 3.26),
            "inkSubtle D" to listOf(3.87, 3.47, 4.11),
            "line L" to listOf(1.12, 1.23, 1.12),
            "line D" to listOf(1.33, 1.19, 1.41),
        )

        modes.forEach { dark ->
            val n = ColorTokens.neutrals(dark)
            val bgs = listOf(n.paper, n.paperRaised, n.paperSunken)
            // when & then
            listOf("ink" to n.ink, "inkMuted" to n.inkMuted, "inkSubtle" to n.inkSubtle, "line" to n.line)
                .forEach { (name, fg) ->
                    val key = "$name ${mode(dark)}"
                    assertEquals(expected.getValue(key), bgs.map { contrastRatio(fg, it).round2() }, key)
                }
        }
    }

    /** 강조색의 대비 측정값이 §2-4와 같다. */
    @Test
    fun accentMeasurementsMatchSection2_4() {
        // given
        // 순서: onAccent/accent L, onAccentContainer/container L, accent/paper L, accent/paperSunken L,
        // onAccent/accent D, accent/paperRaised D
        val expected = mapOf(
            OratioAccent.Blue to listOf(5.41, 14.74, 4.91, 4.91, 6.42, 5.75),
            OratioAccent.Green to listOf(6.32, 14.0, 5.73, 5.73, 7.59, 6.8),
            OratioAccent.Violet to listOf(8.3, 13.47, 7.52, 7.52, 7.76, 6.95),
            OratioAccent.Rose to listOf(5.2, 13.6, 4.71, 4.71, 8.11, 7.27),
            OratioAccent.Gold to listOf(5.05, 13.93, 4.58, 4.58, 9.26, 8.29),
            OratioAccent.Red to listOf(7.24, 13.2, 6.56, 6.56, 6.9, 6.18),
        )

        OratioAccent.entries.forEach { accent ->
            // when
            val l = oratioColors(accent, darkTheme = false)
            val d = oratioColors(accent, darkTheme = true)
            val actual = listOf(
                contrastRatio(l.onAccent, l.accent),
                contrastRatio(l.onAccentContainer, l.accentContainer),
                contrastRatio(l.accent, l.paper),
                contrastRatio(l.accent, l.paperSunken),
                contrastRatio(d.onAccent, d.accent),
                contrastRatio(d.accent, d.paperRaised),
            ).map { it.round2() }

            // then
            assertEquals(expected.getValue(accent), actual, accent.name)
        }
    }

    /** 앱 강조색(Blue) 글자는 옅은 강조색 면(버튼·칩·배지·응답 라벨 바탕) 위에서도 4.5:1 이상이다. */
    @Test
    fun blueAccentTextOnItsContainerMeets4_5() {
        modes.forEach { dark ->
            listOf(false, true).forEach { highContrast ->
                // given
                val c = oratioColors(OratioAccent.Blue, dark, highContrast)

                // when
                val ratio = contrastRatio(c.accent, c.accentContainer)

                // then
                assertTrue(ratio >= 4.5, "Blue accent/accentContainer (${mode(dark)}, HC=$highContrast): ${ratio.round2()}")
            }
        }
        assertEquals(4.82, contrastRatio(ColorTokens.accent(OratioAccent.Blue).accentLight, ColorTokens.accent(OratioAccent.Blue).containerLight).round2())
    }

    /** inkSubtle은 글자 색으로 쓰기에 대비가 모자란다. */
    @Test
    fun inkSubtleIsNotTextSafe() {
        // given
        // inkSubtle을 비활성 상태·경계에만 쓰는 이유다(§2-1, §2-4).
        val light = ColorTokens.NeutralsLight
        val dark = ColorTokens.NeutralsDark

        // when & then
        listOf(light.paper, light.paperRaised, light.paperSunken).forEach {
            assertTrue(contrastRatio(light.inkSubtle, it) < 4.5, "inkSubtle L must stay a non-text colour")
        }
        assertTrue(contrastRatio(dark.inkSubtle, dark.paperRaised) < 4.5, "inkSubtle D on paperRaised")
    }

    /** 라이트 paperSunken 위의 강조색 글자도 모든 강조색에서 4.5:1 이상이다(2026-10-11 회색 캔버스 개편 뒤로 금지 쌍이 없다). */
    @Test
    fun accentTextPassesOnLightPaperSunken() {
        // when
        val failing = OratioAccent.entries.filter {
            val c = oratioColors(it, darkTheme = false)
            contrastRatio(c.accent, c.paperSunken) < 4.5
        }

        // then
        assertEquals(emptyList(), failing)
    }

    /** Rose와 Gold는 라이트 컨테이너 위 강조색 글자가 4.5:1에 못 미쳐서, onAccentContainer를 ink로 쓴다. */
    @Test
    fun accentTextOnLightContainerFailsForRoseAndGoldSoOnAccentContainerIsInk() {
        // when
        val ratios = OratioAccent.entries.associateWith {
            val tokens = ColorTokens.accent(it)
            contrastRatio(tokens.accentLight, tokens.containerLight).round2()
        }

        // then
        assertEquals(4.27, ratios[OratioAccent.Rose])
        assertEquals(4.24, ratios[OratioAccent.Gold])
        assertEquals(listOf(OratioAccent.Rose, OratioAccent.Gold), ratios.filterValues { it < 4.5 }.keys.toList())
    }

    /** line은 장식용일 뿐이어서 모든 바탕에서 3:1 미만이다. */
    @Test
    fun lineIsDecorativeOnly() {
        modes.forEach { dark ->
            // given
            val c = oratioColors(OratioAccent.Green, dark)
            surfaces(c).forEach { (surface, bg) ->
                // when & then
                assertTrue(contrastRatio(c.line, bg) < 3.0, "line/$surface (${mode(dark)}) is below 3:1 by design")
            }
        }
    }

    /** 라이트 컨테이너는 paper와 거의 구분되지 않는다. */
    @Test
    fun lightContainerIsBarelyDistinguishableFromPaper() {
        // when
        // §2-3: 1.02–1.14:1이므로 컨테이너 면만으로 선택 상태를 나타내면 안 된다.
        val ratios = OratioAccent.entries.map {
            val c = oratioColors(it, darkTheme = false)
            contrastRatio(c.accentContainer, c.paper).round2()
        }

        // then
        assertEquals(listOf(1.02, 1.07, 1.12, 1.1, 1.08, 1.14), ratios)
    }

    private fun Double.round2(): Double = (this * 100).roundToLong() / 100.0
}
