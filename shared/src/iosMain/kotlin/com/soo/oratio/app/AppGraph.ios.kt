package com.soo.oratio.app

import com.soo.oratio.core.data.createDataComponents
import com.soo.oratio.platform.IosHaptics
import com.soo.oratio.platform.IosOfficialLinkLauncher
import com.soo.oratio.platform.reminder.IosReminderNotifier
import kotlin.experimental.ExperimentalNativeApi

/** iOS 그래프. 처음 쓸 때 만들어 프로세스 동안 유지한다. 디버그 컨트롤은 디버그 바이너리에 있다. */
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
        notifier = IosReminderNotifier(),
    )
}
