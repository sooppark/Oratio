package com.soo.oratio.feature.reminder

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/** 알림의 종류. 종류마다 알림 채널(Android)과 스레드(iOS)가 다르다. */
internal enum class ReminderKind { ANGELUS, ROSARY, NOVENA }

/**
 * 계획이 정한 알림 하나(docs/04 §5-1). [at]은 기기의 현지 벽시계 시각이다.
 *
 * @property id 결정적이다. 같은 알림은 언제 다시 계산해도 같은 id를 가진다. 예: `angelus-06-2026-04-05`,
 *   `rosary-2026-11-22`, `novena-7-d12`. 접두사가 종류마다 달라 서로 섞이지 않는다.
 * @property stream 같은 흐름(삼종기도 슬롯 하나, 묵주기도, 기도 하나)의 알림이 공유하는 이름. 예: `angelus-06`,
 *   `rosary`, `novena-7`. iOS가 흐름마다 반복 요청으로 묶을 수 있는지 볼 때와 Android 알림 태그에 쓴다.
 */
internal data class Reminder(
    val id: String,
    val kind: ReminderKind,
    val stream: String,
    val at: LocalDateTime,
    val title: String,
    val body: String,
)

/** iOS 알림 요청의 트리거. */
internal sealed interface IosTrigger {
    /** 매일 같은 시각에 반복한다(`UNCalendarNotificationTrigger`의 시·분, `repeats = true`). */
    data class Daily(val time: LocalTime) : IosTrigger

    /** 정해진 날짜와 시각에 한 번(년·월·일·시·분, `repeats = false`). */
    data class Dated(val at: LocalDateTime) : IosTrigger
}

/**
 * iOS가 등록할 요청 하나. 반복 요청의 [id]는 흐름 이름(예: `angelus-06`), 날짜 지정 요청의 [id]는 [Reminder.id]다.
 * 둘이 같은 흐름에 함께 있는 일은 없다.
 */
internal data class IosRequest(
    val id: String,
    val kind: ReminderKind,
    val stream: String,
    val trigger: IosTrigger,
    val title: String,
    val body: String,
)
