package io.github.sooppark.oratio.feature.rosary

/** 사용자(와 화면의 생명주기)가 기도 화면에서 하는 일. */
internal sealed interface RosaryPrayingIntent {
    /** 탭 영역: 알 하나 앞으로(실수로 두 번 탭해도 한 번으로 센다). */
    data object AdvanceTapped : RosaryPrayingIntent

    /** "한 알 되돌리기". */
    data object UndoClicked : RosaryPrayingIntent

    /**
      * 화면이 앞에 있다(열렸거나 백그라운드에서 돌아왔다). 더블탭 간격이 지나면 탭이 다시 세어지고,
      * 다음 알이 곧바로 반응하도록 진동을 예열한다.
     */
    data object ScreenResumed : RosaryPrayingIntent

    /** 화면이 페이드 인·아웃 중이거나 앱이 백그라운드에 있다. 탭은 알로 세지 않는다. */
    data object ScreenPaused : RosaryPrayingIntent

    /** 뒤로, 완료 화면의 닫기, 기도 중인 묵주기도가 없을 때의 돌아가기. */
    data object BackClicked : RosaryPrayingIntent
}

/**
  * 기도 화면이 Route에 시키는 일회성 일. 진행과 완료 안내는 효과가 아니다.
  * 표시된 상태를 따른다(`RosaryPrayingScreen` 참고).
 */
internal sealed interface RosaryPrayingEffect {
    data object NavigateBack : RosaryPrayingEffect
}
