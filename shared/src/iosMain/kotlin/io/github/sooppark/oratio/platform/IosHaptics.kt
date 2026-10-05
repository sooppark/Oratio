package io.github.sooppark.oratio.platform

import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType

/**
 * [Haptics] on UIKit feedback generators (docs/04 §5-4): LIGHT and MEDIUM impacts, a success
 * notification for the end and a warning notification for undo. Each generator is prepared again
 * after it plays, so the next bead responds without delay. Create on the main thread (the app
 * graph does).
 *
 * Always [HapticAvailability.AVAILABLE]: the app is iPhone-only from iOS 16 (all with a Taptic
 * Engine), and the system "시스템 햅틱" switch cannot be read; the position on screen and from the
 * screen reader covers that case.
 */
internal class IosHaptics : Haptics {
    private val light = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    private val medium = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
    private val notification = UINotificationFeedbackGenerator()

    override fun play(pattern: HapticPattern) {
        when (pattern) {
            HapticPattern.LIGHT -> light.run { impactOccurred(); prepare() }
            HapticPattern.MEDIUM -> medium.run { impactOccurred(); prepare() }
            HapticPattern.SUCCESS -> notification.run {
                notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
                prepare()
            }
            HapticPattern.UNDO -> notification.run {
                notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeWarning)
                prepare()
            }
        }
    }

    override fun prepare() {
        light.prepare()
        medium.prepare()
        notification.prepare()
    }

    override fun availability(): HapticAvailability = HapticAvailability.AVAILABLE
}
