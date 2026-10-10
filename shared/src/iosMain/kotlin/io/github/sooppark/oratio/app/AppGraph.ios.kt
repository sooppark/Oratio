package io.github.sooppark.oratio.app

import io.github.sooppark.oratio.core.data.createDataComponents
import io.github.sooppark.oratio.platform.IosHaptics
import io.github.sooppark.oratio.platform.IosOfficialLinkLauncher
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
    )
}
