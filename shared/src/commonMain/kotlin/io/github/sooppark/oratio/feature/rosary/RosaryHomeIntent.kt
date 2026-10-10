package io.github.sooppark.oratio.feature.rosary

/** 사용자가 기도 홈의 묵주기도 카드에서 하는 일. */
internal sealed interface RosaryHomeIntent {
    /**
     * 카드의 버튼 하나. 진행 중인 묵주기도가 있으면 "이어서 바치기"이고(시작 화면의 것처럼, 다른 기도일의
     * 묵주기도는 먼저 이 기도일로 옮긴다), 없으면 시작 화면을 연다.
     */
    data object ActionClicked : RosaryHomeIntent
}

/** 카드가 Route에 요청하는 일회성 동작. */
internal sealed interface RosaryHomeEffect {
    /** 시작 화면을 연다. */
    data object OpenStart : RosaryHomeEffect

    /** 이어 가기를 기록했다: 시작 화면을 뒤에 두고 진행 화면을 연다. */
    data object OpenPraying : RosaryHomeEffect
}
