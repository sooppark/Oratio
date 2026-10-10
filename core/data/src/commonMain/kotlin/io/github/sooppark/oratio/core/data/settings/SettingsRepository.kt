package io.github.sooppark.oratio.core.data.settings

import kotlinx.coroutines.flow.Flow

/** 영속하는 [AppSettings]. 프로세스당 인스턴스는 하나다(앱 그래프가 소유한다). */
interface SettingsRepository {
    /** 현재 설정, 이후 모든 변경과 함께. 첫 값은 저장소를 읽은 뒤에 도착한다. */
    val settings: Flow<AppSettings>

    /**
     * 설정을 `transform(current)`로 원자적으로 바꾼다. 저장 전에 결과를 [AppSettings.normalized]로 맞추므로
     * 범위를 벗어난 값은 거절되지 않고 보정된다.
     */
    suspend fun update(transform: (AppSettings) -> AppSettings)
}
