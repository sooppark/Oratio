package io.github.sooppark.oratio.feature.pray

/** 사용자가 기도 상세 화면에서 하는 일. */
internal sealed interface PrayerDetailIntent {
    data object BackClicked : PrayerDetailIntent
}

/** 기도 상세 화면이 Route에 요청하는 일회성 동작. */
internal sealed interface PrayerDetailEffect {
    data object NavigateBack : PrayerDetailEffect
}
