package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.novena.Novena
import com.soo.oratio.core.data.novena.NovenaLimits
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.liturgy.LiturgicalCalendar
import com.soo.oratio.core.liturgy.LiturgicalSeason
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/*
 * 알림 계획(docs/04 §5-1): 무엇을 언제 몇 개 알릴지는 여기의 순수 함수가 정하고, 플랫폼 코드는 그 계획을
 * 실행만 한다. 이 파일은 M0 골격이다 — 시그니처가 두 플랫폼 실행기와 [ReminderSync]의 계약이며, 본문은 다음
 * 단계에서 채운다.
 */

/**
 * [from]부터 [days]일 동안의 모든 알림을 현지 시각순으로 만든다. 지난 시각은 뺀다.
 *
 * @param rosaryDone 묵주기도를 마친 기도일들(실제로는 오늘의 기도일 하나뿐이다).
 * @param seasonOf 날짜의 전례 시기. 부활 시기에만 삼종기도 이름이 "부활 삼종기도"가 된다.
 */
internal fun planReminders(
    settings: AppSettings,
    novenas: List<Novena>,
    rosaryDone: Set<LocalDate>,
    from: LocalDateTime,
    days: Int = NovenaLimits.ROLLING_DAYS,
    seasonOf: (LocalDate) -> LiturgicalSeason = { LiturgicalCalendar.dayOf(it).season },
): List<Reminder> = emptyList()

/**
 * Android 알람이 울렸을 때 게시할 알림. [scheduledAt] ≤ at ≤ [now]이고 [now]보다 [grace] 안에 있는 것만이다.
 * 알람이 조금 늦게 울려도, 같은 시각의 알림이 여럿이어도 한 번씩만 게시하게 한다.
 */
internal fun dueOnAlarm(
    reminders: List<Reminder>,
    scheduledAt: LocalDateTime,
    now: LocalDateTime,
    grace: Duration = 60.minutes,
): List<Reminder> = emptyList()

/**
 * iOS 요청으로 묶는다. 같은 흐름의 앞 [window]일이 하루 한 번 반복 트리거와 똑같으면(같은 시각·같은 문구)
 * 반복 요청 하나, 아니면 날짜 지정 요청들로 한다. 반복 요청은 모두 남기고 가장 이른 날짜 지정 요청부터
 * [limit]개까지만 둔다.
 */
internal fun packForIos(
    reminders: List<Reminder>,
    now: LocalDateTime,
    window: Int = 7,
    limit: Int = NovenaLimits.IOS_PENDING_NOTIFICATION_LIMIT,
): List<IosRequest> = emptyList()
