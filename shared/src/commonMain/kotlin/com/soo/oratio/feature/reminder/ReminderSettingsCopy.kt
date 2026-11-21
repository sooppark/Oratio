package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.settings.AngelusSlot

/**
 * 알림 설정 화면의 문구(docs/02 §8-6). 해요체이고 독촉하지 않는다. 정확한 알람 안내는 금지어 "늦게"를 피해
 * "지나서"로 쓰고(`GuiltWords`), 실제 지연의 크기("몇 분, 길게는 한 시간쯤")를 숨기지 않는다 — 시스템이 정확한 알람이
 * 없는 알람을 미룰 수 있는 상한이 한 시간이다(에뮬레이터 `dumpsys alarm`의 window).
 */
internal object ReminderSettingsCopy {

    // REVIEW: draft — 직접 쓴 안내 문구, 검수 전(docs/02 §8-6 P14).

    const val TITLE = "알림 설정"

    const val ANGELUS_SECTION = "삼종기도"
    const val ANGELUS_SUPPORTING = "부활 시기에는 '부활 삼종기도'로 알려 드려요."

    fun angelusLabel(slot: AngelusSlot): String = when (slot) {
        AngelusSlot.MORNING -> "아침 6시"
        AngelusSlot.NOON -> "낮 12시"
        AngelusSlot.EVENING -> "저녁 6시"
    }

    const val ROSARY_SECTION = "묵주기도"
    const val ROSARY_LABEL = "묵주기도 알림"
    const val ROSARY_DESCRIPTION = "정한 시각에 알려 드려요. 그날 이미 바쳤다면 알리지 않아요."
    const val ROSARY_TIME_LABEL = "묵주기도 알림 시각"

    const val NOVENA_SECTION = "54일·9일기도"
    const val NOVENA_SUPPORTING = "기도마다 시각을 정해요. 그날 기록을 남겼다면 알리지 않아요."
    const val NOVENA_EMPTY = "진행 중인 기도가 없어요. 54일·9일기도를 시작하면 여기서 알림을 켤 수 있어요."

    fun novenaTimeLabel(title: String): String = "$title 알림 시각"

    const val BLOCKED = "기기에서 알림이 꺼져 있어요. 기기 설정에서 알림을 허용하면 정한 시각에 알려 드려요."
    const val OPEN_NOTIFICATION_SETTINGS = "기기 설정 열기"

    const val EXACT_ALARM = "정확한 시각에 알려 드리려면 '알람 및 리마인더'를 허용해 주세요. 허용하지 않아도 알려 드리지만, 정한 시각에서 몇 분(길게는 한 시간쯤) 지나서 울릴 수 있어요."
    const val OPEN_EXACT_ALARM_SETTINGS = "알람 설정 열기"

    /** 모든 글(테스트용). */
    val all: List<String> = listOf(
        TITLE, ANGELUS_SECTION, ANGELUS_SUPPORTING, ROSARY_SECTION, ROSARY_LABEL, ROSARY_DESCRIPTION, ROSARY_TIME_LABEL,
        NOVENA_SECTION, NOVENA_SUPPORTING, NOVENA_EMPTY, BLOCKED, OPEN_NOTIFICATION_SETTINGS, EXACT_ALARM, OPEN_EXACT_ALARM_SETTINGS,
    ) + AngelusSlot.entries.map(::angelusLabel) + novenaTimeLabel("54일기도")
}
