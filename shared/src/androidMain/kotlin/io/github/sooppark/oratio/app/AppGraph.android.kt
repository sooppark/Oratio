package io.github.sooppark.oratio.app

import android.content.Context
import android.content.pm.ApplicationInfo
import io.github.sooppark.oratio.core.data.createDataComponents
import io.github.sooppark.oratio.platform.AndroidHaptics
import io.github.sooppark.oratio.platform.AndroidOfficialLinkLauncher

/**
 * The Android graph. Call once per process (OratioApplication): the database and the settings
 * DataStore must have a single instance. Debug controls exist when the app is debuggable.
 */
fun createAppGraph(context: Context): AppGraph {
    val app = context.applicationContext
    val data = createDataComponents(app)
    return assembleAppGraph(
        settings = data.settings,
        prayerRecords = data.prayerRecords,
        rosary = data.rosary,
        haptics = AndroidHaptics(app),
        officialLinks = AndroidOfficialLinkLauncher(app),
        novenas = data.novenas,
        config = AppConfig(isDebugBuild = app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0),
    )
}
