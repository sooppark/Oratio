package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.novena.Novena
import com.soo.oratio.core.data.settings.AngelusSlot
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.feature.novena.NovenaCopy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * 알림 설정 화면이 보여 주는 것(docs/02 §8-6). 라벨이 이미 붙어 있다.
 *
 * @property showBlockedCard 알림을 하나라도 켜 두었는데 기기에서 알림이 막혀 있다. 안내와 설정 열기 버튼을 보인다.
 * @property showExactAlarmCard Android에서 정확한 알람이 꺼져 있고 알림을 하나라도 켰다. 허용하지 않아도 알림은
 *   오지만 몇 분 어긋날 수 있다고 안내한다.
 */
internal data class ReminderSettingsUiState(
    val angelus: List<AngelusRowUi>,
    val rosary: TimedRowUi,
    /** 진행 중인 54일·9일기도마다 한 줄. 없으면 안내를 보인다. */
    val novenas: List<NovenaRowUi>,
    val showBlockedCard: Boolean,
    val showExactAlarmCard: Boolean,
)

internal data class AngelusRowUi(val slot: AngelusSlot, val label: String, val on: Boolean)

/** 켜짐과 시각(하루 안의 분)이 있는 한 줄. 꺼져 있어도 다음에 켤 때의 시각을 담는다. */
internal data class TimedRowUi(val on: Boolean, val minutesOfDay: Int)

internal data class NovenaRowUi(val id: Long, val title: String, val on: Boolean, val minutesOfDay: Int)

/**
 * 기기의 알림 상태. [allowed]가 null이면 아직 읽지 않았다. [canRingOnTime]이 false이면 정확한 알람이 꺼져 있다
 * (Android 12+).
 */
internal data class DeviceAccess(val allowed: Boolean? = null, val canRingOnTime: Boolean = true)

/** 묵주기도·54일기도 알림을 처음 켤 때의 시각(임시, docs/02 §8-6 P10). */
internal val DEFAULT_REMINDER_TIME: LocalTime = LocalTime(20, 0)

internal fun LocalTime.toMinutesOfDay(): Int = hour * 60 + minute

internal fun Int.toTimeOfDay(): LocalTime {
    val minutes = coerceIn(0, MINUTES_PER_DAY - 1)
    return LocalTime(minutes / 60, minutes % 60)
}

private const val MINUTES_PER_DAY = 24 * 60

/**
 * 알림 설정 화면의 상태. 진행 중인 기도([Novena.isActive])만 줄로 보이고, 같은 종류가 여럿이면 시작일을 붙여
 * 구별한다. 안내 카드는 알림을 하나라도 켠 경우에만 나온다.
 */
internal fun reminderSettingsUiState(
    settings: AppSettings,
    novenas: List<Novena>,
    prayerDay: LocalDate,
    access: DeviceAccess,
): ReminderSettingsUiState {
    val active = novenas.filter { it.isActive(prayerDay) }
    val perKind = active.groupingBy { it.kind }.eachCount()
    val anyOn = settings.angelusReminders.isNotEmpty() || settings.rosaryReminder != null || active.any { it.reminderTime != null }
    return ReminderSettingsUiState(
        angelus = AngelusSlot.entries.map { slot ->
            AngelusRowUi(slot, ReminderSettingsCopy.angelusLabel(slot), on = slot in settings.angelusReminders)
        },
        rosary = TimedRowUi(
            on = settings.rosaryReminder != null,
            minutesOfDay = (settings.rosaryReminder ?: DEFAULT_REMINDER_TIME).toMinutesOfDay(),
        ),
        novenas = active.map { novena ->
            NovenaRowUi(
                id = novena.id,
                title = NovenaCopy.listTitle(novena, sameKindActive = (perKind[novena.kind] ?: 0) > 1),
                on = novena.reminderTime != null,
                minutesOfDay = (novena.reminderTime ?: DEFAULT_REMINDER_TIME).toMinutesOfDay(),
            )
        },
        showBlockedCard = anyOn && access.allowed == false,
        showExactAlarmCard = anyOn && access.allowed == true && !access.canRingOnTime,
    )
}
