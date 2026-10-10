package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery

/** What the user does on the rosary start screen. */
internal sealed interface RosaryStartIntent {
    /** A mystery set was picked. */
    data class MysteryChosen(val mystery: RosaryMystery) : RosaryStartIntent

    /**
     * The start button. While another rosary is in progress the first one only asks for
     * confirmation; the second (네, 새로 시작해요) replaces it.
     */
    data object StartClicked : RosaryStartIntent

    /** 아니요 on the confirmation. */
    data object NewStartCancelled : RosaryStartIntent

    /** 이어서 바치기: continues the rosary in progress. */
    data object ResumeClicked : RosaryStartIntent

    data class HapticsChanged(val enabled: Boolean) : RosaryStartIntent

    /** The screen came to the front (opened, or back from the background): battery saver may have changed. */
    data object ScreenResumed : RosaryStartIntent

    data object BackClicked : RosaryStartIntent
}

/** One-off things the start screen asks its Route to do. */
internal sealed interface RosaryStartEffect {
    /** The start or resume is written: open the praying screen, which reads what was just written. */
    data object OpenPraying : RosaryStartEffect

    data object NavigateBack : RosaryStartEffect
}
