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

// 54일·9일기도 화면의 `@Preview`용 가짜 상태(CLAUDE.md "Compose UI 규칙"): 고정된
// 날짜, 실제 순수 상태 빌더, 직접 쓴 자리 표시 글. 기도문은 없다.

/** 모든 미리보기가 보여 주는 기도일: [PreviewOngoing]의 12일째. */
internal val PreviewPrayerDay: LocalDate = LocalDate(2026, 7, 14)

/** [PreviewPrayerDay]의 스냅샷, 서울 정오. */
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

/** 12일째이고 1–11일째를 바쳤으며 메모가 있는 54일기도. */
internal val PreviewOngoing: Novena = previewNovena(1, LocalDate(2026, 7, 3), onDay = 1..11, intention = "직접 쓴 자리표시 지향 메모예요.")

/** 12일째이고 6–11일째에 기록이 없는 54일기도: 기록이 없는 날 안내가 나온다. */
internal val PreviewMissed: Novena = previewNovena(2, LocalDate(2026, 7, 3), onDay = 1..5)

/** 다른 곳에서 시작한 54일기도: 1–8일째를 가져왔고 이어 가기를 한 번 했다. */
internal val PreviewImported: Novena = previewNovena(
    id = 3,
    start = LocalDate(2026, 7, 3),
    importedThrough = 8,
    onDay = 9..11,
    shifts = listOf(NovenaShift(seq = 1, fromDay = 9, newDate = LocalDate(2026, 7, 11))),
)

/** 끝난 9일기도(아홉 날을 모두 바침). */
internal val PreviewNineDone: Novena = previewNovena(4, LocalDate(2026, 7, 1), kind = NovenaKind.NINE, onDay = 1..9)

/** 3일째인 9일기도. */
internal val PreviewNine: Novena = previewNovena(5, LocalDate(2026, 7, 12), kind = NovenaKind.NINE, onDay = 1..2)

/** 끝난 54일기도(지난 목록). */
internal val PreviewFinished: Novena = previewNovena(6, LocalDate(2026, 5, 1), onDay = 1..54)

/** 보관된 9일기도(읽기 전용). */
internal val PreviewArchived: Novena = previewNovena(7, LocalDate(2026, 6, 1), kind = NovenaKind.NINE, onDay = 1..4, archived = true)

internal val PreviewNovenaListEmpty: NovenaListUiState = novenaListUiState(emptyList(), PreviewPrayerDay)

internal val PreviewNovenaList: NovenaListUiState =
    novenaListUiState(listOf(PreviewOngoing, PreviewMissed, PreviewNine, PreviewFinished, PreviewArchived), PreviewPrayerDay)

internal val PreviewNovenaListAtCap: NovenaListUiState = novenaListUiState(
    listOf(PreviewOngoing, PreviewMissed, PreviewImported, PreviewNine),
    PreviewPrayerDay,
)

internal fun previewDetailState(novena: Novena): NovenaDetailUiState = novenaDetailUiState(novena, PreviewPrayerDay)
