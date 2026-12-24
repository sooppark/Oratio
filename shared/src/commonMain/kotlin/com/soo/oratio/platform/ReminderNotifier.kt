package com.soo.oratio.platform

import com.soo.oratio.feature.reminder.Reminder
import kotlinx.datetime.LocalDateTime

/** 시스템 설정에서 사용자가 직접 바꿔야 하는 곳. */
internal enum class NotificationSettingsTarget {
    /** 이 앱의 알림 허용(권한을 거부한 뒤 되돌릴 때). */
    NOTIFICATIONS,

    /** Android의 "알람 및 리마인더"(정확한 알람 허용). */
    EXACT_ALARM,
}

/**
 * 계획된 알림을 플랫폼에 올리는 실행기(docs/04 §5-1). 무엇을 알릴지는 정하지 않고, 받은 계획을 그대로 반영한다.
 * Android는 가장 이른 다음 알림에 알람 하나를 걸고 iOS는 요청으로 묶어 등록한다.
 */
internal interface ReminderNotifier {
    /**
     * [reminders](시각순, [now] 이후)를 플랫폼에 반영한다. 같은 알림을 다시 주면 교체되어 두 번 울리지
     * 않아야 하고, 목록에 없는 이전 알림은 없어져야 한다. 빈 목록이면 모두 없앤다.
     */
    suspend fun schedule(reminders: List<Reminder>, now: LocalDateTime)

    /** 기기에서 이 앱의 알림이 허용돼 있는가. */
    suspend fun notificationsAllowed(): Boolean

    /** 정한 시각에 정확히 울릴 수 있는가. Android 12+에서 정확한 알람 권한이 없으면 false, iOS는 항상 true. */
    fun canRingOnTime(): Boolean

    /** [target]의 시스템 설정 화면을 연다. */
    fun openSettings(target: NotificationSettingsTarget)
}

/** 아무것도 하지 않는 실행기. 테스트와 플랫폼 실행기가 연결되기 전의 기본값이다. */
internal object NoopReminderNotifier : ReminderNotifier {
    override suspend fun schedule(reminders: List<Reminder>, now: LocalDateTime) = Unit

    override suspend fun notificationsAllowed(): Boolean = true

    override fun canRingOnTime(): Boolean = true

    override fun openSettings(target: NotificationSettingsTarget) = Unit
}
