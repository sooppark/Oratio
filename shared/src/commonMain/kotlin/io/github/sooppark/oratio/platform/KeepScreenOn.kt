package io.github.sooppark.oratio.platform

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Keeps the display on while this is composed and the app is resumed (docs/02 §8-3: the praying
 * screen). Released when the screen leaves, the app goes to the background or the process ends;
 * held again when the app returns (after a phone call, for example).
 */
@Composable
internal fun KeepScreenOnEffect() {
    val apply = rememberKeepScreenOnFlag()
    LifecycleResumeEffect(apply) {
        val release = KeepAwake.hold(apply)
        onPauseOrDispose { release() }
    }
}

/**
 * Counts the screens that want the display on. The platform flag is one global switch, so with a
 * quick back-and-reenter the old screen's release can run after the new screen's hold; counting
 * keeps the flag on until the last holder leaves (design review S7).
 */
internal class KeepAwakeHolders {
    private var holders = 0

    /** Adds a holder; returns the flag to apply (always on). Main thread only. */
    fun acquire(): Boolean {
        holders++
        return true
    }

    /** Removes a holder; returns the flag to apply (on while others still hold it). Main thread only. */
    fun release(): Boolean {
        holders = (holders - 1).coerceAtLeast(0)
        return holders > 0
    }

    /**
     * Adds a holder and applies the flag to the platform with [apply]; the returned function removes
     * that holder and applies the counted flag again. Main thread only.
     */
    fun hold(apply: (Boolean) -> Unit): () -> Unit {
        apply(acquire())
        return { apply(release()) }
    }
}

/** The process-wide count behind [KeepScreenOnEffect]. */
internal val KeepAwake = KeepAwakeHolders()

/**
 * Sets the platform's keep-awake flag: the Compose view's `keepScreenOn` (the window's
 * FLAG_KEEP_SCREEN_ON while it is shown) on Android, `UIApplication.idleTimerDisabled` on iOS.
 */
@Composable
internal expect fun rememberKeepScreenOnFlag(): (Boolean) -> Unit
