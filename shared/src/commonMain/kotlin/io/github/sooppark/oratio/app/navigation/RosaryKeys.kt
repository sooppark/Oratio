package io.github.sooppark.oratio.app.navigation

import kotlinx.serialization.Serializable

/**
 * F2 기도 화면: 영역 전체가 알 카운터이며 시작 화면(`RosaryKey`) 위에 push한다.
 * 진행 중인 묵주기도를 저장소에서 읽으므로 인자가 없고 복원에도 살아남는다.
 * 앱 셸은 이 화면이 보이는 동안 탭 바를 숨기므로 기도 탭의 스택에만 있다.
 */
@Serializable
internal data object RosaryPrayingKey : AppKey
