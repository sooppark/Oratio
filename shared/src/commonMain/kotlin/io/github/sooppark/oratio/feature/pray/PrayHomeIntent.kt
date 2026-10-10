package io.github.sooppark.oratio.feature.pray

/** 사용자가 기도 탭 홈의 기도 목록에서 하는 일. */
internal sealed interface PrayHomeIntent {
    /** 목록의 기도 [id]를 눌렀다. */
    data class PrayerClicked(val id: String) : PrayHomeIntent
}

/** 기도 탭 홈이 Route에 요청하는 일회성 동작. */
internal sealed interface PrayHomeEffect {
    /** 기도 [id]의 상세 화면을 연다. */
    data class OpenPrayer(val id: String) : PrayHomeEffect
}
