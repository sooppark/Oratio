package io.github.sooppark.oratio.core.data.novena

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

internal val FIXED_INSTANT: Instant = Instant.fromEpochMilliseconds(1_790_000_000_000L)

internal fun date(iso: String): LocalDate = LocalDate.parse(iso)

/** A novena for tests; [onDay] days are recorded on their planned date. */
internal fun testNovena(
    start: String = "2026-07-03",
    kind: NovenaKind = NovenaKind.FIFTY_FOUR,
    cycle: MysteryCycle = kind.defaultCycle,
    importedThrough: Int = 0,
    onDay: Iterable<Int> = emptyList(),
    extra: List<NovenaDayRecord> = emptyList(),
    shifts: List<NovenaShift> = emptyList(),
    ack: Int = 0,
    archived: Boolean = false,
    id: Long = 1,
): Novena {
    val base = Novena(
        id = id,
        kind = kind,
        startDate = date(start),
        cycle = cycle,
        importedThrough = importedThrough,
        intention = null,
        reminderTime = null,
        missedAcknowledgedThrough = ack,
        archived = archived,
        createdAt = FIXED_INSTANT,
        shifts = shifts,
        records = emptyMap(),
    )
    val records = onDay.associateWith { NovenaDayRecord(it, RecordKind.ON_DAY, base.plannedDate(it), FIXED_INSTANT) } +
        extra.associateBy { it.day }
    return base.copy(records = records)
}
