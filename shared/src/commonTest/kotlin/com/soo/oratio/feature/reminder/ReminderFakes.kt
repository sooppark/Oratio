package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.data.settings.SettingsRepository
import com.soo.oratio.platform.NotificationSettingsTarget
import com.soo.oratio.platform.ReminderNotifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

// 알림 테스트가 함께 쓰는 가짜 객체.

/** 실제 저장소처럼 정규화된 값만 저장하는 메모리 설정. */
internal class InMemorySettings(initial: AppSettings = AppSettings()) : SettingsRepository {
    val stored = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = stored

    override suspend fun update(transform: (AppSettings) -> AppSettings) = stored.update { transform(it).normalized() }
}

/** 받은 계획을 호출마다 기록하는 실행기. 기기의 알림 허용·정확한 알람 상태는 테스트가 바꾼다. */
internal class FakeReminderNotifier(
    var allowed: Boolean = true,
    var canRingOnTime: Boolean = true,
) : ReminderNotifier {
    /** `schedule` 호출마다 받은 계획. */
    val scheduled = mutableListOf<List<Reminder>>()
    val opened = mutableListOf<NotificationSettingsTarget>()

    override suspend fun schedule(reminders: List<Reminder>, now: LocalDateTime) {
        scheduled += reminders
    }

    override suspend fun notificationsAllowed(): Boolean = allowed

    override fun canRingOnTime(): Boolean = canRingOnTime

    override fun openSettings(target: NotificationSettingsTarget) {
        opened += target
    }
}

/** 테스트가 옮기는 시계. */
internal class MutableClock(var instant: Instant) : Clock {
    override fun now(): Instant = instant
}
