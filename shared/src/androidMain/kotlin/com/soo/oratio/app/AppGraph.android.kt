package com.soo.oratio.app

import android.content.Context
import android.content.pm.ApplicationInfo
import com.soo.oratio.core.data.createDataComponents
import com.soo.oratio.platform.AndroidHaptics
import com.soo.oratio.platform.AndroidOfficialLinkLauncher
import com.soo.oratio.platform.reminder.AndroidReminderNotifier

/**
 * Android 그래프. 프로세스마다 한 번만 호출한다(OratioApplication). 데이터베이스와 설정
 * DataStore는 인스턴스가 하나여야 한다. 앱이 debuggable이면 디버그 컨트롤이 있다.
 *
 * @param notificationIcon 상태 막대에 보이는 알림 아이콘(단색 벡터 리소스). 리소스는 앱 모듈에 있어서 호스트가 넘긴다.
 */
fun createAppGraph(context: Context, notificationIcon: Int): AppGraph {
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
        notifier = AndroidReminderNotifier(app, notificationIcon),
    )
}
