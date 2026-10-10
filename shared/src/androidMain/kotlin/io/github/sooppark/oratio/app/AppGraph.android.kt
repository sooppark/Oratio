package io.github.sooppark.oratio.app

import android.content.Context
import android.content.pm.ApplicationInfo
import io.github.sooppark.oratio.core.data.createDataComponents
import io.github.sooppark.oratio.platform.AndroidHaptics
import io.github.sooppark.oratio.platform.AndroidOfficialLinkLauncher

/**
 * Android 그래프. 프로세스마다 한 번만 호출한다(OratioApplication). 데이터베이스와 설정
 * DataStore는 인스턴스가 하나여야 한다. 앱이 debuggable이면 디버그 컨트롤이 있다.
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
