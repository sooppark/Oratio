package io.github.sooppark.oratio.core.designsystem.component

import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.OratioColors
import io.github.sooppark.oratio.core.designsystem.contrastRatio
import io.github.sooppark.oratio.core.designsystem.oratioColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * Novena marks (docs/03 §2-5, §6-6) in every theme: 5 accents × light/dark × normal/high contrast.
 * Words and numbers need 4.5:1 on the mark's fill; icons, and the outlines that carry a state,
 * need 3:1 (non-text contrast) against the fill or the surface around the cell.
 */
class NovenaMarkContrastTest {
    private class Combo(val label: String, val ratio: Double, val minimum: Double)

    private fun everyTheme(block: (String, OratioColors) -> List<Combo>): List<Combo> =
        OratioAccent.entries.flatMap { accent ->
            listOf(false, true).flatMap { dark ->
                listOf(false, true).flatMap { highContrast ->
                    val name = "$accent ${if (dark) "D" else "L"}${if (highContrast) " HC" else ""}"
                    block(name, oratioColors(accent, dark, highContrast))
                }
            }
        }

    private fun assertAllPass(combos: List<Combo>, expected: Int) {
        assertEquals(expected, combos.size, "matrix size")
        val failures = combos.filter { it.ratio < it.minimum }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n") { "${it.label}: ${it.ratio} < ${it.minimum}" })
    }

    @Test
    fun markWordsMeet4_5OnTheirFill() {
        val combos = everyTheme { theme, colors ->
            NovenaMark.entries.map { mark ->
                val style = novenaMarkStyle(mark, colors)
                Combo("$theme $mark word", contrastRatio(style.content, style.fill), 4.5)
            }
        }
        assertAllPass(combos, 20 * 6)
    }

    @Test
    fun markIconsAndOutlinesMeet3() {
        val combos = everyTheme { theme, colors ->
            NovenaMark.entries.flatMap { mark ->
                val style = novenaMarkStyle(mark, colors)
                val icon = Combo("$theme $mark icon", contrastRatio(style.icon, style.fill), 3.0)
                val outlines = if (mark.outlineCarriesState) {
                    listOf(colors.paper, colors.paperRaised).map { surface ->
                        Combo("$theme $mark outline", contrastRatio(style.outline, surface), 3.0)
                    }
                } else {
                    emptyList()
                }
                listOf(icon) + outlines
            } + Combo("$theme selection ring", contrastRatio(colors.ink, colors.paper), 3.0)
        }
        // Per theme: 6 icons, 4 state-carrying outlines × 2 surfaces, 1 selection ring.
        assertAllPass(combos, 20 * (6 + 8 + 1))
    }

    @Test
    fun everyMarkHasItsOwnIconAndLook() {
        // docs/02 §8-4: 완료·보충·가져옴·미완료·오늘·예정 never differ by colour alone — each has its own
        // icon, and in every theme its own fill/outline (the word comes from the feature's copy).
        assertEquals(NovenaMark.entries.size, NovenaMark.entries.map { it.icon }.toSet().size, "icons")
        everyTheme { theme, colors ->
            val looks = NovenaMark.entries.map { novenaMarkStyle(it, colors).let { s -> listOf(s.fill, s.outline, s.outlineWidth, s.dashed) } }
            assertEquals(NovenaMark.entries.size, looks.toSet().size, "$theme looks")
            emptyList()
        }
    }
}

