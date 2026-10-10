package io.github.sooppark.oratio.core.data.novena

/**
 * 동시에 진행할 수 있는 기도의 수(docs/02 §8-4: "동시 진행 개수 상한은 iOS 알림 예산에 맞춰"). iOS의
 * 대기 중 로컬 알림 예산에서 정한다(docs/04 §5-1).
 *
 * 예약 상수는 **잠정이며 F5(알림)가 소유한다**. F5는 묵주기도에도 날짜가 붙은 롤링 요청이 필요하다.
 * 그날 이미 답한 알림은 이후 날의 알림을 취소하지 않고 취소할 수 있어야 하기 때문이다(review S2).
 * 예산: 9일·54일기도 4개 × 12일 + 3 + 7 + 4 = 62 ≤ 64.
 */
object NovenaLimits {
    /** iOS는 앱당 대기 중인 로컬 알림을 최대 64개까지 둔다. */
    const val IOS_PENDING_NOTIFICATION_LIMIT: Int = 64

    /** 삼종기도 6·12·18시: 반복 트리거 3개(잠정, F5). */
    const val RESERVED_ANGELUS: Int = 3

    /** 묵주기도: 날짜가 붙은 알림 한 주 분량(잠정, F5). */
    const val RESERVED_ROSARY: Int = 7

    /** F5를 위한 여유분(예: 부활 삼종기도 스위치)(잠정, F5). */
    const val RESERVED_SPARE: Int = 4

    /** 기도마다 큐에 넣는 날짜 알림 수. 앱이 시작될 때 다시 채운다(잠정, F5). */
    const val ROLLING_DAYS: Int = 12

    /** 동시에 활성일 수 있는 기도 수([Novena.isActive]). */
    const val MAX_ACTIVE: Int = 4
}
