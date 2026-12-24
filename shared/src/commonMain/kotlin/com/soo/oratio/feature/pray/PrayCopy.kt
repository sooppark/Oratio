package com.soo.oratio.feature.pray

/** 기도 탭 화면 문구(해요체). 빠진 날·중단을 탓하는 말은 쓰지 않는다. */
internal object PrayCopy {
    const val HOME_TITLE = "기도"

    /** 묵주기도·54일기도 카드를 묶는 구역 제목: 앱이 순서와 횟수를 안내하며 함께 바치는 기도들. */
    const val GUIDED_SECTION_TITLE = "안내하며 바치는 기도"
    const val GUIDED_SECTION_SUPPORTING = "순서와 횟수를 앱이 세어 드려요."

    /** 목록 줄의 부제: 본문이 아직 앱에 없는 기도. */
    const val TEXT_PENDING_SUBTITLE = "본문은 준비 중이에요"

    const val DETAIL_UNAVAILABLE_TITLE = "본문은 아직 준비 중이에요"
    const val DETAIL_UNAVAILABLE_MESSAGE = "이 기도의 본문은 아직 앱에 담기지 않았어요. 준비되면 이곳에서 읽으실 수 있어요."

    /** 직접 옮긴 본문 아래의 안내. 공식 기도문으로 오해하지 않게 원문과 함께 알린다. */
    fun translatedNote(source: String): String = "원문: $source\n앱에서 직접 옮긴 글이라 공식 기도문과 표현이 다를 수 있어요."

    const val DETAIL_TEXT_SMALLER = "글자 작게"
    const val DETAIL_TEXT_LARGER = "글자 크게"

    /** 지금 기도문 글자 배율. 스크린 리더도 이 글을 읽는다. */
    fun detailScale(percent: Int): String = "글자 $percent%"

    const val DETAIL_NOT_FOUND_TITLE = "기도를 찾을 수 없어요"
    const val DETAIL_NOT_FOUND_MESSAGE = "기도 목록으로 돌아가 다른 기도를 골라 볼까요?"
}
