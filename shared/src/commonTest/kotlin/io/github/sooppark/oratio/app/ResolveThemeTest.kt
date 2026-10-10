package io.github.sooppark.oratio.app

import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.ThemeMode
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason
import io.github.sooppark.oratio.themeAccent
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ResolveThemeTest {
    private val ordinaryDay = LiturgicalDay(LocalDate(2026, 10, 3), LiturgicalSeason.ORDINARY, LiturgicalColor.GREEN)

    @Test
    fun themeModeDecidesDarkness() {
        // given
        val cases = listOf(
            Triple(ThemeMode.SYSTEM, false, false),
            Triple(ThemeMode.SYSTEM, true, true),
            Triple(ThemeMode.LIGHT, false, false),
            Triple(ThemeMode.LIGHT, true, false),
            Triple(ThemeMode.DARK, false, true),
            Triple(ThemeMode.DARK, true, true),
        )
        cases.forEach { (mode, systemDark, expected) ->
            // when
            val theme = resolveTheme(AppSettings(themeMode = mode), ordinaryDay, systemDark)

            // then
            assertEquals(expected, theme.darkTheme, "mode $mode, system dark $systemDark")
        }
    }

    @Test
    fun unpinnedAccentIsTheDaysThemeAccent() {
        // themeAccent(day)에 맡긴다(날 → 강조색 규칙은 ThemeAccent.kt가 가지며, 그 규칙이 바뀌어도 성립한다).
        listOf("2026-10-03", "2026-12-13", "2026-03-29", "2026-04-05", "2026-05-24", "2026-12-25").forEach { iso ->
            // given
            val day = LiturgicalCalendar.dayOf(LocalDate.parse(iso))

            // when & then
            assertEquals(themeAccent(day), resolveTheme(AppSettings(), day, systemDark = false).accent, iso)
        }
    }

    @Test
    fun pinnedAccentWinsOverEveryDayColour() {
        PinnedAccent.entries.forEach { pinned ->
            LiturgicalColor.entries.forEach { color ->
                // when
                val theme = resolveTheme(AppSettings(pinnedAccent = pinned), ordinaryDay.copy(color = color), systemDark = true)

                // then
                assertEquals(pinned.toOratioAccent(), theme.accent, "pinned $pinned on $color")
            }
        }
    }

    @Test
    fun pinMappingCoversEveryAccentOnce() {
        // when & then
        assertEquals(
            mapOf(
                PinnedAccent.GREEN to OratioAccent.Green,
                PinnedAccent.VIOLET to OratioAccent.Violet,
                PinnedAccent.ROSE to OratioAccent.Rose,
                PinnedAccent.GOLD to OratioAccent.Gold,
                PinnedAccent.RED to OratioAccent.Red,
            ),
            PinnedAccent.entries.associateWith { it.toOratioAccent() },
        )
        assertEquals(OratioAccent.entries.toSet(), PinnedAccent.entries.map { it.toOratioAccent() }.toSet())
    }

    @Test
    fun contrastAndPrayerScalePassThrough() {
        // when
        val theme = resolveTheme(AppSettings(highContrast = true, prayerScalePercent = 150), ordinaryDay, systemDark = false)

        // then
        assertEquals(true, theme.highContrast)
        assertEquals(1.5f, theme.prayerScale)
        assertEquals(1.0f, resolveTheme(AppSettings(), ordinaryDay, systemDark = false).prayerScale)
        assertEquals(2.0f, resolveTheme(AppSettings(prayerScalePercent = 200), ordinaryDay, systemDark = false).prayerScale)
        assertEquals(0.9f, resolveTheme(AppSettings(prayerScalePercent = 90), ordinaryDay, systemDark = false).prayerScale)
    }
}
