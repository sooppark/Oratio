package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.novena.Novena
import com.soo.oratio.core.data.novena.NovenaLimits
import com.soo.oratio.core.data.settings.AngelusSlot
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.data.time.PrayerDay
import com.soo.oratio.core.liturgy.LiturgicalCalendar
import com.soo.oratio.core.liturgy.LiturgicalSeason
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/*
 * 알림 계획(docs/04 §5-1, docs/02 §8-6 P2): 무엇을 언제 몇 개 알릴지는 여기의 순수 함수가 정하고, 플랫폼
 * 코드는 그 계획을 실행만 한다. 계획은 "앞으로의 알림 목록" 하나이고, Android는 그 맨 앞을 알람 하나로 걸고
 * iOS는 [packForIos]로 요청에 묶는다.
 */

/**
 * [from]부터의 알림을 흐름(삼종기도 슬롯 하나, 묵주기도, 기도 하나)마다 앞에서 [days]개씩, 현지 시각순으로
 * 만든다. [from]보다 이른 시각은 뺀다.
 *
 * - 알림은 기도일에 속한다. 알림 시각이 기도일 경계([AppSettings.prayerDayBoundary])보다 이르면 달력으로는
 *   다음 날 그 시각에 울린다(기도일 D의 01:00 알림은 D+1 01:00, docs/02 §8-6 P13).
 * - 삼종기도는 체크리스트로 취소하지 않는다(하루 한 줄이라 6·12·18 슬롯을 구별할 수 없다, P12). 이름은 그 기도일의
 *   시기를 따라 부활 시기에만 "부활 삼종기도"다.
 * - 묵주기도는 그 기도일이 [rosaryDone]이면 뺀다.
 * - 54일·9일기도는 [Novena.plannedDate]의 날들 가운데 보관하지 않았고 가져오지 않았고 기록이 없는 날만, 알림
 *   시각이 있을 때만 만든다.
 *
 * @param rosaryDone 묵주기도를 마친 기도일들(실제로는 오늘의 기도일 하나나 둘이다).
 * @param seasonOf 기도일의 전례 시기.
 */
internal fun planReminders(
    settings: AppSettings,
    novenas: List<Novena>,
    rosaryDone: Set<LocalDate>,
    from: LocalDateTime,
    days: Int = NovenaLimits.ROLLING_DAYS,
    seasonOf: (LocalDate) -> LiturgicalSeason = { LiturgicalCalendar.dayOf(it).season },
): List<Reminder> {
    val boundary = settings.prayerDayBoundary
    // 하루 전부터 훑는다. 경계 앞의 알림 시각이 어느 기도일에 속하든 빠지지 않게 하는 여유다.
    val firstPrayerDay = PrayerDay.of(from, boundary).plus(-1, DateTimeUnit.DAY)

    val all = buildList {
        settings.angelusReminders.forEach { slot -> addAll(angelusReminders(slot, from, boundary, days, firstPrayerDay, seasonOf)) }
        settings.rosaryReminder?.let { time -> addAll(rosaryReminders(time, from, boundary, days, firstPrayerDay, rosaryDone)) }
        novenas.forEach { novena -> addAll(novenaReminders(novena, from, boundary, days)) }
    }
    return all.sortedWith(compareBy({ it.at }, { it.id }))
}

private fun angelusReminders(
    slot: AngelusSlot,
    from: LocalDateTime,
    boundary: LocalTime,
    days: Int,
    firstPrayerDay: LocalDate,
    seasonOf: (LocalDate) -> LiturgicalSeason,
): List<Reminder> {
    val stream = "angelus-${slot.storageId}"
    return prayerDays(firstPrayerDay)
        .map { day -> day to fireAt(day, LocalTime(slot.hour, 0), boundary) }
        .filter { (_, at) -> at >= from }
        .take(days)
        .map { (day, at) ->
            val season = seasonOf(day)
            Reminder(
                id = "$stream-$day",
                kind = ReminderKind.ANGELUS,
                stream = stream,
                at = at,
                title = ReminderCopy.angelusTitle(season),
                body = ReminderCopy.angelusBody(slot, season),
            )
        }
        .toList()
}

private fun rosaryReminders(
    time: LocalTime,
    from: LocalDateTime,
    boundary: LocalTime,
    days: Int,
    firstPrayerDay: LocalDate,
    rosaryDone: Set<LocalDate>,
): List<Reminder> = prayerDays(firstPrayerDay)
    .filter { day -> day !in rosaryDone }
    .map { day -> day to fireAt(day, time, boundary) }
    .filter { (_, at) -> at >= from }
    .take(days)
    .map { (day, at) ->
        Reminder(
            id = "rosary-$day",
            kind = ReminderKind.ROSARY,
            stream = "rosary",
            at = at,
            title = ReminderCopy.ROSARY_TITLE,
            body = ReminderCopy.ROSARY_BODY,
        )
    }
    .toList()

private fun novenaReminders(novena: Novena, from: LocalDateTime, boundary: LocalTime, days: Int): List<Reminder> {
    val time = novena.reminderTime ?: return emptyList()
    if (novena.archived) return emptyList()
    val stream = "novena-${novena.id}"
    return ((novena.importedThrough + 1)..novena.length).asSequence()
        .filter { day -> day !in novena.records }
        .map { day -> day to fireAt(novena.plannedDate(day), time, boundary) }
        .filter { (_, at) -> at >= from }
        .take(days)
        .map { (day, at) ->
            Reminder(
                id = "$stream-d$day",
                kind = ReminderKind.NOVENA,
                stream = stream,
                at = at,
                title = ReminderCopy.novenaTitle(novena, day),
                body = ReminderCopy.novenaBody(novena, day),
            )
        }
        .toList()
}

