package com.soo.oratio.app

import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.data.settings.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals

class ResolveThemeTest {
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
            val theme = resolveTheme(AppSettings(themeMode = mode), systemDark)

            // then
            assertEquals(expected, theme.darkTheme, "mode $mode, system dark $systemDark")
        }
    }

    @Test
    fun contrastAndPrayerScalePassThrough() {
        // when
        val theme = resolveTheme(AppSettings(highContrast = true, prayerScalePercent = 150), systemDark = false)

        // then
        assertEquals(true, theme.highContrast)
        assertEquals(1.5f, theme.prayerScale)
        assertEquals(1.0f, resolveTheme(AppSettings(), systemDark = false).prayerScale)
        assertEquals(2.0f, resolveTheme(AppSettings(prayerScalePercent = 200), systemDark = false).prayerScale)
        assertEquals(0.9f, resolveTheme(AppSettings(prayerScalePercent = 90), systemDark = false).prayerScale)
    }
}
