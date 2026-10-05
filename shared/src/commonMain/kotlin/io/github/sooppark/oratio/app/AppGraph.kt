package io.github.sooppark.oratio.app

import io.github.sooppark.oratio.core.data.novena.NovenaRepository
import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.rosary.RosaryRepository
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
import io.github.sooppark.oratio.core.data.time.TodayProvider
import io.github.sooppark.oratio.platform.Haptics
import io.github.sooppark.oratio.platform.OfficialLinkLauncher
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/**
 * The app's object graph, wired by hand (docs/04 §3: about six dependencies, so a DI library
 * would add more than it saves; wiring errors are compile errors). One per process: Android's
 * `OratioApplication` holds it, iOS keeps a lazy singleton. Hosts only pass it to [App].
 *
 * Members are internal, so the host apps and the iOS framework header see an opaque type.
 *
 * @property debug developer controls; null in release builds.
 */
class AppGraph internal constructor(
    internal val settings: SettingsRepository,
    internal val prayerRecords: PrayerRecordRepository,
    internal val rosary: RosaryRepository,
    internal val haptics: Haptics,
    internal val today: TodayProvider,
    internal val officialLinks: OfficialLinkLauncher,
    internal val novenas: NovenaRepository,
    internal val config: AppConfig,
    internal val debug: DebugControls?,
)

/** Build facts the UI may branch on. */
internal data class AppConfig(val isDebugBuild: Boolean)

/**
 * Common wiring behind the platform factories (`createAppGraph(context)` on Android, `iosAppGraph`
 * on iOS). In a debug build "now" comes from [DebugControls]' offset clock, so its presets move the
 * whole app (today, prayer day, theme) without touching the device clock.
 */
internal fun assembleAppGraph(
    settings: SettingsRepository,
    prayerRecords: PrayerRecordRepository,
    rosary: RosaryRepository,
    haptics: Haptics,
    officialLinks: OfficialLinkLauncher,
    novenas: NovenaRepository,
    config: AppConfig,
    systemClock: Clock = Clock.System,
    zone: () -> TimeZone = { TimeZone.currentSystemDefault() },
): AppGraph {
    val debugClock = if (config.isDebugBuild) OffsetClock(systemClock) else null
    val today = TodayProvider(
        clock = debugClock ?: systemClock,
        zone = zone,
        boundary = settings.settings.map { it.prayerDayBoundary },
    )
    val debug = debugClock?.let { DebugControls(it, zone, onTimeChanged = today::refresh) }
    return AppGraph(settings, prayerRecords, rosary, haptics, today, officialLinks, novenas, config, debug)
}
