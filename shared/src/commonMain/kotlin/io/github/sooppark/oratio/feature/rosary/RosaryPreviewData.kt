package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryPreferences
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

// 묵주기도와 기도 홈 `@Preview`용 가짜 상태(docs/03 §9-2): 날짜를 고정한 순수 빌더이며 ViewModel이나
// 저장소는 없다. 기도 이름과 순서만 앱의 실제 콘텐츠에서 가져온다.

/** 2026-10-09 금요일 낮: 기도일은 달력 날짜이다. */
internal val PreviewSnapshot = TodaySnapshot(
    calendarDate = LocalDate(2026, 10, 9),
    prayerDay = LocalDate(2026, 10, 9),
    zone = TimeZone.of("Asia/Seoul"),
    boundary = LocalTime(3, 0),
)

/** 2026-10-10 01:30: 아직 9일의 기도일이다. */
internal val PreviewNightSnapshot = PreviewSnapshot.copy(calendarDate = LocalDate(2026, 10, 10))

/** 둘째 단, [PreviewSnapshot]과 같은 기도일. */
internal val PreviewProgress = RosaryProgress(RosaryMystery.entries.first(), section = 2, bead = 4, prayerDay = PreviewSnapshot.prayerDay)

/** 전날 시작해서, 카드가 어느 날로 셀지 말해 준다. */
internal val PreviewOldProgress = PreviewProgress.copy(prayerDay = LocalDate(2026, 10, 8))

internal fun previewStartState(
    progress: RosaryProgress? = null,
    prayedToday: Boolean = false,
    confirming: Boolean = false,
    snapshot: TodaySnapshot = PreviewSnapshot,
): RosaryStartUiState = buildRosaryStartUiState(
    snapshot = snapshot,
    progress = progress,
    preferences = RosaryPreferences(),
    prayedToday = prayedToday,
    choices = RosaryStartChoices(confirming = confirming),
    requested = null,
)

internal fun previewPrayingState(stepIndex: Int): RosaryPrayingUiState =
    buildRosaryPrayingUiState(
        PrayingSession.Active(RosaryMystery.entries.first(), stepIndex, RosaryMove.ADVANCED, PreviewSnapshot.prayerDay),
        currentPrayerDay = PreviewSnapshot.prayerDay,
    )

internal fun previewCompletedState(): RosaryPrayingUiState =
    buildRosaryPrayingUiState(PrayingSession.Finished(RosaryMystery.entries.first(), PreviewSnapshot.prayerDay), PreviewSnapshot.prayerDay)

internal fun previewHomeState(progress: RosaryProgress? = null, prayedToday: Boolean = false): RosaryHomeUiState =
    rosaryHomeState(PreviewSnapshot, progress, prayedToday)
