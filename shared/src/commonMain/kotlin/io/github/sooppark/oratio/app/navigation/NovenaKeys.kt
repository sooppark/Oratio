package io.github.sooppark.oratio.app.navigation

import kotlinx.serialization.Serializable

// F3 54일·9일기도의 내부 목적지(진입점 NovenaKey는 AppKey.kt에 있다). 모두 기도 탭에 속한다.

/** [NovenaFormKey]가 여는 폼. */
@Serializable
internal enum class NovenaFormMode {
    /** 새 기도 시작: 1일차가 보이는 기도일이다. */
    NEW,

    /** 진행 중인 기도 가져오기: 이미 다른 곳에서 바친 9일기도(F7 온보딩도 열 수 있다). */
    IMPORT,
}

/** 9일기도를 시작하거나 가져온다. */
@Serializable
internal data class NovenaFormKey(val mode: NovenaFormMode) : AppKey

/** 9일기도 하나: 오늘, 54칸/달력 보기, 날짜 패널, 기록, 메모. */
@Serializable
internal data class NovenaDetailKey(val novenaId: Long) : AppKey

/** 9일기도의 지향 메모 편집(지향 메모). */
@Serializable
internal data class NovenaIntentionKey(val novenaId: Long) : AppKey
