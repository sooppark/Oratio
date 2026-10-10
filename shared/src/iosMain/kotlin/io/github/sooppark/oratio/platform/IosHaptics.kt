package io.github.sooppark.oratio.platform

import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType

/**
 * UIKit 피드백 생성기를 쓰는 [Haptics](docs/04 §5-4): LIGHT와 MEDIUM은 충격, 끝은 성공
 * 알림, 되돌리기는 경고 알림이다. 각 생성기는 재생한 뒤 다시 준비해 두어 다음 알이
 * 지연 없이 반응한다. 메인 스레드에서 만든다(앱 그래프가 그렇게 한다).
 *
 * 항상 [HapticAvailability.AVAILABLE]: 앱은 iOS 16부터 iPhone 전용이고(모두 Taptic
 * Engine이 있다) 시스템 "시스템 햅틱" 스위치는 읽을 수 없다. 그 경우는 화면 위치와
 * 스크린 리더로 보완한다.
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
