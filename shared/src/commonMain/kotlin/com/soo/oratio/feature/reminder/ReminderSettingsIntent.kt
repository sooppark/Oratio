package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.settings.AngelusSlot

/** 사용자가 알림 설정 화면에서 하는 일. 바꿀 때마다 바로 저장하고 알림 계획이 다시 만들어진다. */
internal sealed interface ReminderSettingsIntent {
    data class AngelusToggled(val slot: AngelusSlot, val on: Boolean) : ReminderSettingsIntent

    data class RosaryToggled(val on: Boolean) : ReminderSettingsIntent

    data class RosaryTimeChanged(val minutesOfDay: Int) : ReminderSettingsIntent

    data class NovenaToggled(val id: Long, val on: Boolean) : ReminderSettingsIntent

    data class NovenaTimeChanged(val id: Long, val minutesOfDay: Int) : ReminderSettingsIntent

    /** 권한 창(또는 요청 없이 확인한 결과)의 답. */
    data class PermissionAnswered(val allowed: Boolean) : ReminderSettingsIntent

    data object OpenNotificationSettings : ReminderSettingsIntent

    data object OpenExactAlarmSettings : ReminderSettingsIntent

    /** 화면이 다시 보인다(기기 설정에서 돌아왔을 수 있다). 기기의 알림 상태를 다시 읽는다. */
    data object ScreenResumed : ReminderSettingsIntent
}

/** 알림 설정 화면이 Route에 시키는 일회성 일. */
internal sealed interface ReminderSettingsEffect {
    /** 알림 권한 창을 띄운다(알림을 켰는데 기기에서 막혀 있을 때만). */
    data object RequestPermission : ReminderSettingsEffect
}
