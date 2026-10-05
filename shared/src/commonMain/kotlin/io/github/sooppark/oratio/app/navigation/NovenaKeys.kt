package io.github.sooppark.oratio.app.navigation

import kotlinx.serialization.Serializable

// F3 54일·9일기도's inner destinations (the entry point NovenaKey lives in AppKey.kt). All on the 기도 tab.

/** Which form [NovenaFormKey] opens. */
@Serializable
internal enum class NovenaFormMode {
    /** 새 기도 시작: day 1 is the shown prayer day. */
    NEW,

    /** 진행 중인 기도 가져오기: a novena already prayed elsewhere (F7 onboarding may open it too). */
    IMPORT,
}

/** Start or bring in a novena. */
@Serializable
internal data class NovenaFormKey(val mode: NovenaFormMode) : AppKey

/** One novena: today, the 54칸/달력 views, the day panel, history and the memo. */
@Serializable
internal data class NovenaDetailKey(val novenaId: Long) : AppKey

/** Editing a novena's intention memo (지향 메모). */
@Serializable
internal data class NovenaIntentionKey(val novenaId: Long) : AppKey
