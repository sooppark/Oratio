package io.github.sooppark.oratio.app

import androidx.compose.runtime.Composable
import io.github.sooppark.oratio.core.data.settings.ThemeMode

/**
 * Makes the system bars match the app theme, including when the app's theme mode differs from
 * the device setting (docs/06 §6-1). Call once at the root, inside the resolved theme.
 *
 * - Android: re-applies edge-to-edge with transparent bars whose icons suit [darkTheme].
 *   (MainActivity's first call uses the system setting, which covers the frames before this runs.)
 * - iOS: sets the window's `overrideUserInterfaceStyle` from [themeMode]; the status bar follows it.
 *   [ThemeMode.SYSTEM] leaves it unspecified — an override would make `isSystemInDarkTheme()`
 *   report the override instead of the device setting.
 */
@Composable
internal expect fun SystemBarsEffect(themeMode: ThemeMode, darkTheme: Boolean)
