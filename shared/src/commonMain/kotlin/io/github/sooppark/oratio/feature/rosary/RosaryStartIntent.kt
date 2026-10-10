package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery

/** 묵주기도 시작 화면에서 사용자가 하는 일. */
internal sealed interface RosaryStartIntent {
    /** 신비 묶음을 골랐다. */
    data class MysteryChosen(val mystery: RosaryMystery) : RosaryStartIntent

    /**
     * 시작 버튼. 다른 묵주기도가 진행 중이면 첫 번째는 확인만 묻고, 두 번째(네, 새로 시작해요)가 그것을 대체한다.
     */
    data object StartClicked : RosaryStartIntent

    /** 확인에서 아니요. */
    data object NewStartCancelled : RosaryStartIntent

    /** 이어서 바치기: 진행 중인 묵주기도를 이어 간다. */
    data object ResumeClicked : RosaryStartIntent

    data class HapticsChanged(val enabled: Boolean) : RosaryStartIntent

    /** 화면이 앞으로 왔다(열렸거나 백그라운드에서 돌아왔다). 절전 모드가 바뀌었을 수 있다. */
    data object ScreenResumed : RosaryStartIntent

    data object BackClicked : RosaryStartIntent
}

/** 시작 화면이 Route에 요청하는 일회성 일. */
internal sealed interface RosaryStartEffect {
    /** 시작이나 이어하기가 기록되었다. 방금 쓴 것을 읽는 기도 화면을 연다. */
    data object OpenPraying : RosaryStartEffect

    data object NavigateBack : RosaryStartEffect
}
