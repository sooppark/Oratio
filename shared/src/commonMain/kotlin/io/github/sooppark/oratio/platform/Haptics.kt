package io.github.sooppark.oratio.platform

/**
 * The rosary's vibration patterns (docs/02 §8-3, docs/04 §5-4). Each one feels different, so the
 * position can be followed without looking: counting MEDIUM pulses counts decades.
 */
internal enum class HapticPattern {
    /** Every bead. */
    LIGHT,

    /** The last bead of a decade: the decade is finished. */
    MEDIUM,

    /** The closing tap: the rosary is finished. */
    SUCCESS,

    /** One bead taken back ("한 알 되돌리기"): a double pulse, so a stray tap on it is noticed without looking. */
    UNDO,
}

/** Why vibration may not be felt; the screens then say so (the position is always shown and spoken anyway). */
internal enum class HapticAvailability { AVAILABLE, NO_VIBRATOR, POWER_SAVING }

/**
 * Plays [HapticPattern]s (Android `Vibrator`, iOS `UIFeedbackGenerator`). Call on the main thread.
 * Silent where the system suppresses vibration; never throws for that.
 */
internal interface Haptics {
    fun play(pattern: HapticPattern)

    /** Warms the generators up before taps are expected (iOS); nothing on Android. */
    fun prepare()

    /** Read again whenever a rosary screen resumes: battery saver can change in between. */
    fun availability(): HapticAvailability
}
