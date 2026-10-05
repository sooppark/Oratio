package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.Intention
import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.NovenaDayRecord
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.novena.NovenaShift
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.time.PrayerDay
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

internal val TEST_INSTANT: Instant = Instant.fromEpochMilliseconds(1_790_000_000_000L)

internal fun day(iso: String): LocalDate = LocalDate.parse(iso)

/** The snapshot TodayProvider would emit at the Seoul local time [iso]. */
internal fun snapshotAt(iso: String, boundary: LocalTime = LocalTime(3, 0)): TodaySnapshot {
    val now = LocalDateTime.parse(iso)
    return TodaySnapshot(now.date, PrayerDay.of(now, boundary), TimeZone.of("Asia/Seoul"), boundary)
}

/** A novena for screen tests; [onDay] days are recorded on their planned date. */
internal fun novena(
    start: String = "2026-07-03",
    kind: NovenaKind = NovenaKind.FIFTY_FOUR,
    cycle: MysteryCycle = kind.defaultCycle,
    importedThrough: Int = 0,
    onDay: Iterable<Int> = emptyList(),
    extra: List<NovenaDayRecord> = emptyList(),
    shifts: List<NovenaShift> = emptyList(),
    ack: Int = 0,
    archived: Boolean = false,
    intention: String? = null,
    id: Long = 1,
): Novena {
    val base = Novena(
        id = id,
        kind = kind,
        startDate = day(start),
        cycle = cycle,
        importedThrough = importedThrough,
        intention = intention?.let(::Intention),
        reminderTime = null,
        missedAcknowledgedThrough = ack,
        archived = archived,
        createdAt = TEST_INSTANT,
        shifts = shifts,
        records = emptyMap(),
    )
    val records = onDay.associateWith { NovenaDayRecord(it, RecordKind.ON_DAY, base.plannedDate(it), TEST_INSTANT) } +
        extra.associateBy { it.day }
    return base.copy(records = records)
}
