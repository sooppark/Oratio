package io.github.sooppark.oratio

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sooppark.oratio.app.AppGraph
import io.github.sooppark.oratio.app.AppShell
import io.github.sooppark.oratio.app.LocalThemeAccent
import io.github.sooppark.oratio.app.SystemBarsEffect
import io.github.sooppark.oratio.app.rememberReduceMotion
import io.github.sooppark.oratio.app.resolveTheme
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.OratioTheme
import io.github.sooppark.oratio.core.designsystem.oratioColors
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar

/**
 * MainActivity(Android)와 MainViewController(iOS)가 호스팅하는 공용 UI 루트.
 *
 * 저장된 설정을 읽고, [AppGraph]의 TodayProvider로 "오늘"을 최신으로 유지하며(자정, 기도일 경계,
 * 시간대 변경, 앱으로 돌아올 때), 둘로 테마를 정해 시스템 바에 적용한다. 설정을 읽기 전(몇 밀리초)에는
 * 시스템 테마의 종이 색만 그리므로 내용이 잘못된 테마로 그려지는 일이 없다. 저장된 테마가 시스템과 다르면
 * 그 첫 종이 프레임(과 그 앞의 플랫폼 창 배경)이 잠깐 시스템 테마의 색으로 보이는데, 받아들이기로 한
 * 시작 시 깜빡임이다(docs/04).
 *
 * 내용: 4탭 셸([AppShell]).
 */
@Composable
fun App(graph: AppGraph) {
    val systemDark = isSystemInDarkTheme()
    val settings by remember(graph) { graph.settings.settings }.collectAsStateWithLifecycle(initialValue = null)
    val loaded = settings
    if (loaded == null) {
        Box(Modifier.fillMaxSize().background(oratioColors(OratioAccent.Green, systemDark).paper))
    } else {
        ThemedApp(graph, loaded, systemDark)
    }
}

@Composable
private fun ThemedApp(graph: AppGraph, settings: AppSettings, systemDark: Boolean) {
    val initialToday = remember(graph) { graph.today.snapshotNow(settings.prayerDayBoundary) }
    val today by remember(graph) { graph.today.today }.collectAsStateWithLifecycle(initialValue = initialToday)
    // Android 기기가 잠든 동안에는 타이머가 돌지 않는다. 앱이 돌아올 때마다 시계를 다시 읽는다.
    LifecycleResumeEffect(graph) {
        graph.today.refresh()
        onPauseOrDispose { }
    }

    val calendarDay = remember(today.calendarDate) { LiturgicalCalendar.dayOf(today.calendarDate) }
    val theme = resolveTheme(settings, calendarDay, systemDark)
    val reduceMotion = rememberReduceMotion()
    SystemBarsEffect(settings.themeMode, theme.darkTheme)

    OratioTheme(
        accent = theme.accent,
        darkTheme = theme.darkTheme,
        highContrast = theme.highContrast,
        prayerScale = theme.prayerScale,
        reduceMotion = reduceMotion,
    ) {
        CompositionLocalProvider(LocalThemeAccent provides theme.accent) {
            Box(Modifier.fillMaxSize().background(OratioTheme.colors.paper)) {
                AppShell(graph, reduceMotion)
            }
        }
    }
}
