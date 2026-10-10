package io.github.sooppark.oratio.feature.novena

/** 사용자가 지향 메모 편집기에서 하는 일. */
internal sealed interface NovenaIntentionIntent {
    /** [text]를 저장한다(앞뒤 공백 제거, 최대 500자, null이나 공백이면 메모를 지운다). */
    data class SaveClicked(val text: String?) : NovenaIntentionIntent

    data object BackClicked : NovenaIntentionIntent
}

/** 편집기가 Route에 요청하는 일회성 동작. */
internal sealed interface NovenaIntentionEffect {
    /** 메모를 저장했다: 편집기를 나간다. */
    data object Saved : NovenaIntentionEffect

    data object NavigateBack : NovenaIntentionEffect
}
