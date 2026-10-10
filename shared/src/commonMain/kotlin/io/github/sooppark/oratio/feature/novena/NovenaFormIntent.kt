package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.NovenaDraft
import kotlinx.datetime.LocalDate

/**
 * What the user does on the new/import form. The fields themselves (kind, cycle, text) are
 * transient input and stay in the screen (saveable Compose state, docs/04 §2-7); only the finished
 * draft is an intent.
 */
internal sealed interface NovenaFormIntent {
    /**
     * Starts [draft] on [prayerDay] (the prayer day shown in the form). A second tap while saving,
     * or after the novena was created, is ignored.
     */
    data class Submitted(val draft: NovenaDraft, val prayerDay: LocalDate) : NovenaFormIntent

    data object BackClicked : NovenaFormIntent
}

/** One-off things the form asks its Route to do. */
internal sealed interface NovenaFormEffect {
    /** The novena [novenaId] is stored: leave the form and open it. */
    data class Created(val novenaId: Long) : NovenaFormEffect

    data object NavigateBack : NovenaFormEffect
}
