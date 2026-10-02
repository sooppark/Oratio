package io.github.sooppark.oratio

import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeAccentTest {

    @Test
    fun mapsEachLiturgicalColorToItsAccent() {
        assertEquals(OratioAccent.Green, LiturgicalColor.GREEN.toOratioAccent())
        assertEquals(OratioAccent.Violet, LiturgicalColor.VIOLET.toOratioAccent())
        assertEquals(OratioAccent.Rose, LiturgicalColor.ROSE.toOratioAccent())
        assertEquals(OratioAccent.Gold, LiturgicalColor.WHITE.toOratioAccent())
        assertEquals(OratioAccent.Red, LiturgicalColor.RED.toOratioAccent())
    }

    @Test
    fun everyAccentIsReachedExactlyOnce() {
        val accents = LiturgicalColor.entries.map { it.toOratioAccent() }
        assertEquals(OratioAccent.entries.toSet(), accents.toSet())
        assertEquals(accents.size, accents.toSet().size)
    }

    @Test
    fun unpinnedThemeFollowsTheDayColor() {
        LiturgicalColor.entries.forEach { color ->
            assertEquals(color.toOratioAccent(), themeAccent(day(color)), "color $color")
        }
    }

    @Test
    fun pinnedAccentWinsOverTheDayColor() {
        LiturgicalColor.entries.forEach { color ->
            OratioAccent.entries.forEach { pinned ->
                assertEquals(pinned, themeAccent(day(color), pinned), "color $color, pinned $pinned")
            }
        }
    }

    @Test
    fun datedCases2026() {
        assertTheme("2026-10-03", OratioAccent.Green) // 연중 평일
        assertTheme("2026-12-13", OratioAccent.Violet) // 대림 제3주일 — 장미색은 기본값이 아니다
        assertTheme("2026-03-29", OratioAccent.Red) // 주님 수난 성지 주일
        assertTheme("2026-04-02", OratioAccent.Gold) // 성목요일 (백색)
        assertTheme("2026-04-03", OratioAccent.Red) // 성금요일
        assertTheme("2026-04-05", OratioAccent.Gold) // 부활 대축일 (백색)
        assertTheme("2026-05-24", OratioAccent.Red) // 성령 강림
        assertTheme("2026-12-25", OratioAccent.Gold) // 주님 성탄 (백색)
    }

    private fun day(color: LiturgicalColor) =
        LiturgicalDay(LocalDate(2026, 10, 3), LiturgicalSeason.ORDINARY, color)

    private fun assertTheme(iso: String, expected: OratioAccent) {
        assertEquals(expected, themeAccent(LiturgicalCalendar.dayOf(LocalDate.parse(iso))), iso)
    }
}
