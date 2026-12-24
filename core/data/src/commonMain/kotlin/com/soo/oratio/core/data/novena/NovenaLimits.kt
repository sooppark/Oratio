package com.soo.oratio.core.data.novena

/**
 * 동시에 진행할 수 있는 기도의 수(docs/02 §8-4: "동시 진행 개수 상한은 iOS 알림 예산에 맞춰"). iOS의
 * 대기 중 로컬 알림 예산에서 정한다(docs/04 §5-1).
 *
 * 예약 상수는 **잠정이며 F5(알림)가 소유한다**. 평소에는 삼종기도 3개와 묵주기도 1개가 반복 요청 하나씩이고
 * 기도마다 날짜 지정 요청이 [ROLLING_DAYS]개다. 반복이던 흐름이 날짜 지정으로 바뀌면 요청이 늘어나므로
 * [RESERVED_SPARE]가 그 자리를 맡는다(그래도 [IOS_PENDING_NOTIFICATION_LIMIT]를 넘으면 가장 늦은 날짜의 요청부터
 * 버린다). 예산: 9일·54일기도 4개 × 12일 + 3 + 1 + 12 = 64 ≤ 64.
 */
object NovenaLimits {
    /** iOS는 앱당 대기 중인 로컬 알림을 최대 64개까지 둔다. */
    const val IOS_PENDING_NOTIFICATION_LIMIT: Int = 64

    /** 삼종기도 6·12·18시: 평소 반복 요청 3개(잠정, F5). */
    const val RESERVED_ANGELUS: Int = 3

    /** 묵주기도: 평소 반복 요청 1개(잠정, F5). 그날 이미 바쳤으면 날짜 지정으로 바뀐다. */
    const val RESERVED_ROSARY: Int = 1

    /**
     * 반복이던 흐름이 날짜 지정으로 바뀔 때를 위한 여유분(잠정, F5): 부활 시기 경계 근처의 삼종기도,
     * 이미 바친 날의 묵주기도.
     */
    const val RESERVED_SPARE: Int = 12

    /** 기도마다 큐에 넣는 날짜 알림 수. 앱이 시작될 때 다시 채운다(잠정, F5). */
    const val ROLLING_DAYS: Int = 12

    /** 동시에 활성일 수 있는 기도 수([Novena.isActive]). */
    const val MAX_ACTIVE: Int = 4
}
