package io.github.sooppark.oratio.feature.me

import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.PinnedAccent
import io.github.sooppark.oratio.core.data.settings.ThemeMode
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

class SettingsUiStateTest {
    @Test
    fun themeModeAndPinnedAccentAreTakenAsStored() {
        // given
        val settings = AppSettings(themeMode = ThemeMode.DARK, pinnedAccent = PinnedAccent.ROSE)

        // when
        val state = settingsUiState(settings)

        // then
        assertEquals(ThemeMode.DARK, state.themeMode)
        assertEquals(PinnedAccent.ROSE, state.pinnedAccent)
        assertNull(settingsUiState(AppSettings()).pinnedAccent)
    }

    @Test
    fun chipLabelsNameEveryOptionInWords() {
        // when & then
        assertEquals(listOf("시스템 설정", "라이트", "다크"), ThemeMode.entries.map { it.label })
        assertEquals(listOf("녹색", "자색", "장미색", "금색", "홍색"), PinnedAccent.entries.map { it.label })
        assertEquals("자동", AUTO_ACCENT_LABEL)
    }

    @Test
    fun debugClockStatusShowsTheAppTimeAndPrayerDay() {
        // when
        val beforeBoundary = debugClockStatus(LocalDateTime.parse("2026-04-05T02:59:30"), LocalTime(3, 0), offset = (-181).days)

        // then
        assertEquals("앱 시각 2026-04-05 02:59:30 · 기도일 2026-04-04", beforeBoundary.summary)
        assertTrue(beforeBoundary.shifted)
        assertEquals("시계를 옮긴 상태예요. 앱을 다시 켜면 실제 시각으로 돌아가요.", beforeBoundary.note)

        // when
        val real = debugClockStatus(LocalDateTime.parse("2026-10-03T03:00:05"), LocalTime(3, 0), offset = Duration.ZERO)

        // then
        assertEquals("앱 시각 2026-10-03 03:00:05 · 기도일 2026-10-03", real.summary)
        assertFalse(real.shifted)
        assertEquals("실제 시각이에요.", real.note)
    }
}
