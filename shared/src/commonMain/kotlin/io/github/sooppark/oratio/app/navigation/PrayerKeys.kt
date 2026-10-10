package io.github.sooppark.oratio.app.navigation

import kotlinx.serialization.Serializable

/**
 * 기도 탭의 기도 상세: 기도문 전체를 보여 준다. 목록(`PrayKey`) 위에 push한다.
 * [prayerId]는 콘텐츠 JSON의 기도 id이며 직렬화 가능한 문자열이라 복원에도 살아남는다.
 * 모르는 id면 상세 화면이 "찾을 수 없어요" 상태를 보여 준다.
 */
@Serializable
internal data class PrayerDetailKey(val prayerId: String) : AppKey
