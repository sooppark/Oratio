package com.soo.oratio.app.navigation

import kotlinx.serialization.Serializable

// F5 알림의 목적지. 나 탭의 설정에서 들어간다(AppKey.kt의 SettingsKey).

/** 알림 설정: 삼종기도·묵주기도·54일·9일기도 알림을 켜고 시각을 정하며, 기기에서 알림이 막혔을 때 안내한다. */
@Serializable
internal data object ReminderSettingsKey : AppKey
