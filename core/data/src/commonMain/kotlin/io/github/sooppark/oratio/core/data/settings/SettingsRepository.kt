package io.github.sooppark.oratio.core.data.settings

import kotlinx.coroutines.flow.Flow

/** Persistent [AppSettings]. One instance per process (the app graph owns it). */
interface SettingsRepository {
    /** Current settings, then every change. The first value arrives once storage is read. */
    val settings: Flow<AppSettings>

    /**
     * Atomically replaces the settings with `transform(current)`. The result is [AppSettings.normalized]
     * before it is stored, so out-of-range values are clamped rather than rejected.
     */
    suspend fun update(transform: (AppSettings) -> AppSettings)
}
