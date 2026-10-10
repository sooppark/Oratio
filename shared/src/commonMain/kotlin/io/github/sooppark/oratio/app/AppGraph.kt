package io.github.sooppark.oratio.app

import io.github.sooppark.oratio.core.data.novena.NovenaRepository
import io.github.sooppark.oratio.core.data.records.PrayerRecordRepository
import io.github.sooppark.oratio.core.data.rosary.RosaryRepository
import io.github.sooppark.oratio.core.data.settings.SettingsRepository
import io.github.sooppark.oratio.core.data.time.TodayProvider
import io.github.sooppark.oratio.feature.pray.content.PrayerRepository
import io.github.sooppark.oratio.platform.Haptics
import io.github.sooppark.oratio.platform.OfficialLinkLauncher
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/**
 * 앱의 객체 그래프. 직접 연결한다(docs/04 §3: 의존성이 여섯 개쯤이라 DI 라이브러리는 얻는 것보다
 * 더하는 것이 많고, 연결 오류는 컴파일 오류가 된다). 프로세스마다 하나이다. Android는
 * `OratioApplication`이 들고 있고 iOS는 지연 싱글턴을 둔다. 호스트는 이것을 [App]에 넘기기만 한다.
 *
 * 멤버는 internal이어서 호스트 앱과 iOS 프레임워크 헤더에는 불투명한 타입으로 보인다.
 *
 * @property prayers 기도 목록과 본문(번들 목록 + 로컬 본문 파일). 기본값이 곧 앱의 연결이다.
 * @property debug 개발자 컨트롤. 릴리스 빌드에서는 null이다.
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
    internal val prayers: PrayerRepository = PrayerRepository(),
)

/** UI가 분기할 수 있는 빌드 사실. */
internal data class AppConfig(val isDebugBuild: Boolean)

/**
 * 플랫폼 팩토리(Android의 `createAppGraph(context)`, iOS의 `iosAppGraph`)가 공유하는 연결 코드.
 * 디버그 빌드에서는 "지금"이 [DebugControls]의 오프셋 시계에서 오므로, 그 프리셋이 기기 시계를
 * 건드리지 않고 앱 전체(오늘, 기도일, 테마)를 옮긴다.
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
