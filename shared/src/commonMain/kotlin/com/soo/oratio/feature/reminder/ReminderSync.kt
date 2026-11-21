package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.novena.NovenaRepository
import com.soo.oratio.core.data.records.PrayerRecordRepository
import com.soo.oratio.core.data.settings.ChecklistItem
import com.soo.oratio.core.data.settings.SettingsRepository
import com.soo.oratio.core.data.time.PrayerDay
import com.soo.oratio.core.data.time.TodayProvider
import com.soo.oratio.platform.ReminderNotifier
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * 알림 계획을 읽어 [ReminderNotifier]에 올린다(docs/04 §5-1). 앱에서는 [inputChanges]가 바뀔 때마다와 앱이
 * 돌아올 때마다, Android에서는 알람과 시스템 방송이 올 때마다 부른다. [Mutex]로 직렬화해 두 동기화가 겹치지 않는다.
 *
 * 시계는 **실제 시계**다. 개발자 컨트롤의 시계 오프셋은 오늘 화면만 옮기고, OS 알람은 실제 시각에 울리기 때문이다.
 * 기기에서 알림이 막혀 있으면 계획 대신 빈 목록을 올려 이전 예약을 모두 없앤다.
 *
 * @param today 실제 시계를 쓰는 "오늘". 앱의 오늘([com.soo.oratio.app.AppGraph.today])과 달리 오프셋이 없다.
 */
@OptIn(ExperimentalCoroutinesApi::class) // flatMapLatest
internal class ReminderSync(
    private val settings: SettingsRepository,
    private val prayerRecords: PrayerRecordRepository,
    private val novenas: NovenaRepository,
    private val notifier: ReminderNotifier,
    private val today: TodayProvider,
    private val clock: Clock = Clock.System,
    private val zone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    private val mutex = Mutex()
    private val refreshRequests = MutableStateFlow(0)

    /** 다시 계산해야 할 때(앱 시작·복귀, 권한 변경)에 부른다. [inputChanges]가 한 번 더 나온다. */
    fun refresh() {
        refreshRequests.update { it + 1 }
    }

    /**
     * 알림 계획에 영향을 주는 입력이 바뀔 때마다 나온다: 설정, 54일·9일기도, 오늘 기도일의 체크, 새로고침 요청.
     * 오늘 기도일은 자정·경계에서 바뀌므로 그때도 나온다. 수집하는 동안에만 돈다.
     */
    val inputChanges: Flow<Unit> = combine(
        settings.settings,
        novenas.novenas,
        today.today.flatMapLatest { snapshot -> prayerRecords.completedOn(snapshot.prayerDay) },
        refreshRequests,
    ) { _, _, _, _ -> }

    /** 지금 기준의 계획을 플랫폼에 올린다. */
    suspend fun sync() = mutex.withLock {
        val now = nowLocal()
        val plan = if (notifier.notificationsAllowed()) plan(from = now, now = now) else emptyList()
        notifier.schedule(plan, now)
    }

    /**
     * Android 알람이 [scheduledAt]에 맞춰 울렸을 때: 데이터를 다시 읽어 계획하고, 게시해야 할 알림을 [post]에
     * 넘기고, 다음 알람을 건다. 다음 알람은 [post]가 실패해도 반드시 건다(알람 사슬이 끊기면 모든 알림이 멈춘다).
     */
    suspend fun onAlarm(scheduledAt: LocalDateTime, post: (List<Reminder>) -> Unit) = mutex.withLock {
        val now = nowLocal()
        val allowed = notifier.notificationsAllowed()
        val all = if (allowed) plan(from = minOf(scheduledAt, now), now = now) else emptyList()
        try {
            if (allowed) post(dueOnAlarm(all, scheduledAt, now))
        } finally {
            notifier.schedule(all.filter { it.at > now }, now)
        }
    }

    private fun nowLocal(): LocalDateTime = clock.now().toLocalDateTime(zone())

    /**
     * [from]부터의 알림 목록. 묵주기도를 마친 기도일은 [from]과 [now]의 기도일 둘을 읽는다(알람이 오래 늦게
     * 울려 두 기도일에 걸칠 수 있다).
     */
    private suspend fun plan(from: LocalDateTime, now: LocalDateTime): List<Reminder> {
        val current = settings.settings.first()
        val rosaryDone: Set<LocalDate> = setOf(from, now)
            .map { PrayerDay.of(it, current.prayerDayBoundary) }
            .filterTo(mutableSetOf()) { day -> ChecklistItem.ROSARY in prayerRecords.completedOn(day).first() }
        return planReminders(current, novenas.novenas.first(), rosaryDone, from)
    }
}
