package io.github.sooppark.oratio.platform

import androidx.compose.runtime.Composable

/**
 * Speaks the rosary's progress (each move, then the completion) through the screen reader where
 * live regions are not reliable for it; null where they are (docs/02 §8-3 AC9).
 *
 * - Android: an announcement event (`View.announceForAccessibility`). TalkBack reads repeated
 *   content changes of the same node at most every so often (its window-content-change filter),
 *   so the counter as a live region was read only every other bead (docs/09 §5-1), and it cut the
 *   completion message off with the focus speech when the counter disappeared. Announcement
 *   events are not rate-limited and TalkBack queues them as uninterruptible. It may still read the
 *   focused counter's new state description now and then; that is the same text, so TalkBack
 *   drops it as a duplicate.
 * - iOS: null. Compose Multiplatform posts a VoiceOver announcement for every live-region change.
 */
@Composable
internal expect fun rememberProgressAnnouncer(): ((String) -> Unit)?
