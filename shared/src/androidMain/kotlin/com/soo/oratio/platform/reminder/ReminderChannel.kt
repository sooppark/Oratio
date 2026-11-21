package com.soo.oratio.platform.reminder

import com.soo.oratio.feature.reminder.ReminderKind

/**
 * Android 알림 채널(docs/04 §5-1: 종류마다 채널을 나눠 서로 섞이지 않게 한다). 사용자가 시스템 설정에서 채널별로
 * 소리·표시를 바꾸므로 [id]는 한 번 내보낸 뒤에는 바꾸지 않는다. 이름과 설명은 시스템 설정에 보이는 문구라서
 * 해요체로 쓰고, 빠진 날을 탓하는 말은 쓰지 않는다.
 */
internal enum class ReminderChannel(val id: String, val label: String, val description: String) {
    ANGELUS("angelus", "삼종기도", "정해 둔 삼종기도 시간을 알려 줘요."),
    ROSARY("rosary", "묵주기도", "정해 둔 묵주기도 시간을 알려 줘요."),
    NOVENA("novena", "54일·9일기도", "정해 둔 54일·9일기도 시간을 알려 줘요."),
}

/** [kind]의 알림이 올라가는 채널. */
internal fun channelFor(kind: ReminderKind): ReminderChannel = when (kind) {
    ReminderKind.ANGELUS -> ReminderChannel.ANGELUS
    ReminderKind.ROSARY -> ReminderChannel.ROSARY
    ReminderKind.NOVENA -> ReminderChannel.NOVENA
}
