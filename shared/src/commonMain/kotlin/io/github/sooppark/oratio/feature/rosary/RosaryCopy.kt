package io.github.sooppark.oratio.feature.rosary

/**
 * The fixed Korean copy of the rosary screens (해요체, warm, no guilt words — RosaryLabelsTest checks
 * [ALL]). Copy that depends on the state is built in RosaryLabels and the UI-state builders.
 */
internal object RosaryCopy {
    const val TITLE = "묵주기도"

    const val HOME_DESCRIPTION = "화면 어디든 눌러 한 알씩 넘기고, 진동으로 단이 바뀐 것을 알 수 있어요."
    const val HOME_START = "묵주기도 시작"
    const val HOME_OPEN = "묵주기도 열기"

    const val RESUME_TITLE = "이어서 바칠 묵주기도"
    const val RESUME_ACTION = "이어서 바치기"
    const val PRAYED_AGAIN = "한 번 더 바치고 싶다면 아래에서 신비를 골라 시작해요."

    const val START_CAPTION = "화면 어디든 누르면 한 알씩 넘어가요."
    const val CONFIRM_YES = "네, 새로 시작해요"
    const val CONFIRM_NO = "아니요"

    const val HAPTICS_LABEL = "진동으로 알려 주기"
    const val HAPTICS_DESCRIPTION = "알마다 짧게, 한 단을 마치면 더 강하게 울려요. 다 마쳤을 때와 한 알 되돌렸을 때는 다른 진동으로 알려 드려요."
    const val NO_VIBRATOR = "이 기기는 진동을 낼 수 없어요. 화면과 스크린 리더로 위치를 알려 드려요."
    const val POWER_SAVING = "지금은 절전 모드라 진동이 울리지 않을 수 있어요. 위치는 화면과 스크린 리더로 알려 드려요."

    const val ORDER_TITLE = "묵주기도 순서"
    const val ORDER_NOTE = "기도문은 교회의 사용 허락을 받은 뒤에 함께 보여 드릴게요. 지금은 기도 이름과 순서만 안내해요."

    const val UNDO = "한 알 되돌리기"
    const val PRAYERS_LABEL = "지금 바칠 기도"
    const val NEXT_BEAD = "다음 알"
    const val NEXT_BEAD_ACTION = "다음 알로 넘기기"
    const val FINISH = "묵주기도 마치기"
    const val HINT = "기도를 바친 뒤 화면 어디든 누르면 다음 알로 넘어가요"
    const val HINT_CLOSING = "마침 기도를 바친 뒤 누르면 묵주기도를 마쳐요"

    const val COMPLETED_TITLE = "묵주기도를 마쳤어요"
    const val DONE = "확인"

    const val NO_SESSION_TITLE = "이어 갈 묵주기도가 없어요"
    const val NO_SESSION_MESSAGE = "신비를 골라 새로 시작해 볼까요?"
    const val NO_SESSION_ACTION = "돌아가기"

    val ALL: List<String> = listOf(
        TITLE, HOME_DESCRIPTION, HOME_START, HOME_OPEN, RESUME_TITLE, RESUME_ACTION, PRAYED_AGAIN,
        START_CAPTION, CONFIRM_YES, CONFIRM_NO, HAPTICS_LABEL, HAPTICS_DESCRIPTION, NO_VIBRATOR, POWER_SAVING, ORDER_TITLE, ORDER_NOTE,
        UNDO, PRAYERS_LABEL, NEXT_BEAD, NEXT_BEAD_ACTION, FINISH, HINT, HINT_CLOSING,
        COMPLETED_TITLE, DONE, NO_SESSION_TITLE, NO_SESSION_MESSAGE, NO_SESSION_ACTION,
    )
}
