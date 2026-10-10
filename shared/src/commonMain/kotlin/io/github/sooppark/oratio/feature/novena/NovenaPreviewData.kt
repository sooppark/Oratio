package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.Intention
import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.NovenaDayRecord
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.novena.NovenaShift
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

// Fake state for the `@Preview`s of the 54일·9일기도 screens (CLAUDE.md "Compose UI 규칙"): fixed
// dates, the real pure state builders, and self-written placeholder text. No prayer text.

/** The prayer day every preview shows: day 12 of [PreviewOngoing]. */
internal val PreviewPrayerDay: LocalDate = LocalDate(2026, 7, 14)

/** The snapshot of [PreviewPrayerDay], noon in Seoul. */
internal val PreviewSnapshot = TodaySnapshot(PreviewPrayerDay, PreviewPrayerDay, TimeZone.of("Asia/Seoul"), LocalTime(3, 0))

private val PreviewInstant = Instant.fromEpochMilliseconds(1_790_000_000_000L)

private fun previewNovena(
    id: Long,
    start: LocalDate,
    kind: NovenaKind = NovenaKind.FIFTY_FOUR,
    cycle: MysteryCycle = kind.defaultCycle,
    importedThrough: Int = 0,
    onDay: Iterable<Int> = emptyList(),
    shifts: List<NovenaShift> = emptyList(),
    archived: Boolean = false,
    intention: String? = null,
): Novena {
    val base = Novena(
        id = id,
        kind = kind,
        startDate = start,
        cycle = cycle,
        importedThrough = importedThrough,
        intention = intention?.let(::Intention),
        reminderTime = null,
        missedAcknowledgedThrough = 0,
        archived = archived,
        createdAt = PreviewInstant,
        shifts = shifts,
        records = emptyMap(),
    )
    return base.copy(records = onDay.associateWith { NovenaDayRecord(it, RecordKind.ON_DAY, base.plannedDate(it), PreviewInstant) })
}

/** A 54-day novena on day 12 with days 1–11 prayed and a memo. */
internal val PreviewOngoing: Novena = previewNovena(1, LocalDate(2026, 7, 3), onDay = 1..11, intention = "직접 쓴 자리표시 지향 메모예요.")

/** A 54-day novena on day 12 whose days 6–11 have no record: the 기록이 없는 날 prompt shows. */
internal val PreviewMissed: Novena = previewNovena(2, LocalDate(2026, 7, 3), onDay = 1..5)

/** A 54-day novena begun elsewhere: days 1–8 imported, 이어 가기 once. */
internal val PreviewImported: Novena = previewNovena(
    id = 3,
    start = LocalDate(2026, 7, 3),
    importedThrough = 8,
    onDay = 9..11,
    shifts = listOf(NovenaShift(seq = 1, fromDay = 9, newDate = LocalDate(2026, 7, 11))),
)

/** A 9-day novena that is finished (all nine days prayed). */
internal val PreviewNineDone: Novena = previewNovena(4, LocalDate(2026, 7, 1), kind = NovenaKind.NINE, onDay = 1..9)

/** A 9-day novena on day 3. */
internal val PreviewNine: Novena = previewNovena(5, LocalDate(2026, 7, 12), kind = NovenaKind.NINE, onDay = 1..2)

/** A finished 54-day novena (past list). */
internal val PreviewFinished: Novena = previewNovena(6, LocalDate(2026, 5, 1), onDay = 1..54)

/** An archived 9-day novena (read-only). */
internal val PreviewArchived: Novena = previewNovena(7, LocalDate(2026, 6, 1), kind = NovenaKind.NINE, onDay = 1..4, archived = true)

internal val PreviewNovenaListEmpty: NovenaListUiState = novenaListUiState(emptyList(), PreviewPrayerDay)

internal val PreviewNovenaList: NovenaListUiState =
    novenaListUiState(listOf(PreviewOngoing, PreviewMissed, PreviewNine, PreviewFinished, PreviewArchived), PreviewPrayerDay)

internal val PreviewNovenaListAtCap: NovenaListUiState = novenaListUiState(
    listOf(PreviewOngoing, PreviewMissed, PreviewImported, PreviewNine),
    PreviewPrayerDay,
)

internal fun previewDetailState(novena: Novena): NovenaDetailUiState = novenaDetailUiState(novena, PreviewPrayerDay)

internal val PreviewDetailActions = NovenaDetailActions(
    onSetDone = { _, _, _ -> },
    onDayAction = { _, _, _ -> },
    onKeep = {},
    onContinue = {},
    onOpenRosary = {},
    onEditIntention = {},
    onArchive = {},
    onDelete = {},
)
