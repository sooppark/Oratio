package io.github.sooppark.oratio.app

import io.github.sooppark.oratio.core.data.createDataComponents
import io.github.sooppark.oratio.platform.IosHaptics
import io.github.sooppark.oratio.platform.IosOfficialLinkLauncher
import kotlin.experimental.ExperimentalNativeApi

/** The iOS graph, created on first use and kept for the process. Debug controls exist in debug binaries. */
@OptIn(ExperimentalNativeApi::class)
internal val iosAppGraph: AppGraph by lazy {
    val data = createDataComponents()
    assembleAppGraph(
        settings = data.settings,
        prayerRecords = data.prayerRecords,
        rosary = data.rosary,
        haptics = IosHaptics(),
        officialLinks = IosOfficialLinkLauncher(),
        novenas = data.novenas,
        config = AppConfig(isDebugBuild = Platform.isDebugBinary),
    )
}
