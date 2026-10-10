package io.github.sooppark.oratio.app.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

/**
 * 앱의 모든 목적지. 백 스택은 이 키들을 담고 kotlinx-serialization으로 저장되므로
 * ([appSavedStateConfiguration]) 키는 `@Serializable`이어야 하고 직렬화 가능한 인자만 가져야 한다.
 * sealed 계층이 모든 키를 자동으로 등록한다.
 *
 * 탭 루트와 기능 진입점은 이 파일에 둔다. 기능 안쪽 목적지는 이 패키지의 별도 파일에 둔다
 * (예: `NovenaKeys.kt`). sealed interface는 같은 패키지의 어느 파일에서든 하위 클래스를 받을 수 있어,
 * 기능끼리 같은 파일을 고치지 않게 된다.
 */
@Serializable
internal sealed interface AppKey : NavKey

/** 오늘 탭의 루트(F1 Today). */
@Serializable
internal data object TodayKey : AppKey

/** 기도 탭의 루트: 기도 기능마다 카드 하나. */
@Serializable
internal data object PrayKey : AppKey

/**
 * 기도 탭에서 여는 F2 묵주기도의 시작 화면. [mystery]는 미리 선택할 묶음이다(F3은 기도 일차에 해당하는
 * 묶음으로 연다). null이면 기도일의 묶음(RVM 38). 진행 중인 묵주기도는 항상 먼저 보여 주며(이어하기 카드),
 * 다른 묶음으로 시작하면 인라인 확인 뒤 그것을 대체한다.
 */
@Serializable
internal data class RosaryKey(val mystery: RosaryMystery? = null) : AppKey

/** 기도 탭에서 여는 F3 54일·9일기도. */
@Serializable
internal data object NovenaKey : AppKey

/** 함께 탭의 루트(F4는 나중에). */
@Serializable
internal data object TogetherKey : AppKey

/** 나 탭의 루트: 오늘 체크리스트에 보일 기도. */
@Serializable
internal data object MeKey : AppKey

/** 설정(나 탭 오른쪽 위 버튼에서 들어간다): 화면 모드, 테마 색, 앱 정보, 개발자. */
@Serializable
internal data object SettingsKey : AppKey

/** 디자인 시스템 카탈로그(디버그 빌드, 나 › 설정 › 개발자에서 들어간다). */
@Serializable
internal data object DesignCatalogKey : AppKey

/** 번들된 글꼴과 아이콘의 오픈소스 라이선스(나 › 설정에서 들어간다). */
@Serializable
internal data object LicensesKey : AppKey

/**
 * [AppKey]의 백 스택을 저장하고 복원한다. iOS에는 리플렉션이 없으므로 모든 키 타입을
 * `NavKey` 다형성용으로 여기에 등록한다. `rememberNavBackStack`이 이 구성을 요구한다.
 */
@OptIn(ExperimentalSerializationApi::class)
internal val appSavedStateConfiguration: SavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclassesOfSealed<AppKey>()
        }
    }
}
