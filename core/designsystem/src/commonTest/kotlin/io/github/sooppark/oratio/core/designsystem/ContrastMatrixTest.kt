package io.github.sooppark.oratio.core.designsystem

import kotlin.math.roundToLong
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * docs/03 §2-5: every pair below must pass, otherwise the build fails.
 * Also pins the measured values of §2-4, including the documented forbidden/limited pairs.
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

    // --- §2-5 matrix -------------------------------------------------------------------------

    @Test
    fun neutralTextMeets4_5OnEverySurface() = assertAllPass(neutralText(highContrast = false), 12)

    @Test
    fun accentSetPairsMeet4_5() = assertAllPass(accentSet(highContrast = false), 20)

    @Test
    fun accentTextMeets4_5OnPaperAndPaperRaised() = assertAllPass(accentText(highContrast = false), 20)

    @Test
    fun inkSubtleMeets3_0AsNonTextBoundary() = assertAllPass(nonTextBoundary(highContrast = false), 6)

    @Test
    fun highContrastModeKeepsTheWholeMatrixPassing() {
        assertAllPass(neutralText(highContrast = true), 12)
        assertAllPass(accentSet(highContrast = true), 20)
        assertAllPass(accentText(highContrast = true), 20)
        assertAllPass(nonTextBoundary(highContrast = true), 6)
    }

    @Test
    fun highContrastDividerReachesNonTextContrast() {
        // §2-6 swaps line for inkSubtle, so dividers become real 3:1 boundaries.
        val checks = modes.flatMap { dark ->
            val colors = oratioColors(OratioAccent.Green, dark, highContrast = true)
            surfaces(colors).map { (surface, bg) ->
                Check("line(HC)/$surface (${mode(dark)})", contrastRatio(colors.line, bg), 3.0)
            }
        }
        assertAllPass(checks, 6)
    }

    // --- §2-3 / §2-6 role mapping ---------------------------------------------------------------

    @Test
    fun accentSetIsBuiltFromExistingTokensOnly() {
        val light = ColorTokens.NeutralsLight
        val dark = ColorTokens.NeutralsDark
        OratioAccent.entries.forEach { accent ->
            val tokens = ColorTokens.accent(accent)
            val l = oratioColors(accent, darkTheme = false)
            assertEquals(tokens.accentLight, l.accent, "$accent accent L")
            assertEquals(light.paperRaised, l.onAccent, "$accent onAccent L")
            assertEquals(tokens.containerLight, l.accentContainer, "$accent accentContainer L")
            assertEquals(light.ink, l.onAccentContainer, "$accent onAccentContainer L")

            val d = oratioColors(accent, darkTheme = true)
            assertEquals(tokens.accentDark, d.accent, "$accent accent D")
            assertEquals(dark.paper, d.onAccent, "$accent onAccent D")
            assertEquals(dark.paperRaised, d.accentContainer, "$accent accentContainer D")
            assertEquals(tokens.accentDark, d.onAccentContainer, "$accent onAccentContainer D")
        }
    }

    @Test
    fun highContrastSwapsNeutralRolesOneStepDarkerAndKeepsAccents() {
        modes.forEach { dark ->
            val n = ColorTokens.neutrals(dark)
            OratioAccent.entries.forEach { accent ->
                val base = oratioColors(accent, dark, highContrast = false)
                val hc = oratioColors(accent, dark, highContrast = true)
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

    // --- §2-4 measured values, incl. forbidden / limited pairs ------------------------------------

    @Test
    fun neutralMeasurementsMatchSection2_4() {
        val expected = mapOf(
            "ink L" to listOf(14.17, 14.91, 12.99),
            "ink D" to listOf(14.64, 13.28, 15.56),
            "inkMuted L" to listOf(6.71, 7.06, 6.15),
            "inkMuted D" to listOf(8.62, 7.82, 9.16),
            "inkSubtle L" to listOf(3.62, 3.81, 3.32),
            "inkSubtle D" to listOf(4.91, 4.45, 5.21),
            "line L" to listOf(1.29, 1.36, 1.19),
            "line D" to listOf(1.45, 1.32, 1.54),
        )
        modes.forEach { dark ->
            val n = ColorTokens.neutrals(dark)
            val bgs = listOf(n.paper, n.paperRaised, n.paperSunken)
            listOf("ink" to n.ink, "inkMuted" to n.inkMuted, "inkSubtle" to n.inkSubtle, "line" to n.line)
                .forEach { (name, fg) ->
                    val key = "$name ${mode(dark)}"
                    assertEquals(expected.getValue(key), bgs.map { contrastRatio(fg, it).round2() }, key)
                }
        }
    }

    @Test
    fun accentMeasurementsMatchSection2_4() {
        // onAccent/accent L, onAccentContainer/container L, accent/paper L, accent/paperSunken L,
        // onAccent/accent D, accent/paperRaised D
        val expected = mapOf(
            OratioAccent.Green to listOf(6.22, 12.82, 5.91, 5.41, 7.59, 6.88),
            OratioAccent.Violet to listOf(8.16, 12.33, 7.75, 7.11, 7.75, 7.03),
            OratioAccent.Rose to listOf(5.11, 12.45, 4.86, 4.45, 8.11, 7.35),
            OratioAccent.Gold to listOf(4.96, 12.75, 4.72, 4.32, 9.25, 8.39),
            OratioAccent.Red to listOf(7.12, 12.09, 6.76, 6.20, 6.90, 6.26),
        )
        OratioAccent.entries.forEach { accent ->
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
            assertEquals(expected.getValue(accent), actual, accent.name)
        }
    }

    @Test
    fun inkSubtleIsNotTextSafe() {
        // Why inkSubtle is restricted to disabled state / boundaries (§2-1, §2-4).
        val light = ColorTokens.NeutralsLight
        listOf(light.paper, light.paperRaised, light.paperSunken).forEach {
            assertTrue(contrastRatio(light.inkSubtle, it) < 4.5, "inkSubtle L must stay a non-text colour")
        }
        val dark = ColorTokens.NeutralsDark
        assertTrue(contrastRatio(dark.inkSubtle, dark.paperRaised) < 4.5, "inkSubtle D on paperRaised")
    }

    @Test
    fun forbiddenPairAccentTextOnLightPaperSunken() {
        // §2-4 / §2-5: accent text on paperSunken (L) is forbidden because Rose and Gold fail.
        val failing = OratioAccent.entries.filter {
            val c = oratioColors(it, darkTheme = false)
            contrastRatio(c.accent, c.paperSunken) < 4.5
        }
        assertEquals(listOf(OratioAccent.Rose, OratioAccent.Gold), failing)
    }

    @Test
    fun accentTextOnLightContainerFailsForRoseAndGoldSoOnAccentContainerIsInk() {
        val ratios = OratioAccent.entries.associateWith {
            val tokens = ColorTokens.accent(it)
            contrastRatio(tokens.accentLight, tokens.containerLight).round2()
        }
        assertEquals(4.27, ratios[OratioAccent.Rose])
        assertEquals(4.24, ratios[OratioAccent.Gold])
        assertEquals(listOf(OratioAccent.Rose, OratioAccent.Gold), ratios.filterValues { it < 4.5 }.keys.toList())
    }

    @Test
    fun lineIsDecorativeOnly() {
        modes.forEach { dark ->
            val c = oratioColors(OratioAccent.Green, dark)
            surfaces(c).forEach { (surface, bg) ->
                assertTrue(contrastRatio(c.line, bg) < 3.0, "line/$surface (${mode(dark)}) is below 3:1 by design")
            }
        }
    }

    @Test
    fun lightContainerIsBarelyDistinguishableFromPaper() {
        // §2-3: 1.11–1.17:1 — selection must never be shown by the container surface alone.
        val ratios = OratioAccent.entries.map {
            val c = oratioColors(it, darkTheme = false)
            contrastRatio(c.accentContainer, c.paper).round2()
        }
        assertEquals(listOf(1.11, 1.15, 1.14, 1.11, 1.17), ratios)
    }

    private fun Double.round2(): Double = (this * 100).roundToLong() / 100.0
}
