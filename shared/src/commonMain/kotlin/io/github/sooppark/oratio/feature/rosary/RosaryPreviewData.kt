package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryPreferences
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

// Fake state for the rosary and 기도 home `@Preview`s (docs/03 §9-2): pure builders with fixed
// dates, no ViewModel or storage. Only prayer names and the order come from the app's own content.

/** Friday 2026-10-09, daytime: the prayer day is the calendar day. */
internal val PreviewSnapshot = TodaySnapshot(
    calendarDate = LocalDate(2026, 10, 9),
    prayerDay = LocalDate(2026, 10, 9),
    zone = TimeZone.of("Asia/Seoul"),
    boundary = LocalTime(3, 0),
)

/** 01:30 on 2026-10-10: still the prayer day of the 9th. */
internal val PreviewNightSnapshot = PreviewSnapshot.copy(calendarDate = LocalDate(2026, 10, 10))

/** In the second decade, on the same prayer day as [PreviewSnapshot]. */
internal val PreviewProgress = RosaryProgress(RosaryMystery.entries.first(), section = 2, bead = 4, prayerDay = PreviewSnapshot.prayerDay)

/** Started the day before, so the card says which day it will count for. */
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

internal val PreviewStartActions = RosaryStartActions(
    onResume = {},
    onChoose = {},
    onStart = {},
    onCancelNewStart = {},
    onHapticsChange = {},
    onBack = {},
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
