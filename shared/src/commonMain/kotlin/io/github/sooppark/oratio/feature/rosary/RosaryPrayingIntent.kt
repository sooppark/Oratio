package io.github.sooppark.oratio.feature.rosary

/** What the user (and the screen's lifecycle) does on the praying screen. */
internal sealed interface RosaryPrayingIntent {
    /** The tap area: one bead forward (an accidental double tap counts once). */
    data object AdvanceTapped : RosaryPrayingIntent

    /** "한 알 되돌리기". */
    data object UndoClicked : RosaryPrayingIntent

    /**
     * The screen is in front (opened, or back from the background): taps count again after the
     * double-tap gap, and the vibration is warmed up so the next bead responds at once.
     */
    data object ScreenResumed : RosaryPrayingIntent

    /** The screen is fading in or out, or the app is in the background: taps are not beads. */
    data object ScreenPaused : RosaryPrayingIntent

    /** 뒤로, 완료 화면의 닫기, 기도 중인 묵주기도가 없을 때의 돌아가기. */
    data object BackClicked : RosaryPrayingIntent
}

/**
 * One-off things the praying screen asks its Route to do. The progress and completion
 * announcements are not effects: they follow the displayed state (see `RosaryPrayingScreen`).
 */
internal sealed interface RosaryPrayingEffect {
    data object NavigateBack : RosaryPrayingEffect
}
