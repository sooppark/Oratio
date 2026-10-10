package io.github.sooppark.oratio.core.data.rosary

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * 진행 중인 묵주기도와 묵주기도 환경설정. 기기에만 저장한다. 프로세스당 인스턴스는 하나다
 * (앱 그래프가 소유한다). F5 알림이 알림 문구를 위해 [progress]를 읽으며, 여기서는 아무것도 예약하지 않는다.
 */
interface RosaryRepository {
    /** 진행 중인 묵주기도. 없거나 저장된 값이 불완전하거나 알 수 없으면 null. 이후 모든 변경과 함께. */
    val progress: Flow<RosaryProgress?>

    val preferences: Flow<RosaryPreferences>

    /** 진행 중인 묵주기도를 바꾼다(신비, 단, 구슬, 날짜를 한 번에 원자적으로 쓴다). */
    suspend fun save(progress: RosaryProgress)

    /** 진행 중인 묵주기도의 위치는 두고 날짜만 [prayerDay]로 옮긴다. 진행 중인 것이 없으면 아무것도 하지 않는다. */
    suspend fun redate(prayerDay: LocalDate)

    /** 진행 중인 묵주기도를 잊는다. [preferences]는 둔다. */
    suspend fun clear()

    suspend fun setHapticsEnabled(enabled: Boolean)
}
