package io.github.sooppark.oratio.platform

/**
  * 묵주기도의 진동 패턴(docs/02 §8-3, docs/04 §5-4). 패턴마다 느낌이 달라서 보지 않고도
  * 위치를 따라갈 수 있다. MEDIUM 진동을 세면 단을 센다.
 */
internal enum class HapticPattern {
    /** 모든 알. */
    LIGHT,

    /** 단의 마지막 알: 단이 끝났다. */
    MEDIUM,

    /** 마무리 탭: 묵주기도가 끝났다. */
    SUCCESS,

    /** 알 하나 되돌림("한 알 되돌리기"): 두 번 울려, 잘못 누른 탭을 보지 않고도 알아챌 수 있다. */
    UNDO,
}

/** 진동을 느끼지 못할 수 있는 이유. 화면은 이를 알려 준다(위치는 어차피 늘 보이고 읽어 준다). */
internal enum class HapticAvailability { AVAILABLE, NO_VIBRATOR, POWER_SAVING }

/**
  * [HapticPattern]을 재생한다(Android `Vibrator`, iOS `UIFeedbackGenerator`). 메인 스레드에서 호출한다.
  * 시스템이 진동을 막는 곳에서는 소리 없이 넘어가며, 그 때문에 예외를 던지지 않는다.
 */
internal interface Haptics {
    fun play(pattern: HapticPattern)

    /** 탭이 예상되기 전에 생성기를 예열한다(iOS). Android에서는 아무것도 하지 않는다. */
    fun prepare()

    /** 묵주기도 화면이 재개될 때마다 다시 읽는다. 그 사이 절전 모드가 바뀔 수 있다. */
    fun availability(): HapticAvailability
}
