package io.github.sooppark.oratio.core.designsystem.component

import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.OratioColors
import io.github.sooppark.oratio.core.designsystem.contrastRatio
import io.github.sooppark.oratio.core.designsystem.oratioColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * 모든 테마(강조색 5종 × 라이트·다크 × 일반·고대비)에서 노벤나 표식의 대비를 확인한다(docs/03 §2-5, §6-6).
 * 글자와 숫자는 표식 바탕 위에서 4.5:1, 아이콘과 상태를 나타내는 테두리는
 * 바탕 또는 칸 둘레 면에 대해 3:1(글자가 아닌 요소의 대비)이 필요하다.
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

    /** 표식의 글자는 바탕 위에서 4.5:1 이상이다. */
    @Test
    fun markWordsMeet4_5OnTheirFill() {
        // when
        val combos = everyTheme { theme, colors ->
            NovenaMark.entries.map { mark ->
                val style = novenaMarkStyle(mark, colors)
                Combo("$theme $mark word", contrastRatio(style.content, style.fill), 4.5)
            }
        }

        // then
        assertAllPass(combos, 20 * 6)
    }

    /** 표식의 아이콘과 상태를 나타내는 테두리는 3:1 이상이다. */
    @Test
    fun markIconsAndOutlinesMeet3() {
        // when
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

        // then
        // 테마마다 아이콘 6개, 상태를 나타내는 테두리 4개 × 면 2개, 선택 링 1개다.
        assertAllPass(combos, 20 * (6 + 8 + 1))
    }

    /** 표식마다 고유한 아이콘과 모양이 있다. */
    @Test
    fun everyMarkHasItsOwnIconAndLook() {
        // when & then
        // docs/02 §8-4: 완료·보충·가져옴·미완료·오늘·예정은 색만으로 구분하지 않는다. 표식마다 고유한
        // 아이콘이 있고, 모든 테마에서 고유한 바탕·테두리가 있다(글자는 기능의 문구에서 온다).
        assertEquals(NovenaMark.entries.size, NovenaMark.entries.map { it.icon }.toSet().size, "icons")
        everyTheme { theme, colors ->
            val looks = NovenaMark.entries.map { novenaMarkStyle(it, colors).let { s -> listOf(s.fill, s.outline, s.outlineWidth, s.dashed) } }
            assertEquals(NovenaMark.entries.size, looks.toSet().size, "$theme looks")
            emptyList()
        }
    }
}