/** [first]부터 하루씩 끝없이 이어지는 기도일. 호출하는 쪽이 `take`로 끊는다. */
private fun prayerDays(first: LocalDate): Sequence<LocalDate> = generateSequence(first) { it.plus(1, DateTimeUnit.DAY) }

/** 기도일 [prayerDay]의 [time] 알림이 울리는 현지 시각. [time]이 경계보다 이르면 다음 달력 날짜다. */
private fun fireAt(prayerDay: LocalDate, time: LocalTime, boundary: LocalTime): LocalDateTime =
    LocalDateTime(if (time >= boundary) prayerDay else prayerDay.plus(1, DateTimeUnit.DAY), time)

/**
 * Android 알람이 울렸을 때 게시할 알림: [scheduledAt] ≤ 시각 ≤ [now]이고 [now]보다 [grace] 안에 있는 것만이다.
 * 알람이 조금 늦게 울려도, 같은 시각의 알림이 여럿이어도 한 번씩만 게시하고, 오래된 알림은 버린다(재부팅 직후 등).
 *
 * 한계: 현지 벽시계의 차이로 잰다. 서머타임이 바뀌는 날에는 최대 한 시간 어긋나는데, [grace]를 가르는 경계에서만
 * 영향이 있고 한국은 서머타임이 없다. 서머타임 지역을 지원할 때 시간대를 받도록 바꾼다.
 */
internal fun dueOnAlarm(
    reminders: List<Reminder>,
    scheduledAt: LocalDateTime,
    now: LocalDateTime,
    grace: Duration = 60.minutes,
): List<Reminder> = reminders
    .filter { it.at in scheduledAt..now && now.asWallClock() - it.at.asWallClock() <= grace }
    .sortedWith(compareBy({ it.at }, { it.id }))

private fun LocalDateTime.asWallClock() = toInstant(TimeZone.UTC)

/**
 * iOS 요청으로 묶는다(docs/02 §8-6 P3). 같은 흐름의 앞 [window]개가 하루 한 번 반복 트리거와 똑같으면(첫 알림이
 * 지금 이후 그 시각의 가장 가까운 순간이고, 이어서 연속된 날 같은 시각·같은 제목·본문) 반복 요청 하나로 하고,
 * 아니면 그 흐름의 알림을 날짜 지정 요청들로 한다.
 *
 * 반복 요청은 모두 남기고, 날짜 지정 요청은 가장 이른 것부터 [limit]까지만 둔다. 반복 요청의 id는 흐름 이름이고
 * 날짜 지정 요청의 id는 [Reminder.id]이므로 둘이 섞이지 않는다. [now] 이전의 알림은 뺀다.
 */
internal fun packForIos(
    reminders: List<Reminder>,
    now: LocalDateTime,
    window: Int = 7,
    limit: Int = NovenaLimits.IOS_PENDING_NOTIFICATION_LIMIT,
): List<IosRequest> {
    val repeating = mutableListOf<IosRequest>()
    val dated = mutableListOf<IosRequest>()
    reminders.filter { it.at > now }.groupBy { it.stream }.forEach { (stream, items) ->
        val sorted = items.sortedWith(compareBy({ it.at }, { it.id }))
        val first = sorted.first()
        if (repeatsDaily(sorted, window, now)) {
            repeating += IosRequest(stream, first.kind, stream, IosTrigger.Daily(first.at.time), first.title, first.body)
        } else {
            sorted.mapTo(dated) { IosRequest(it.id, it.kind, it.stream, IosTrigger.Dated(it.at), it.title, it.body) }
        }
    }
    val room = (limit - repeating.size).coerceAtLeast(0)
    return repeating.sortedBy { it.id } +
        dated.sortedWith(compareBy({ (it.trigger as IosTrigger.Dated).at }, { it.id })).take(room)
}

/**
 * 앞 [window]개가 반복 트리거 하나가 만들 알림과 똑같은가: 첫 알림이 [now] 이후 그 시각의 가장 가까운 순간이고,
 * 이어서 매일 같은 시각에 같은 제목·본문이 이어진다. 첫 알림이 그 순간이 아니면(오늘 알림을 건너뛴 묵주기도)
 * 반복 트리거는 건너뛴 오늘에도 울리므로 묶을 수 없다.
 */
private fun repeatsDaily(sorted: List<Reminder>, window: Int, now: LocalDateTime): Boolean {
    if (sorted.size < window) return false
    val head = sorted.take(window)
    val first = head.first()
    return first.at == nextOccurrenceOf(first.at.time, now) &&
        head.all { it.at.time == first.at.time && it.title == first.title && it.body == first.body } &&
        head.zipWithNext().all { (a, b) -> b.at.date == a.at.date.plus(1, DateTimeUnit.DAY) }
}

/** [now] 이후 현지 시각 [time]이 처음 오는 순간. */
private fun nextOccurrenceOf(time: LocalTime, now: LocalDateTime): LocalDateTime {
    val today = LocalDateTime(now.date, time)
    return if (today > now) today else LocalDateTime(now.date.plus(1, DateTimeUnit.DAY), time)
}
