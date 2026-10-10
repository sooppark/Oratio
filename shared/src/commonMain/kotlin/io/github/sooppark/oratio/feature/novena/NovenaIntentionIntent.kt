package io.github.sooppark.oratio.feature.novena

/** What the user does on the 지향 메모 editor. */
internal sealed interface NovenaIntentionIntent {
    /** Stores [text] (trimmed, at most 500 characters; null or blank clears the memo). */
    data class SaveClicked(val text: String?) : NovenaIntentionIntent

    data object BackClicked : NovenaIntentionIntent
}

/** One-off things the editor asks its Route to do. */
internal sealed interface NovenaIntentionEffect {
    /** The memo is stored: leave the editor. */
    data object Saved : NovenaIntentionEffect

    data object NavigateBack : NovenaIntentionEffect
}
