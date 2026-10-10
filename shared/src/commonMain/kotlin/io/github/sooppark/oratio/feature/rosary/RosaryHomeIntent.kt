package io.github.sooppark.oratio.feature.rosary

/** What the user does on the 묵주기도 card of the 기도 home. */
internal sealed interface RosaryHomeIntent {
    /**
     * The card's one button. With a rosary in progress it is "이어서 바치기" (like the start screen's, a
     * rosary from another prayer day moves to this one first); otherwise it opens the start screen.
     */
    data object ActionClicked : RosaryHomeIntent
}

/** One-off things the card asks its Route to do. */
internal sealed interface RosaryHomeEffect {
    /** Open the start screen. */
    data object OpenStart : RosaryHomeEffect

    /** The resume is written: open the praying screen, with the start screen behind it. */
    data object OpenPraying : RosaryHomeEffect
}
