# 04. 기술 아키텍처 — KMP 골격·플랫폼 연동·전례력 엔진

> 목적: 툴체인, 모듈 구조, 플랫폼 연동 설계, 데이터·프라이버시, 전례력 엔진 명세와 테스트 케이스를 정해 골격 구현과 P0 구현의 기준으로 쓴다.
> 기준일 2026-09-28 리서치 / 2026-10-02 작성

## 1. 툴체인 (2026-09 기준 stable)
| 항목 | 버전 | 메모 | 리서치 근거 |
|---|---|---|---|
| Kotlin | 2.4.20 | 2.5.0 정식은 2026-12 예정 | 2.4.20(2026-09-07) stable. KGP 2.4.20 공식 호환: Gradle 7.6.3–9.7.0, AGP 8.5.2–9.3.1, Xcode 26.4 |
| Compose Multiplatform | 1.12.1 | iOS stable. Navigation 3는 1.10부터 iOS 지원 | 1.12.1(2026-09-22). 1.13.0-alpha01(2026-09-10): iOS Dynamic Type 개선, Android minSdk 24로 상향 |
| AGP | 9.3.1 | KGP 2.4.20 공식 호환 상한. 9.4.x는 호환표 밖이라 보류 | 9.4.1(2026-09-18) 최신, Gradle 9.6.0+·JDK 17 필요, 동작 미확인 |
| Gradle | AGP 9.3.1 최소 요구 이상, KGP 상한(9.7.0) 이하 | wrapper로 고정 | |
| JDK | 21 | Gradle 데몬 JDK는 `gradle/gradle-daemon-jvm.properties`(없으면 foojay에서 자동 설치), JVM·Android 바이트코드 대상은 `libs.versions.toml`의 `java`. 2026-10-05에 17 → 21 | Android Studio Rabbit 1이 데몬 JVM 기준 파일을 21로 생성 |
| Android Studio | Quail 2 (2026.1.2) 이상 | AGP 9.3을 지원하는 첫 버전(공식 호환표: Quail 1은 AGP 9.2까지) | developer.android.com/studio/releases 호환표 |
| Xcode | 로컬 26.6 (KGP 공식 테스트 버전은 26.4) | 2027-04부터 iOS 27 SDK 필수 → Kotlin 2.5.x로 올릴 계획 필요 | 2026-04-28부터 App Store 업로드에 Xcode 26+/iOS 26 SDK 필수. Xcode 27 지원 Kotlin 버전 미확인 |
| Android | compileSdk 37, targetSdk 36 (Play 필수), minSdk 26 | compileSdk 37은 CMP 1.12.1의 androidx.compose 1.12.1 AAR 메타데이터 요구(36이면 `checkDebugAarMetadata` 실패). 알림 채널(API 26)을 호환 분기 없이 사용 | Google Play 2026-08-31부터 신규·업데이트 앱 targetSdk 36 필수 / 골격(feat/kmp-scaffold) 빌드 결과 |
| iOS | 최소 16.0 | 잠금화면 위젯(iOS 16+) 대비 | CMP 1.11부터 iOS 최소 14, iosX64 타깃 제거 |

- iOS 타깃: `iosArm64`, `iosSimulatorArm64` (iosX64 없음).
- KSP 2.3.12는 core:data의 Room 3 컴파일러에 쓴다(타깃별 `kspAndroid`·`kspJvm`·`kspIosArm64`·`kspIosSimulatorArm64`, §2-1).

CMP 1.8.0(2025-05, iOS Stable) 이후 주요 변화 (리서치 ③)
| 버전 | 내용 |
|---|---|
| 1.9 (2025-09) | Web Beta, iOS preferredFrameRate·PlatformImeOptions |
| 1.10 (2026-01) | Navigation 3 전 플랫폼(iOS 포함), 공용 @Preview, Hot Reload stable, UIKit interop overlay, IME inputView·inputAccessoryView |
| 1.11 (2026-05) | iOS 실험적 네이티브 텍스트 입력(UIView/UITextInput), concurrent rendering 기본, native/web 최소 Kotlin 2.3.10 |
| 1.12 (2026-08-25) | Skia m150, iOS lazy 스크롤 성능 개선 |

---

## 2. 모듈 구조

### 2-1. AGP 9 규칙
- AGP 9.0(2026-01)부터 `org.jetbrains.kotlin.multiplatform`과 `com.android.application`/`library`를 한 모듈에 함께 쓸 수 없다.
  - Android 진입점은 `androidApp`으로 분리한다.
  - KMP 모듈은 `com.android.kotlin.multiplatform.library` 플러그인과 `kotlin { android { … } }` 설정을 쓴다(`androidLibrary {}`는 AGP 9.1부터 deprecated). 리소스가 필요한 모듈은 그 안에 `androidResources { enable = true }`, JVM 단위 테스트가 필요하면 `withHostTest {}`를 둔다.
- AGP 9는 built-in Kotlin이 기본이라 `kotlin-android` 플러그인을 쓰지 않는다.
- `android.newDsl=false` 같은 임시 opt-out은 AGP 10에서 제거되므로 쓰지 않는다.
- KMP 라이브러리 모듈 제약
  - 빌드 variant 없음 → `debugImplementation` 대신 `androidRuntimeClasspath`
  - 리소스를 쓰려면 `androidResources { enable = true }`를 명시 (core:designsystem의 폰트)
  - namespace는 앱 모듈과 달라야 한다(§12)
- KSP(Room)는 KMP 모듈에서 타깃별 설정으로 넣는다: `kspAndroid`·`kspJvm`·`kspIosArm64`·`kspIosSimulatorArm64` (catch-all `ksp(...)`는 deprecated).
- 번들 SQLite처럼 JVM에서 네이티브 라이브러리를 읽어야 하는 모듈은 `withHostTest` 대신 `jvm()` 타깃으로 테스트한다(core:data: Android host 테스트에서는 번들 SQLite 네이티브 라이브러리가 로드되지 않는다).
- 2026-05부터 JetBrains 위저드 기본 구조: 전부 Compose인 앱 = `shared`(UI+로직 KMP 라이브러리) + `androidApp` + `iosApp`(Xcode 프로젝트, Gradle 모듈 아님). Oratio는 이 구조를 따른다.

### 2-2. 디렉터리
```
Oratio/
├─ androidApp/          com.android.application — MainActivity, Manifest
├─ iosApp/              Xcode 프로젝트 (Gradle 모듈 아님) — SwiftUI 진입점 → MainViewController
├─ shared/              KMP — App(graph) 루트, iOS 프레임워크 산출
│   ├─ app/             AppGraph(직접 작성한 DI)·DebugControls·resolveTheme·SystemBarsEffect·AppShell(4탭 쉘)
│   │   ├─ mvi/         MviViewModel·NoEffect·CollectEffects(화면 상태 구조, §2-7)
│   │   └─ navigation/  AppKey(NavKey)·TopLevelTab·TabNavigator(탭별 백스택 규칙)
│   ├─ platform/        공식 앱·웹 바로가기(OfficialLinkLauncher + 순수 함수 launchPlan)
│   └─ feature/…        기능 화면(패키지 단위 — 기능별 모듈은 1인 개발에 과하다): me/(나 v0·라이선스·카탈로그 화면),
│                       today/(F1 오늘), pray/(기도 탭 홈 — 기능별 카드와 분류별 기도 목록·기도문 상세, `content/`에 기도 목록 콘텐츠·로컬 본문 병합), rosary/·novena/(F2·F3 — 진입점·카드·화면을
│                       자기 패키지에서 등록), placeholder/(함께 빈 상태)
├─ core/designsystem/   KMP — 토큰, OratioTheme, 폰트(composeResources), 공통 컴포넌트(`component/` — 화면 틀 `OratioScrollingScreen`·`OratioFeatureCard` 포함), `OratioPreview`, 카탈로그 화면
├─ core/liturgy/        KMP(순수 Kotlin, UI 의존 없음, JVM 타깃 포함) — 전례 시기·전례색 엔진
├─ core/data/           KMP(Compose 없음, JVM 타깃 포함) — 설정(DataStore)·기도 기록(Room 3)·기도일·TodayProvider
├─ content/             콘텐츠 템플릿 — `prayers.local.template.json`(로컬 기도문 본문 파일의 빈 템플릿, §6-1)
├─ scripts/test-counts.sh  모듈·타깃별 테스트 수 집계(누락·0개·실패면 종료 코드 1)
├─ docs/
└─ gradle/libs.versions.toml
```
- Compose UI: 공통 컴포넌트는 `core:designsystem`, `shared/feature/`에는 기능 화면(`XxxRoute` + 상태와 `onIntent`만 받는 `XxxScreen`, 구조는 §2-7)과 기능 전용 조각만. 화면·컴포넌트마다 `@Preview`(`OratioPreview`) — [03-design-system.md](03-design-system.md) §9, 저장소 `CLAUDE.md`.
- Xcode 프로젝트 파일(pbxproj)은 손으로 만들지 않는다 → JetBrains KMP 위저드 산출물(Android + iOS, UI 공유)을 기반으로 한다.

### 2-3. 의존 방향
```
androidApp ──▶ shared ◀── iosApp (프레임워크)
                │
       ┌────────┼──────────────────┐
       ▼        ▼                  ▼
core:designsystem  core:liturgy     core:data
(OratioAccent만 앎) (LiturgicalColor만 앎) (설정·기록·시간만 앎)
```
| 모듈 | 아는 것 | 모르는 것 |
|---|---|---|
| core:designsystem | 시각 개념 `OratioAccent`(Blue = 앱 강조색, Green/Violet/Rose/Gold/Red = 전례색 배지), 토큰, 테마 | 전례 개념 전부 |
| core:liturgy | `LiturgicalColor`, 시기, 전례일 | Compose·UI 전부 |
| core:data | 설정 모델(`AppSettings`·`ThemeMode` 등 자체 enum), 기도 기록, 기도일·오늘(`PrayerDay`·`TodayProvider`) | Compose, designsystem, liturgy |
| shared | 셋 다 | — |

- `LiturgicalColor` → `OratioAccent` 매핑은 **shared의 함수 하나**가 맡는다(`ThemeAccent.kt`의 `toOratioAccent()`, 백색 → Gold 포함, [03-design-system.md](03-design-system.md) §3-1). 이 색은 전례일 머리의 배지에만 쓴다. 앱 테마 강조색은 항상 Blue다(2026-10-11 Serene Tech 개편으로 `PinnedAccent`·`themeAccent`·`LocalThemeAccent`를 없앴다).
- core:data의 Room·DataStore 타입은 `internal`이고 공개 API는 `SettingsRepository`·`PrayerRecordRepository` 인터페이스와 `DataComponents`다.
- 진입점: `androidApp`(`OratioApplication`이 AppGraph를 보유, MainActivity)와 `iosApp`의 SwiftUI는 `App(graph)`를 호스팅만 한다. iOS는 `MainViewController()` 안에서 그래프를 꺼내므로 Swift 코드는 바뀌지 않는다.

### 2-4. 앱 객체 그래프 (AppGraph, 직접 작성한 DI)
```kotlin
class AppGraph internal constructor(            // shared/app — 멤버는 internal(호스트·iOS 헤더에는 불투명 타입)
    internal val settings: SettingsRepository,
    internal val prayerRecords: PrayerRecordRepository,
    internal val rosary: RosaryRepository,        // F2 — 묵주 진행(별도 DataStore 파일, §9-1)
    internal val haptics: Haptics,                // F2 — shared platform/(§5-4)
    internal val today: TodayProvider,
    internal val officialLinks: OfficialLinkLauncher,
    internal val novenas: NovenaRepository,       // F3 — Room v2(§6-2)
    internal val config: AppConfig,               // isDebugBuild
    internal val debug: DebugControls?,           // 릴리스 빌드에서는 null
    internal val notifier: ReminderNotifier,      // F5 — 알림을 플랫폼에 올리는 실행기(§5-1)
    internal val reminders: ReminderSync,         // F5 — 알림 계획을 읽어 notifier에 올림(실제 시계)
)
fun createAppGraph(context: Context, notificationIcon: Int): AppGraph  // androidMain — OratioApplication.graph(lazy, AppGraphOwner). 디버그 = FLAG_DEBUGGABLE
internal val iosAppGraph: AppGraph by lazy { … }  // iosMain — 디버그 = Platform.isDebugBinary
```
- **Koin 대신 직접 작성**: 의존성이 6개 남짓이라 라이브러리가 줄이는 코드보다 늘리는 의존이 크다. 연결 오류가 컴파일 오류로 잡히고, 리플렉션·시작 비용이 없으며, §3 최소 의존 원칙에 맞는다. F4 즈음이나 의존성이 15개를 넘으면 Koin 4.2.2를 다시 검토한다.
- 그래프는 프로세스당 하나다(DataStore는 파일당 인스턴스 하나만 허용). Android는 Application이, iOS는 lazy 싱글턴이 갖는다.
  저장소는 `createDataComponents`가 한 번 만든다: Room `oratio.db`(v2, 기도 기록 + 54일·9일기도) 하나와 DataStore 파일 둘(설정 `oratio_settings.preferences_pb`, 묵주 진행 `oratio_rosary.preferences_pb`).
- `DebugControls`(디버그 빌드 전용): 오프셋 시계와 프리셋("오늘 02:59:30", "2026-04-05 02:59:30", "2026-05-24 23:59:30"). iOS 시뮬레이터는 기기 시계를 바꿀 수 없어서 앱의 "지금"을 옮겨 날짜 전환을 확인한다. 메모리에만 있어 앱을 다시 켜면 실제 시각으로 돌아온다. 화면에서는 나 › 개발자에서 고른다.

### 2-5. 앱 쉘과 내비게이션 (shared `app/`, Navigation 3)
```kotlin
@Serializable internal sealed interface AppKey : NavKey      // TodayKey·PrayKey·TogetherKey·MeKey·DesignCatalogKey·LicensesKey (data object)
internal val appSavedStateConfiguration                      // polymorphic(NavKey::class) { subclassesOfSealed<AppKey>() }
internal enum class TopLevelTab(label, icon, root)           // TODAY("오늘") · PRAY("기도") · TOGETHER("함께") · ME("나"), HOME = TODAY
internal class TabNavigator(stacks: Map<TopLevelTab, MutableList<NavKey>>, selectedTab: MutableState<TopLevelTab>)
    // selectedTab · select(tab) · push(key) · back(): Boolean · visibleKeys — 순수 규칙, 단위 테스트
@Composable internal fun rememberTabNavigator(): TabNavigator                 // 탭마다 rememberNavBackStack(appSavedStateConfiguration, root)
@Composable internal fun TabNavigator.rememberVisibleEntries(provider): List<NavEntry<NavKey>>
@Composable internal fun AppShell(graph: AppGraph, reduceMotion: Boolean)   // Column { NavDisplay(weight 1); OratioBottomBar }
internal fun appEntryProvider(graph, navigator): (NavKey) -> NavEntry<NavKey> // 키 → 화면 (entryProvider DSL)
```
- **규칙**(`TabNavigator`): 탭마다 루트에서 시작하는 백스택을 갖고, 비지 않는다. 화면에는 오늘 스택 위에 선택한 탭의 스택을 이어 붙여 보여 준다(Navigation 3 "multiple back stacks" 레시피).
  - 탭 전환은 각 탭의 스택·스크롤·ViewModel을 그대로 둔다. 선택된 탭을 다시 누르면 그 탭의 루트로 돌아간다.
  - 뒤로: 탭 안에서 한 단계 → 다른 탭의 루트면 오늘로 → 오늘 루트면 `false`(NavDisplay가 뒤로를 받지 않으므로 시스템이 처리: Android는 앱을 백그라운드로). iOS는 왼쪽 가장자리 스와이프가 같은 뒤로다(시뮬레이터 확인).
  - `push(key)`: 선택된 탭에 연다. 탭 루트 키면 그 탭으로 전환. 같은 키는 스택마다 한 번만(이미 있으면 그 화면까지 돌아감). 같은 비루트 키를 오늘과 다른 탭 스택에 동시에 두지 않는다(둘 다 화면 목록에 올라간다).
- **상태 저장**: 탭 스택은 `rememberNavBackStack(appSavedStateConfiguration, …)`(kotlinx-serialization, iOS는 리플렉션이 없어 sealed 하위 타입 등록), 선택 탭은 이름으로 `rememberSaveable`. Android 설정 변경·프로세스 종료 후 복원 확인(나 › 디자인 카탈로그와 스크롤까지). iOS는 앱을 다시 켜면 오늘에서 시작한다.
- **데코레이터**: 탭마다 `rememberSaveableStateHolderNavEntryDecorator()` + `rememberViewModelStoreNavEntryDecorator()`를 `rememberDecoratedNavEntries`로 매 구성마다 적용한다 → 보이지 않는 탭도 상태·ViewModel을 유지하고, 팝된 항목의 ViewModel은 정리된다.
- **화면 추가 방법**: `AppKey`에 `@Serializable data object`(인자가 있으면 `data class`)를 더하고 `appEntryProvider`에 `entry<Key> { … }` 한 줄을 넣는다. 상태가 있는 화면은 항목 범위의 ViewModel을 **명시적 initializer**로 만든다: `viewModel { SomeViewModel(graph.settings, …) }`(iOS에는 리플렉션 기본 팩토리가 없다). 내비게이션은 `navigator.push(key)`·`navigator.select(tab)`·`navigator.back()`을 콜백으로 넘기고, Route가 ViewModel의 effect를 받아 그 콜백을 부른다(§2-7). 예: F1 오늘 화면은 `entry<TodayKey> { TodayRoute(graph, onOpenMe = { navigator.select(TopLevelTab.ME) }) }`이다.
- **인셋**: 하단 바가 내비게이션 바(iOS 홈 인디케이터)를 패딩하므로 NavDisplay에서는 아래쪽 `navigationBars`를 소비한다. 상태 표시줄은 각 화면이 패딩한다(OratioTopBar, 오늘은 직접).
- **전환**: 모든 이동(뒤로·예측 뒤로 포함) 200ms 크로스페이드(`OratioMotion.DURATION_MIN_MILLIS`). 시스템 '동작 줄이기'(Android: 애니메이션 삭제 = animator 배율 0, iOS: Reduce Motion)면 전환 없음. 같은 값을 `OratioTheme(reduceMotion)`에도 넘겨 라이트·다크·고대비 색 전환도 즉시 바뀐다. 앱 복귀 때 다시 읽는다(`rememberReduceMotion()`, expect/actual).
- **화면**: 기도 = `feature/pray/PrayHomeRoute` — 위쪽 "안내하며 바치는 기도" 구역에 기능마다 카드 하나(designsystem의 `OratioFeatureCard`: 이름 heading·설명·상태·버튼), 그 아래에 분류별 기도 목록(분류마다 흰 카드 하나에 `PrayerListItem`을 담고, 기본 기도는 `PrayerListGroup.numbered`로 순번을 붙인다, MVI: `PrayHomeUiState`·`PrayHomeIntent.PrayerClicked`·`PrayHomeEffect.OpenPrayer`). 줄을 누르면 `PrayerDetailKey(prayerId)`(`app/navigation/PrayerKeys.kt`)로 기도 상세 `PrayerDetailRoute`를 연다(`prayerEntries`). 상세는 `PrayerDetailUiState`(Loading·Text·Unavailable·NotFound)를 그리며 본문이 있으면 `PrayerText`, 없으면 이름·분류와 안내만 보인다. 분류는 Neutral `OratioBadge`, 글자 작게·크게는 화면 아래에 떠 있는 `OratioDock`(`OratioScrollingScreen(bottomBar)`)에 있다(2026-10-11). 두 화면 모두 `graph.prayers`(`PrayerRepository`, §6-1)에서 목록을 읽는다. 카드와 화면 등록은 각 기능 패키지가 맡는다(`RosaryHomeCard`·`rosaryEntries`, `NovenaHomeCard`·`novenaEntries`). 기능 안쪽 화면의 `AppKey`는 같은 패키지의 별도 파일에 둔다(`NovenaKeys.kt` 등). 함께 = `EmptyState`(초대 문구 + 나로 가는 버튼). 묵주기도 신비 종류 `RosaryMystery`(core:data `rosary/`, 저장 id·요일 규칙 RVM 38)와 한국어 이름(`feature/pray/MysteryNames.kt`)은 F2·F3가 함께 쓴다. `RosaryKey(mystery)`로 특정 신비를 지정해 묵주기도를 열 수 있다(F3 → F2). 오늘 = F1 `feature/today/TodayScreen`([08-f1-verification.md](08-f1-verification.md)). 순서(2026-10-11): 날짜 → 전례일 헤더 → 성월 카드 → 오늘의 기도(제목 + "n/m 완료" 배지) → 54일·9일기도 → 오늘의 한 말씀 → 바로가기(목록 줄 카드: 매일미사 "오늘의 전례와 미사 독서", 성경 "주교회의 성경"). 나 = §2-6. 디자인 카탈로그 = `OratioTopBar("디자인 카탈로그", 뒤로)` + `DesignCatalog`(앱 강조색 Blue로 시작).

### 2-6. 나 v0 (shared `feature/me/`)
- `MeViewModel(settings)` — 나 탭은 오늘 체크리스트만(`meUiState(AppSettings)`, 토글을 흰 카드 하나에 묶음), 오른쪽 위 설정 버튼은 `MeEffect.OpenSettings` → `SettingsKey`. `SettingsViewModel(settings, debug)` — 화면 모드·앱 정보·개발자(2026-10-10 나 탭에서 옮김, 테마 색은 2026-10-11 삭제), 상태는 `settingsUiState(AppSettings, developer)` 순수 매핑(단위 테스트; 디버그 빌드의 개발자 구역도 같은 `SettingsUiState.developer`). 두 화면 모두 변경은 `SettingsRepository.update { … }`(원자적, 정규화, 공용 `updateSettings`) → 저장된 값이 다시 흘러와 화면·테마·오늘 체크리스트가 재시작 없이 바뀐다.
- 구성: 오늘의 기도(체크리스트 5항목 토글 — `enabledChecklist`, 삼종기도에는 부활 시기 안내), 화면 모드 칩(시스템 설정·라이트·다크), "다른 설정은 곧 추가됩니다" 안내, 앱 정보(오픈소스 라이선스: 번들 폰트 OFL·아이콘 Apache-2.0 원문), 디버그 빌드에만 개발자(디자인 카탈로그, 시계 프리셋과 1초마다 갱신되는 "앱 시각 · 기도일" 상태 줄, 실제 시각으로).

### 2-7. 화면 상태 구조 (MVI, 2026-10-10)
화면은 라이브러리 없이 **state · intent · effect** 세 가지로 짓는다. 기반은 `shared/app/mvi/`에 있다(테스트: `MviViewModelTest`).
```kotlin
internal abstract class MviViewModel<S, in I, E>(scope: CoroutineScope) : ViewModel(scope) {
    abstract val state: StateFlow<S>                 // 화면이 그리는 모든 것 — 불변 XxxUiState
    abstract fun onIntent(intent: I)                 // 사용자가 한 일 — 들어오는 길은 이것 하나
    val effects: Flow<E>                             // 한 번 하고 잊는 일 — Channel(BUFFERED).receiveAsFlow()
    protected fun sendEffect(effect: E)              // 순서를 지키고 버리지 않는다(버퍼가 차면 차례를 기다린다)
    fun discardPendingEffects()                      // 아직 아무도 받지 않은 effect를 버린다
    protected fun <T> Flow<T>.toState(initialValue: T): StateFlow<T>   // stateIn(WhileSubscribed(5초))
}
internal sealed interface NoEffect                   // effect가 없는 화면의 E
@Composable internal fun <E> CollectEffects(effects: Flow<E>, onEffect: (E) -> Unit)   // STARTED일 때만 받는다
@Composable internal fun DiscardPendingEffectsOnLeave(viewModel: MviViewModel<*, *, *>)
```
- **이름**: 화면마다 `XxxUiState`(기존 유지), `sealed interface XxxIntent`, `sealed interface XxxEffect`를 `XxxIntent.kt`에 둔다.
  - Intent는 사용자의 동작으로 짓는다: `CheckChanged(prayerDay, item, done)`, `OpenOfficial(link, target)`, `StartClicked`, `MysteryChosen(mystery)`. 수명주기 신호도 intent다(`ScreenResumed`·`ScreenPaused`).
  - Effect는 화면이 할 일로 짓는다: `OpenMe`, `OpenPraying`, `NavigateBack`, `Created(novenaId)`.
  - ViewModel은 `state`·`effects`·`onIntent`만 공개한다. 나머지 도우미는 `private`이다.
- **state를 만드는 법은 정하지 않는다.**
  - 저장소·시계를 따라가는 화면(오늘, 나, 목록)은 `combine(...)`을 `toState(initialValue)`로 만든다. 줄이는(reduce) 단계가 없다. 읽기 전의 값은 `null`이다.
  - 상태를 스스로 가진 화면(시작 화면의 선택·확인, 기도 화면의 세션, 지향 메모)은 `MutableStateFlow`와 `update { }`로 바꾼다.
  - 두 방식을 섞어도 된다(시작 화면은 `choices`를 저장소 흐름과 `combine`한다).
- **state와 effect를 나누는 기준**
  - 계속 참인 것은 state다: 실패한 링크 카드, 한도 도달, 삭제되어 없는 기도. 화면이 다시 그려져도 같아야 한다.
  - 한 번 일어나는 일은 effect다: 이동, 쓰기를 마친 뒤 다음 화면 열기. 두 번 처리되면 안 된다.
  - 쓰고 나서 이동하는 일은 쓰기를 마친 뒤 같은 코루틴에서 `sendEffect`를 보낸다(기존 `onReady` 콜백 자리). 쓰기가 먼저라서 다음 화면이 방금 쓴 값을 읽는다.
  - 읽어 주기(TalkBack·VoiceOver 안내)는 effect로 바꾸지 않는다. 안내문은 화면에 보이는 state에서 정해지고(`rememberProgressAnnouncer`), 플랫폼 호출은 Composable이 맡는다(§5-4, docs/09 §8-5).
  - 링크·진동 같은 플랫폼 포트는 ViewModel이 주입받아 직접 부른다(`OfficialLinkLauncher`, `Haptics`). 그 결과가 state에 영향을 주기 때문이다(링크 실패 카드). 화면(Composable)이 직접 부를 필요가 있는 것만(키보드·스크롤·안내) Composable에 둔다.
- **Route**: ViewModel을 만들고, state를 모으고, effect를 받아 내비게이션 콜백으로 옮기고, 화면에 `viewModel::onIntent`를 넘긴다.
  ```kotlin
  val viewModel = viewModel { XxxViewModel(graph.…) }
  val state by viewModel.state.collectAsStateWithLifecycle()
  CollectEffects(viewModel.effects) { effect -> when (effect) { XxxEffect.OpenMe -> onOpenMe() } }
  XxxScreen(state, viewModel::onIntent)
  ```
  - `CollectEffects`는 화면이 STARTED일 때만 받는다. 그동안(백그라운드, 설정 변경 중) 보낸 effect는 버퍼에 남았다가 돌아오면 순서대로 한 번 처리된다. 두 곳이 받아도 각 effect는 한 곳에만 간다.
  - 쓰기 도중 사용자가 탭을 옮기면 effect가 늦게 도착한다. 돌아왔을 때 그 이동이 되면 안 되는 화면은 `DiscardPendingEffectsOnLeave(viewModel)`을 부른다(묵주기도 시작 화면·기도 탭 카드: 기도 화면을 열지 않고 저장한 자리는 시작 화면에서 기다린다, N7). 돌아왔을 때 이어서 처리해도 되는 화면(새 기도 만들기: "탭을 떠났다가 돌아오면 다시 부른다")은 부르지 않는다.
  - 이동에 조건이 있으면(탭 확인, 맨 위 화면 확인) 그 확인은 effect를 받는 쪽(`TabNavigator` 확장·`entry`)에 둔다.
- **Screen**: `XxxScreen(state, onIntent: (XxxIntent) -> Unit)`. `Actions` 클래스와 콜백 목록을 두지 않는다. 뒤로 버튼도 `BackClicked` intent이고 Route가 `NavigateBack` effect로 받는다.
  - 화면 안의 조각: 화면 하나의 일부로 그 화면의 여러 동작을 보내는 구역은 **그 화면의 intent**를 받는다(`TodayNovenaSectionView(section, onIntent: (TodayIntent) -> Unit)`).
  - 자기 ViewModel이 있는 카드(기도 탭의 `RosaryHomeCard`)는 **자기 intent**를 받는다(`RosaryHomeIntent`).
  - 상태도 ViewModel도 없고 동작이 하나뿐인 조각(`MissedDaysCard`의 두 버튼, `NovenaHomeCard`, `OratioButton` 같은 디자인 시스템 부품)은 콜백 람다를 받는다. 여러 화면이 쓰는 조각이 한 화면의 intent 타입을 알면 안 되기 때문이다.
  - ViewModel이 없는 정적 화면(`LicensesRoute`: 번들 파일을 한 번 읽는다, `DesignCatalogScreen`, `TogetherPlaceholder`)은 `onBack`·`onOpenMe` 콜백 그대로다. 상태도 규칙도 없어 intent를 두면 이름만 늘어난다. 상태나 쓰기가 생기면 이 구조로 바꾼다.
  - 입력 중인 글자·선택(새 기도 양식의 `TextFieldState`, 상세 화면의 달력/칸 보기)처럼 저장하지 않는 화면 안 상태는 Composable의 saveable 상태로 두고, 완성된 값만 intent에 담는다(`Submitted(draft, prayerDay)`).
  - 디버그 빌드 도구(`NovenaDebugSection`의 시계 버튼)는 제품 동작이 아니라 `DebugControls`를 바로 부른다.
- **테스트**: ViewModel 테스트는 `onIntent`로 구동하고 state와 effect를 확인한다.
  - effect는 화면처럼 `backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect { received += it } }`로 모은다. "쓰고 나서 연다" 순서는 쓰기 기록과 effect를 같은 목록에 넣어 확인한다(`RosaryStartViewModelTest`의 `events`).
  - 이동만 하는 intent는 "effect가 나가고, 저장소 호출이 없다"를 함께 확인한다.
  - 새 ViewModel은 `MviViewModelTest`가 보증하는 것(수집 전 effect 보관, 한 번만 전달, 순서, 버리기)을 다시 시험하지 않는다.
  - state 계산은 순수 함수(`buildTodayUiState` 등)로 따로 시험한다.

---

## 3. 의존성 최소 원칙
| 넣는 것 | 시점 | 이유 |
|---|---|---|
| Compose runtime / foundation / ui / resources | 골격 | 디자인 시스템과 카탈로그 화면 |
| kotlinx-datetime 0.8.0 | 골격 | 전례력 날짜 계산. 0.7에서 Instant/Clock이 kotlin.time으로 이동, dayOfMonth→day. 0.8에서 다음/이전 요일 함수 추가 |
| kotlin-test | 골격 | 단위 테스트 |
| kotlinx-coroutines 1.11.0 (+ -test) | P0 앱 기반 | 저장소·TodayProvider의 Flow, 가상 시계 테스트 |
| Room 3.0.3 + sqlite-bundled 2.7.1 + KSP 2.3.12 | P0 앱 기반 (core:data) | 기도 기록(§4, §6-2) |
| DataStore Preferences 1.2.1 (+ kotlinx-serialization-protobuf 1.11.0 고정, serialization BOM) | P0 앱 기반 (core:data) | 설정(§6-2) |
| lifecycle-runtime-compose 2.11.0 | P0 앱 기반 (shared) | `collectAsStateWithLifecycle`(앱이 백그라운드면 시계 정지), `LifecycleResumeEffect`(복귀 시 갱신) |
| activity-compose 1.13.0 (shared androidMain) | P0 앱 기반 | `LocalActivity` + `enableEdgeToEdge`(SystemBarsEffect) |
| navigation3-ui 1.1.2 (JetBrains; navigation3-runtime 1.1.7) | P0 앱 쉘 (shared) | 4탭 쉘·탭별 백스택(§2-5) |
| lifecycle-viewmodel-compose · lifecycle-viewmodel-navigation3 2.11.0 | P0 앱 쉘 (shared) | 화면 ViewModel, 백스택 항목 범위 ViewModelStore |
| kotlinx-serialization-core 1.11.0 + serialization 플러그인 (shared) | P0 앱 쉘 | `@Serializable` NavKey 저장·복원 |
| kotlinx-serialization-json 1.11.0 (shared commonMain) | P0 F2 묵주기도 | 묵주기도 순서 콘텐츠 JSON(§6-1, §9-1). 테스트의 NavKey JSON 왕복도 이것을 쓴다. iOS는 DataStore를 통해 이미 링크하고 있었다 |

- DI 라이브러리는 넣지 않는다(§2-4).

- **Material3는 쓰지 않는다.**
  - JetBrains Material3는 1.9.0 이후 stable이 없다(1.9.0 stable / 1.12.0-alpha03이 CMP 1.12.1 페어, 최신 CMP 혼용 호환성 미확인).
  - 종이 기도서 무드에도 Material 기본 스타일이 맞지 않는다.
  - 디자인 시스템은 foundation 위에 직접 만든다.
- 나머지 라이브러리는 기능을 구현할 때 넣는다(§4).

---

## 4. 기능 구현 때 추가할 라이브러리 (선정과 채택 현황)
| 라이브러리 | 버전 | 용도 | 메모 (리서치 ③ / 채택 결과) |
|---|---|---|---|
| Navigation 3 (JetBrains) | **1.1.2 채택** | 내비게이션 | iOS는 reflection 불가 → SavedStateConfiguration에 polymorphic NavKey 등록(`subclassesOfSealed<AppKey>()`). Google androidx.navigation3 1.2.0 ui는 Android 전용. 4탭 쉘(§2-5) |
| Lifecycle ViewModel | **2.11.0 채택** | 화면 상태 | lifecycle-viewmodel-compose + lifecycle-viewmodel-navigation3(항목 범위 ViewModelStore). lifecycle-runtime-compose는 앱 기반에서 채택(§3) |
| Koin | 4.2.2 | DI | **보류** — 직접 작성한 AppGraph(§2-4). 대안 Metro 1.4.5(컴파일러 플러그인, Kotlin 버전 민감) |
| Room 3 + sqlite-bundled | **3.0.3 채택** (androidx.room3, + sqlite-bundled 2.7.1, KSP 2.3.12) | 기도 기록 | 2026-09 stable KMP 계열. 패키지 `androidx.room3`, KSP 전용, DAO는 suspend/Flow만. API 모양은 Room 2.7 KMP와 같다(`Room.databaseBuilder(name, factory)`, `setDriver`, `setQueryCoroutineContext`, `@ConstructedBy`). **스파이크 통과(2026-10-03)**: 4개 타깃 KSP·컴파일, iOS 시뮬레이터 프레임워크 링크, configuration cache 재사용, jvm·iOS 시뮬레이터 DAO 테스트. 그래서 대체안 Room 2.8.5(androidx.room)는 쓰지 않았다. 대안 SQLDelight 2.4.0 |
| DataStore Preferences | **1.2.1 채택** | 설정 | KMP에서는 Preferences만. protobuf 1.7.3과 (iOS에서) json 1.7.3을 끌고 오므로 protobuf를 1.11.0으로 고정하고 serialization BOM으로 정렬했다. 테스트는 임시 디렉터리의 실제 파일로 한다 — okio-fakefilesystem 3.9.1은 kotlinx-datetime 0.7+에서 사라진 `kotlinx.datetime.Clock`에 묶여 있어 `NoSuchMethodError`라 쓰지 않고, 버전 카탈로그에서도 뺐다. 대안 multiplatform-settings 1.3.0(App Group 공유 쉬움, 약 22개월 무릴리스) |
| kotlinx-serialization | **1.11.0 채택** | 콘텐츠 JSON, NavKey | core와 플러그인은 NavKey에 채택(§3). json은 F2 묵주기도 순서 콘텐츠 JSON에 채택(shared commonMain, 엄격 모드 — 모르는 키는 오류) |
| Alarmee | 2.7.1 | 반복 로컬 알림 | **미채택(F5, 2026-11-21)** — 소스를 읽은 결과 10분 창이 없고 울릴 때 문구를 바꿀 수 없으며 재부팅 처리·취소가 불완전하고 `INTERNET` 권한을 더한다. 근거는 02 §8-6 P1. 직접 구현(§5-1) |
| Glance | 1.2.0 | Android 위젯 | Android 전용 |
| supabase-kt | — | 영적 예물 | 버전은 F4 구현 때 확정 |

P1 이후 후보
| 라이브러리 | 버전 | 용도 | 메모 |
|---|---|---|---|
| Media3 | 1.11.1 | Android 오디오 | MediaSessionService |
| TextToSpeechKt | 3.0.0 | TTS | MIT, Android/iOS/macOS/web |
| Coil 3 | 3.6.3 | 이미지 | coil-network-ktor3(Ktor 3.6.0) |
| ComposeMediaPlayer / mediamp | 0.11.4 / 0.5.0 | 오디오 | 백그라운드·잠금화면 미문서화 → 가이드 오디오에는 쓰지 않음 |

---

## 5. 플랫폼 연동 설계 (P0·P1 구현 때 적용)

### 5-1. 알림 (F5)
2026-11-21 결정. 임시 규칙과 근거는 [02-product.md](02-product.md) §8-6 P1–P15, 기기 검증은 [11-f5-verification.md](11-f5-verification.md).

**공통**
- 계획과 실행을 나눈다. 무엇을·언제·몇 개 알릴지는 commonMain의 순수 함수(`feature/reminder/ReminderPlanner.kt`)가 정하고, 플랫폼 코드(`ReminderNotifier`)는 받은 계획을 반영만 한다. 계획·iOS 묶기·Android 알람 사슬이 모두 단위 테스트 대상이다.
- 계획은 흐름(삼종기도 슬롯 하나, 묵주기도, 기도 하나)마다 앞에서 12개(`NovenaLimits.ROLLING_DAYS`)씩의 알림 목록이다. id는 결정적이다: `angelus-06-2026-04-05`, `rosary-2026-11-22`, `novena-7-d12`. 접두사가 종류마다 달라 서로 섞이지 않고, 같은 알림은 같은 id라 다시 등록하면 교체되므로 두 번 울리지 않는다. 계획에 없는 예약만 지우면 되고, 재예약 전에 모두 지울 필요는 없다.
- 알림은 기도일에 속한다. 시각이 기도일 경계(기본 03:00)보다 이르면 전날 기도일의 알림이고 달력으로는 다음 날 울린다. 삼종기도는 체크리스트로 취소하지 않는다(하루 한 줄이라 6·12·18 슬롯을 구별할 수 없다). 묵주기도와 54일·9일기도는 그날 기록이 있으면 뺀다.
- 라이브러리 없이 플랫폼 API로 직접 구현한다. Alarmee는 쓰지 않는다(근거: 02 §8-6 P1).
- `ReminderSync`가 **실제 시계**로 계획해 `ReminderNotifier.schedule`에 올린다. 앱이 화면에 보이는 동안에는 입력(설정, 54일·9일기도, 오늘의 체크, 자정·경계)이 바뀔 때마다, 그리고 앱이 돌아올 때마다 부른다(`ReminderSyncEffect`). Android는 알람과 시스템 방송이 올 때도 부른다. 알림이 막혀 있으면 빈 계획을 올려 모두 거둔다. 개발자 컨트롤의 시계 프리셋은 알림에 영향을 주지 않는다.
- 알림을 켤 때 권한을 요청한다(첫 실행에는 묻지 않는다). 거부하면 스위치는 켜진 채 안내 카드가 시스템 설정으로 안내한다. 알림을 누르면 앱만 연다(화면 직행은 후속).

**iOS**
| 제약 | 설계 |
|---|---|
| 앱당 대기 알림 최대 64개(반복 트리거는 1개로 계산, 넘으면 가장 늦게 울릴 것부터 버려짐) | `packForIos`: 같은 흐름의 앞 7일이 반복 트리거와 똑같으면(첫 알림이 지금 이후 그 시각의 가장 가까운 순간이고, 이어서 같은 시각·같은 문구가 하루씩) 반복 요청 하나, 아니면 날짜 지정 요청. 반복 요청은 모두 남기고 날짜 지정 요청은 가장 이른 것부터 64개까지 둔다. 평소 52개(3 + 1 + 4×12), 최악 96개를 64로 자른다. 단위 테스트가 켤 수 있는 모든 조합에서 ≤ 64를 확인한다 |
| 반복 트리거의 내용은 고정 | 부활 시기 경계 7일 안에서는 삼종기도가 날짜 지정이 되어 경계 앞뒤 이름이 정확하다. 묵주기도 문구는 요일별 신비 이름을 넣지 않는 정적 문구다(반복 트리거로 묶기 위해). **한계**: 경계 7일 전보다 일찍 마지막으로 앱을 열고 계속 열지 않으면 경계 뒤에 이전 이름이 나갈 수 있고(방안 A의 한계), 경계 7일 안에 마지막으로 열었으면 12일치 뒤에 멈출 수 있다 |
| 같은 id는 교체 | 먼저 더하고 나중에 지워 알림이 비는 순간을 없앤다. 새 id까지 더하면 한도를 넘을 때는 먼저 지운다 |
| 권한 | alert·sound만 요청한다(배지 없음). 알림 센터 delegate를 두지 않아 앱이 열려 있는 동안은 배너가 없다. 시스템 설정은 iOS 15.4+의 알림 전용 주소로 바로 연다 |
| 링크 | 정적 `Shared` 프레임워크의 객체 파일에 `-framework UserNotifications` 자동 링크 항목이 있어 Xcode 변경이 필요 없다(`otool -l`과 `xcodebuild`로 확인) |
| 알람급 알림 | AlarmKit(iOS 26+, NSAlarmKitUsageDescription, Swift 전용) — P0에서는 쓰지 않음 |

**Android**
| 제약 | 설계 |
|---|---|
| 재부팅하면 알람이 지워진다(앱 업데이트도) | BOOT_COMPLETED, MY_PACKAGE_REPLACED, TIME_SET, TIMEZONE_CHANGED, SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED를 받아 다시 계획한다(`ReminderReceiver`, exported=false) |
| Android 14부터 SCHEDULE_EXACT_ALARM 신규 설치 기본 거부 | `canScheduleExactAlarms()`이면 `setExactAndAllowWhileIdle`, 아니면 `setAndAllowWhileIdle`(Doze 중에도 울린다. 시스템이 미룰 수 있는 상한은 남은 시간의 0.75배, 최대 한 시간이다). `setWindow`는 Doze에서 다음 유지보수 창까지 미뤄져 아침 6시 알림이 크게 밀릴 수 있어 쓰지 않는다. 설정 화면이 "알람 및 리마인더" 허용으로 안내한다 |
| USE_EXACT_ALARM은 캘린더·알람시계 앱만 | 선언하지 않는다. `SCHEDULE_EXACT_ALARM`은 선언하며, Google Play의 정확한 알람 선언 정책 확인은 출시 전에 정한다 |
| 알람 | 계획에서 가장 이른 다음 알림에 알람 하나(고정 PendingIntent, 다시 걸면 교체). 울리면 데이터를 다시 읽어 계획하고, 정해 둔 시각이 지금보다 60분 안인 알림만 올린 뒤(`dueOnAlarm`) 다음 알람을 건다. 알림은 `notify(tag = 흐름, 0)`이라 지우지 않은 같은 흐름의 알림은 새 알림이 교체한다 |
| 채널 | 종류마다 하나(삼종기도·묵주기도·54일·9일기도), `IMPORTANCE_DEFAULT`, 배지 끔. 소리 옵션이 생기면 종류 × 소리로 나눈다(생성 뒤 소리는 못 바꾼다) |
| 그래프 | 리시버는 앱 화면 없이 프로세스만 깨울 수 있어서 `AppGraphOwner`인 Application의 그래프를 쓴다(DataStore는 프로세스당 인스턴스 하나) |
| 한계 | 알람이 울린 뒤 데이터를 읽다 예외가 나면 다음 알람이 걸리지 않을 수 있다(리시버가 한 번 더 시도하고, 다음 앱 실행·재부팅·시각 변경에 복구된다). 강제 종료나 제조사 절전(삼성 "깊은 절전 앱" 등)이면 알람이 지워지거나 막힌다 |

- 기도 피크 시간대 참고: Hallow CEO 기준 오전 6:30~7:30. 로컬 알림이라 서버 부하는 없다.

### 5-2. 오디오 (P1)
- 기존 KMP 라이브러리는 백그라운드 재생을 보장하지 않는다 → **expect/actual로 구현**한다.
- Android: Media3 `MediaSessionService`(포그라운드 서비스). iOS: `AVAudioSession` `.playback` + 백그라운드 audio 모드 + `MPNowPlayingInfoCenter`.
- 짧은 효과음: SoundPool/Media3, AVAudioPlayer.
- "화면 꺼지면 중단"이 기존 앱의 핵심 불만이므로 처음부터 백그라운드 재생을 전제로 설계한다.
- 오디오 본문은 라이선스가 필요하다(05 문서에서 범위 문의).

### 5-3. 위젯 (P1)
| 플랫폼 | 설계 |
|---|---|
| Android (Glance 1.2.0) | 같은 프로세스 → 공유 Kotlin 코드(Room, DataStore)를 직접 호출. 자정 이후 WorkManager에서 `updateAll()` |
| iOS (WidgetKit) | SwiftUI 전용, 메모리 한도 30MB(초과 시 Jetsam), 갱신 예산 하루 40–70회. 앱이 **향후 30일치** 전례 데이터를 App Group JSON으로 미리 써 두고, 위젯은 자정 전환 타임라인으로 읽기만 한다. 쓴 뒤 `WidgetCenter.reloadAllTimelines()`(Swift). **Kotlin 프레임워크는 위젯에 링크하지 않는다**(메모리·크기 위험, widgetbridge README "링크하면 종료·심사 거부" 주장은 미확인) |

App Group JSON (제안, 값은 2026-09-28 예시)
```json
{
  "schemaVersion": 1,
  "generatedAt": "2026-09-28T03:00:00+09:00",
  "days": [
    {
      "date": "2026-09-28",
      "seasonLabel": "연중 시기",
      "dayLabel": "연중 제26주간 월요일",
      "celebration": null,
      "colorLabel": "녹색",
      "colorAccent": "Green",
      "lectionary": { "sunday": "가해", "weekday": "2해" },
      "devotionMonth": "순교자 성월"
    }
  ]
}
```
- 담는 값: 전례일명·색·주기·성인·성월(리서치 ③ 권장 항목). 기도 기록·지향은 넣지 않는다.
- `colorLabel`·`colorAccent`는 그날의 전례색(이름·배지 색, 기념일이면 기념일 색). 위젯의 전례색 배지는 `colorAccent`, 위젯 테마는 앱과 같이 Blue를 쓴다(헤더와 같은 규칙, [03-design-system.md](03-design-system.md) §6-1). 2026-10-11 전 설계에 있던 `themeAccent` 필드는 없앴다.

### 5-4. 햅틱·화면 꺼짐 방지·스크린 리더 안내
F2 묵주기도 기도 화면만 쓴다(54일·9일기도 화면은 진동·화면 유지 없음).

**햅틱** — shared `platform/Haptics`(인터페이스, `AppGraph.haptics`): `play(pattern)`, `prepare()`, `availability()`(진동기 없음·절전 모드). ViewModel 테스트는 가짜로 재생을 확인한다.

| 패턴 | 언제 | Android API 29+ | Android 26–28 | iOS |
|---|---|---|---|---|
| LIGHT | 알마다 | `createPredefined(EFFECT_TICK)` | 20ms 원샷(진폭 조절 가능하면 90) | `UIImpactFeedbackGenerator(.light)` |
| MEDIUM | 단 마지막 알(5번) | `EFFECT_HEAVY_CLICK` | 60ms 원샷(255) — 진폭 조절이 없어도 길이로 구분 | `UIImpactFeedbackGenerator(.medium)` |
| SUCCESS | 마침 | 세 번 커지는 파형 `[0,40,90,40,90,120]` | 같음 | `UINotificationFeedbackGenerator` success |
| UNDO | 한 알 되돌리기 | `EFFECT_DOUBLE_CLICK` | 20ms 두 번(80ms 간격) | `UINotificationFeedbackGenerator` warning |

- Android(`AndroidHaptics`): API 31+ `VibratorManager.defaultVibrator`, 그 전 `VIBRATOR_SERVICE`. 용도는 **MEDIA** — API 33+ `vibrate(effect, VibrationAttributes.createForUsage(USAGE_MEDIA))`, 26–32 `vibrate(effect, AudioAttributes(USAGE_MEDIA))`. API 33+에서는 '미디어 진동' 세기를 따르고 '터치 진동' 스위치와 무관하다(키보드 소리를 끄려고 터치 진동을 끈 사람도 묵주 진동은 받는다). 33 미만에서는 시스템이 짧은 진동을 터치 피드백으로 분류해 끌 수 있다(31–32 측정 대기). 절전 모드는 그래도 막는다(`IGNORED_FOR_POWER`) — 시작 화면의 진동 스위치에 안내가 붙는다. 매니페스트에 `VIBRATE`(일반 권한, 설치 때 부여). 계획은 순수 함수 `androidVibrationPlan(pattern, sdkInt, hasAmplitudeControl)`로 Android host 테스트(`AndroidVibrationPlanTest`).
- iOS(`IosHaptics`): 생성기 셋을 iosAppGraph에서 메인 스레드로 한 번 만들고, 울린 뒤 `prepare()`. 앱은 iOS 16+ iPhone 전용이라 모두 Taptic Engine이 있고 '시스템 햅틱' 스위치는 읽을 수 없어 `availability()`는 늘 AVAILABLE — 화면 표시와 낭독이 늘 켜져 있어 그 경우를 덮는다.
- 쓰지 않는 것: `View.performHapticFeedback`·Compose `LocalHapticFeedback`(터치 진동 스위치를 따르고, API 30 미만에 CONFIRM이 없고, 연속 패턴을 못 냄), Core Haptics(필요 없다. 이전에는 "`Shared`가 static 프레임워크라 Xcode 앱이 `-framework`를 링크해야 한다"는 것도 이유로 적었으나 틀렸다 — Kotlin/Native가 만든 정적 프레임워크의 객체 파일에 `-framework X` 자동 링크 항목이 들어 있어 쓰는 시스템 프레임워크는 Xcode 변경 없이 링크된다. §5-1).

**화면 꺼짐 방지** — `KeepScreenOnEffect()`(shared commonMain, `LifecycleResumeEffect`): 재개되면 켜고 일시정지·이탈 때 해제한다. 기도 화면이 기도 중일 때만 부른다(완료 화면·시작 화면은 아님). 플랫폼 깃발은 하나라 보유 수를 commonMain에서 센다(`KeepAwakeHolders` — 빠르게 나갔다 다시 들어오면 이전 화면의 해제가 새 화면의 보유보다 늦게 올 수 있다). 화면마다 `hold(apply)`로 보유하고 그것이 돌려준 해제만 부른다. Android는 Compose 뷰의 `keepScreenOn`(보이는 동안 창의 `FLAG_KEEP_SCREEN_ON`), iOS는 `UIApplication.idleTimerDisabled`(디버그 빌드는 `Oratio keepScreenOn=true/false` 로그 — 시뮬레이터 확인용). CMP iOS는 `didBecomeActive`/`willResignActive`를 RESUME/PAUSE로 보내므로 전화·제어 센터 뒤에도 다시 켜진다.

**스크린 리더 안내** — `rememberProgressAnnouncer()`(shared `platform/`, expect/actual): Android는 `View.announceForAccessibility`, iOS는 `null`. 기도 화면은 이것을 `BeadCounter(announce = …)`와 완료 문구에 넘긴다. Android에서는 둘 다 라이브 영역이 아니고 바뀔 때마다 알림 이벤트로 읽힌다 — TalkBack이 같은 노드의 잦은 내용 변경을 걸러 라이브 영역은 두 알에 한 번만 읽혔고, 완료 문구는 포커스 낭독에 끊겼다(docs/09 §5-1·§8-5). 알림 이벤트는 API 36에서 deprecated지만 대신 권하는 라이브 영역이 바로 이 제한을 받는다. iOS는 CMP가 라이브 영역 변경마다 VoiceOver 알림을 내므로 그대로 둔다.

### 5-5. 테마
- (2026-10-11 Serene Tech 개편) 앱 강조색은 항상 Blue다. 전례색은 전례일 머리의 배지에만 쓴다([03-design-system.md](03-design-system.md) §3). 라이트·다크·고대비 전환은 `animateColorAsState`.
- Material You 동적 색은 쓰지 않는다.
- 위젯은 GlanceTheme / SwiftUI에서 같은 토큰 값을 따로 쓴다.
- **테마 결정(구현)**: `resolveTheme(settings, systemDark)` 순수 함수(shared `app/`) → `ResolvedTheme(darkTheme, highContrast, prayerScale)`. 다크 = 테마 모드(SYSTEM이면 시스템 설정), 고대비·기도문 배율은 설정값. accent는 넘기지 않는다(`OratioTheme` 기본값 Blue). 2026-10-10까지는 `resolveTheme(settings, calendarDay, systemDark)`가 `themeAccent(day, pinned)`로 accent를 정했다. 전례일 헤더는 여전히 **달력 날짜**를 따른다(기도일 아님).
- `App(graph)`는 설정을 읽기 전(수 ms)에는 시스템 테마의 종이색만 그린다. 시스템과 다른 모드(예: 라이트 기기에서 DARK)를 저장한 사용자는 첫 몇 프레임에 시스템 테마 종이가 보일 수 있다(남은 위험, values-night 창 배경 등은 쉘 단계에서 판단).
- **시스템 바**: `@Composable expect fun SystemBarsEffect(themeMode, darkTheme)`
  - Android: `LocalActivity` → `enableEdgeToEdge(SystemBarStyle.dark/light(TRANSPARENT…))`를 darkTheme가 바뀔 때마다 다시 호출. MainActivity의 첫 호출(시스템 설정 기준)이 그 전 프레임을 맡는다.
  - iOS: 한 프레임 뒤 `view.window.overrideUserInterfaceStyle` 설정. SYSTEM이면 unspecified로 둔다 — override가 있으면 `isSystemInDarkTheme()`가 기기 설정 대신 override 값을 돌려주기 때문이다. 상태 표시줄은 창의 스타일을 따른다.
  - 골격의 남은 문제(docs/06 §6-1: 앱 안 테마 ↔ 시스템 바)를 앱 설정 기준으로 해소한다. **확인(2026-10-03)**: 앱 모드 3 × 시스템 2를 Android 13 에뮬레이터와 iOS 18.5 시뮬레이터에서 모두 확인 — 상태 표시줄·내비게이션 바(iOS 홈 인디케이터) 아이콘이 종이 위에서 읽힌다. iOS에서 라이트/다크 → 시스템 설정으로 돌아오면 override가 풀려 기기 설정을 다시 따른다.
  - 디자인 카탈로그(나 › 개발자)는 자체 테마 상태를 갖는 검증 하네스다. 다크 토글 등은 카탈로그 안에만 적용되고 바에 닿지 않으며, 처음 다크 여부는 `isSystemInDarkTheme()`를 따른다 — Android에서 앱 모드가 시스템과 다르면(예: 라이트 기기에서 다크) 카탈로그는 라이트로 시작한다(iOS는 창 override가 `isSystemInDarkTheme()`에 반영되므로 앱 모드로 시작할 것으로 보이나 미확인).

### 5-6. TTS (P1, 라이선스 확인 후)
- Android `TextToSpeech`(Locale.KOREAN), iOS `AVSpeechSynthesizer`(ko-KR), 또는 TextToSpeechKt 3.0.0.
- CMP 1.12부터 VoiceOver가 LocaleList를 지원 → Text에 ko-KR 지정.
- 한국어 음성 품질 미확인. CBCK 본문을 TTS로 읽는 것이 승인 범위에 드는지 05 문서에서 문의한다.

### 5-7. 공식 앱·웹 연결 (F1)
- 매일미사·성경 버튼은 공식 앱 또는 공식 웹으로 연결한다. 본문은 앱에 담지 않는다.
- 구현(shared `platform/`): `OfficialLinkLauncher.open(link, date, target = AUTO): OpenResult` 인터페이스 + 순수 함수 `launchPlan(link, date, platform, target)`(단위 테스트). `target`이 WEB·STORE면 그 단계만 시도한다(실패 안내 카드의 '웹에서 열기 / 스토어에서 받기').

| | Android 순서 | iOS 순서 |
|---|---|---|
| 매일미사 | 앱 `pk.catholic.missa` → 웹 `https://missa.cbck.or.kr/DailyMissa/{yyyyMMdd}` → `market://details?id=…` → Play 웹 | 웹(같은 주소) → App Store `https://apps.apple.com/kr/app/id346753847` |
| 성경 | 앱 `kr.or.catholic.bible` → 웹 `https://bible.cbck.or.kr/` → `market://` → Play 웹 | 웹(같은 주소) → App Store `…/id351056793` |

- 매일미사 날짜는 헤더와 같은 **달력 날짜**다(매일미사 페이지가 자정에 바뀐다). 사이트 루트 `https://missa.cbck.or.kr/`는 상수로 둔다(주소 형식이 바뀔 때 대비).
- Android: `getLaunchIntentForPackage`로 설치 여부를 보므로 앱 manifest에 `<queries><package …/></queries>`(Android 11+ 패키지 가시성)를 선언했다. 웹·스토어는 `ACTION_VIEW`, `ActivityNotFoundException`이면 다음 단계. 애플리케이션 컨텍스트에서 `FLAG_ACTIVITY_NEW_TASK`로 연다.
- iOS: 공식 앱의 URL 스킴은 미확인이라 앱을 직접 열지 않는다. 웹 주소가 공식 앱의 유니버설 링크라면 iOS가 앱으로 연다. `UIApplication.openURL` completion이 false면 다음 단계.
- 주소 확인(2026-10-03): 각 주소에 HEAD 요청 1회 — CBCK 두 주소와 Play 두 주소는 200, App Store 두 id는 앱 이름 주소(매일미사·가톨릭성경)로 301. 본문은 가져오지 않았다.

---

## 6. 데이터와 프라이버시

### 6-1. 콘텐츠 스키마 (기도문 번들 JSON)
기도문은 앱에 번들한 JSON으로 제공한다(오프라인 우선). 필드 = id, 제목, 분류, 블록[지시문/선창/응답/본문], 출처, 저작권 표기.

```json
{
  "id": "placeholder-sample",
  "title": "자리표시 기도",
  "category": "sample",
  "locale": "ko-KR",
  "licenseStatus": "placeholder",
  "copyAllowed": false,
  "blocks": [
    { "type": "rubric",   "text": "자리표시 지시문입니다." },
    { "type": "versicle", "text": "자리표시 선창 문장입니다." },
    { "type": "response", "text": "자리표시 응답 문장입니다." },
    { "type": "body",     "text": "이 문장은 레이아웃을 확인하려고 직접 쓴 자리표시 본문입니다." }
  ],
  "source": null,
  "copyright": null
}
```
| 필드 | 규칙 |
|---|---|
| blocks.type | rubric(지시문) / versicle(선창, 기도서 ○) / response(응답, ●) / together(다 함께, ◎) / leader(사제·주송자, 기도서의 ╋·┼·✠) / body(본문) → [03-design-system.md](03-design-system.md) §4-2 스타일에 대응. 옛 값 `sign`은 `leader`로 읽는다(2026-10-10, 기도서에서 십자 표시는 사제·주송자 부분) |
| blocks.lines · blocks.text | 본문. `lines`(줄 배열, 2026-10-10부터 기본, 빈 줄은 버림) 또는 `text`(줄바꿈 `\n`이 든 문자열). 둘 다 있으면 `lines`. 지시문은 보통 `text` 한 줄 |
| source | 본문의 출처. `translated`면 원문 이름(예: 라틴어 전통 기도문 「Pater noster」)이고 상세 화면 아래에 보인다. 승인본이면 승인받은 출처(예: 가톨릭 기도서 판차) |
| copyright | CBCK가 지정하는 저작권 표기 문구. 승인 전에는 null |
| locale (추가 제안) | 다국어 확장 대비 |
| licenseStatus | approved / **translated** / **local** / pending / placeholder. `translated`는 오래된 원문을 이 저장소에서 직접 옮긴 본문이다(2026-12-24, 공식 기도문 아님). **approved·translated·local만 본문을 표시**하고(블록이 하나 이상 있을 때), 나머지는 이름·분류만 보여 주며 "본문은 아직 준비 중이에요" 안내를 띄운다. `local`은 로컬 파일을 합친 결과에만 생기는 상태다(아래) |
| copyAllowed (추가 제안) | CBCK 승인 범위에 복사가 들어 있을 때만 true. 기본 false. `licenseStatus = approved`이면서 true일 때만 PrayerText가 "전체 복사" 버튼을 보인다([03-design-system.md](03-design-system.md) §6-2). 허락 여부는 [05-cbck-license-request.md](05-cbck-license-request.md) §9-4에서 문의 중이며, 그 전에는 복사·공유 기능이 없다(05 §4) |

- CBCK 공식 본문은 승인 후 탑재한다. 그 전에는 오래된 라틴어 원문을 직접 옮긴 글만 번들한다. 원문과 검수 상태는 [12](12-prayer-texts-verification.md).

**기도 목록 콘텐츠와 로컬 본문 (기도 탭, 2026-10-10)**
| 항목 | 내용 |
|---|---|
| 번들 목록 | `feature/pray/content/PrayerCatalogJson.kt`의 `PRAYER_CATALOG_JSON`(Kotlin 문자열, 묵주기도 순서 JSON과 같은 방식이라 모든 대상의 테스트가 앱이 싣는 내용을 검사). 항목 = `id`·`title`·`category`(`basic` 기본 기도 / `occasion` 때에 맞는 기도 / `confession` 고백·청원)·`order`·`licenseStatus: "translated"`·`source`·`blocks`(직접 옮긴 본문). 15개. 같은 기도 id는 묵주기도 순서 JSON과 같은 이름을 쓴다 |
| 로컬 본문 파일 | `shared/src/commonMain/composeResources/files/prayers.local.json`. **`.gitignore`에 올라 있어** 저장소에 들어가지 않는다. 번들 목록과 같은 스키마이고 `id`·`blocks`만 읽는다. composeResources라서 Android APK 자산과 iOS 앱 번들에 함께 패키징되고(`Res.readBytes("files/prayers.local.json")`), 파일이 없으면 읽기가 실패해 번들 목록만 쓴다 |
| 합치기 | 앱이 처음 목록을 불러올 때 한 번(`PrayerRepository.load()`): 번들 목록에 로컬 블록을 **`id`로** 덮어쓴다. `translated` 본문도 덮어쓴다. 합쳐진 항목의 `licenseStatus`는 `local`이 되고 `source`는 지워지며 제목·분류·순서는 번들 목록이 정한다. 번들에 없는 `id`, 블록이 없거나 본문이 빈 항목, 모르는 `type`의 블록은 무시한다. 이미 `approved` 본문이 있는 항목은 로컬 파일이 덮어쓰지 않는다 |
| 오류 | 로컬 파일이 없거나·읽을 수 없거나·JSON이 깨졌거나·항목 하나가 깨졌어도 예외를 던지지 않는다. 깨진 항목만 건너뛰고(파일 전체가 깨졌으면 번들 목록만) 앱은 계속 동작한다 |
| 템플릿 | 저장소의 `content/prayers.local.template.json` — 모든 `id`와 비어 있는 블록 칸(종류별 `text: ""`). 사용법은 README "기도문 본문 채우기" |
| 복사·공유 | 없다. 기도 상세는 `copyAllowed`와 무관하게 복사·선택·공유 동작을 두지 않는다(허락 범위가 정해지기 전, 05 §4) |
| 배포 | 로컬 파일이 들어간 빌드는 배포하지 않는다. 허락이 나면 `approved`로 번들 목록에 옮기고 로컬 파일 방식은 개발자 전용으로 남긴다 |
- 묵주기도·54일기도 순서도 같은 방식(기도 id + 반복 횟수 목록)으로 표현하고, 순서 자체는 지도 신부 감수 후 고정한다.

### 6-2. 로컬 저장과 기도일
| 데이터 | 저장소 |
|---|---|
| 기도 기록(오늘 체크리스트), 54일·9일기도 진행(일정·기록·지향 메모) | Room `oratio.db` |
| 묵주 진행 위치 | DataStore `oratio_rosary.preferences_pb` (§9-1) |
| 설정(배율·테마·서체·알림·기도일 경계) | DataStore Preferences |

**기도일(prayer day) 규칙**
- 경계 시각 기본 03:00(설정 가능).
- 계산: 기기 시간대 기준 현지 날짜·시각을 구하고, 시각이 경계보다 이르면 전날, 아니면 그날. (Instant에서 3시간을 빼는 방식이 아니라 현지 시각 비교로 한다.)
- 예: 02:59 → 전날 기도일, 03:00 → 그날 기도일.
- 순수 함수로 commonMain에 두고 단위 테스트한다(자정 전후 기록 오류 방지).
- 전례일 표시(달력 날짜)와 기도 기록(기도일)은 서로 다른 기준이다. 00:00–02:59 표시 방식은 F1에서 정한다.
- 54일·9일기도도 같은 기도일을 쓴다: 그날 바쳤어요(ON_DAY)는 그 일차의 예정일, 보충(MAKEUP)은 화면의 기도일로 기록한다([02-product.md](02-product.md) §8-4).

**구현 (core:data)**
| 항목 | 내용 |
|---|---|
| 기도 기록 테이블 | `prayer_check(prayer_day TEXT 'yyyy-MM-dd', item_id TEXT, checked_at_ms INTEGER, PRIMARY KEY(prayer_day, item_id))`. 체크 해제는 행 삭제. 타입 변환기 없음. `item_id`는 체크리스트 항목의 저장 id(`angelus`…). 모르는 id는 남겨 두고 읽을 때 뺀다. 54일·9일기도는 이 표에 쓰지 않는다(아래 자체 표가 유일한 기록) |
| 54일·9일기도 테이블 (v2, F3) | `novena(id INTEGER PK AUTOINCREMENT, kind 'rosary54'·'novena9', start_date, mystery_cycle 'three'·'four'·'none', imported_through, intention, reminder_minutes, missed_ack_through, archived_at_ms, created_at_ms)` — id는 다시 쓰지 않는다(F5 알림 id용). `novena_shift(novena_id, seq, from_day, new_date, created_at_ms, PK(novena_id, seq))` = 이어 가기. `novena_day(novena_id, day, kind 'on_day'·'makeup', prayed_on, checked_at_ms, PK(novena_id, day))` = 바친 날. 둘 다 `ON DELETE CASCADE`. 날짜는 ISO 문자열, 종류는 저장 id(서수 아님), 타입 변환기 없음. 예정일은 저장하지 않고 시작일 + 이어 가기로 계산한다(§9-2). 읽을 수 없는 행(모르는 종류, 잘못된 날짜)은 빼고 지우지 않는다 |
| 마이그레이션 | v1 → v2 `AutoMigration(from = 1, to = 2)` — 표 세 개를 더하기만 하고 `prayer_check`는 그대로(`OratioDatabaseMigrationTest`: 손으로 만든 v1 파일을 v2로 열기, 새 설치와 스키마 동일, 외래 키 연쇄 삭제. jvm·iOS). 스키마 `core/data/schemas/…/2.json` 커밋. 파괴적 대체(`fallbackToDestructiveMigration*`)는 쓰지 않는다 — 마이그레이션이 없으면 테스트가 실패해야 하고 기록을 지우면 안 된다 |
| 54일·9일기도 API | `NovenaRepository`: `novenas: Flow<List<Novena>>`(보관 포함, 시작일·id 순) · `novena(id)` · `create(draft, prayerDay)`(상한 `NovenaLimits.MAX_ACTIVE` = 4) · `markPrayed(id, day, prayerDay, kind)` · `clearPrayed` · `continueMissed(id, prayerDay)`(이어 가기, DAO 트랜잭션에서 다시 확인 — 두 번 눌러도 한 번) · `keepMissed`(보충하기) · `setIntention` · `archive`(단방향) · `delete`. 쓰기는 모두 순수 함수 `NovenaRules`가 정하고, 시작한 쓰기는 호출한 화면이 닫혀도 끝까지 간다(`NonCancellable`). `prayerDay`는 화면에 보이던 기도일. 알림 시각(`reminder_minutes`)은 F5가 쓰고 F3는 읽기만 |
| 기록 API | `PrayerRecordRepository.completedOn(prayerDay): Flow<Set<ChecklistItem>>`(모르는 id는 제외), `setCompleted(prayerDay, item, done)`. 화면에 보이던 기도일을 넘긴다(03:00 직후 체크도 그 목록의 날에 기록) |
| 설정 키 | `theme_mode`(system/light/dark), `high_contrast`, `prayer_scale_percent`(90–200, 10 단위), `prayer_day_boundary_minutes`(0–300, 기본 180), `enabled_checklist`(저장 id 집합, 기본 angelus·rosary; 키가 없으면 기본값, 빈 집합이면 모두 끔). 서수는 저장하지 않는다. 모르는 값은 기본값, 범위 밖 값은 읽기·쓰기 때 보정. `update(transform)`은 원자적. 파일 손상은 기본값으로 교체. 옛 키 `pinned_accent`(테마 색 고정, 2026-10-11 삭제)는 읽지 않고 다음 저장 때 지운다 |
| 파일 위치 | Android: DB `getDatabasePath("oratio.db")`, 설정 `files/datastore/oratio_settings.preferences_pb`. iOS: 둘 다 `Library/Application Support/`(create=true). 드라이버는 모든 플랫폼 `BundledSQLiteDriver` |
| 기도일 | `PrayerDay.of(LocalDateTime, boundary)` — 현지 벽시계 비교 |
| 오늘 | `TodayProvider(clock, zone, boundary: Flow<LocalTime>, recheck = 1분)`. `today: Flow<TodaySnapshot(calendarDate, prayerDay, zone, boundary)>`는 지금 값을 내고, 다음 자정·경계 시각(그 사이 UTC 오프셋이 바뀌면 그 순간)까지 자다가 정확히 갱신한다. 최대 1분마다 다시 확인(시간대·수동 시계 변경), `refresh()`는 즉시(앱 복귀 시 — Android는 기기가 잠들면 타이머가 멈춘다), 경계 설정이 바뀌면 다시 시작, 같은 스냅샷은 반복하지 않는다. 수집 중일 때만 돈다(`collectAsStateWithLifecycle`) |
| 서머타임 | 경계가 공백 안에 있으면(예: 뉴욕 3월 둘째 일요일 02:30) 시계가 03:00으로 건너뛰는 순간 기도일이 바뀐다. 반복되는 시간(가을)에는 기본 경계 03:00에서 아무것도 다시 내지 않는다. 경계가 반복 구간 안에 있으면(예: 01:30) 벽시계 규칙대로 기도일이 한 번 되돌아갔다가 다시 바뀐다(한국은 서머타임 없음) |

### 6-3. 프라이버시
- 종교 정보는 개인정보보호법 제23조 '사상·신념' 민감정보로 보는 해석이 일반적이다(법률 검토 필요).
- 원칙: 로컬 우선 저장, 계정 없이 시작, 분석은 익명·동의 기반, 지향(청원 내용)은 서버로 보내지 않는다, 광고·추적 SDK 없음.

| 데이터 | 저장 위치 | 서버 전송 | 비고 |
|---|---|---|---|
| 기도 기록·54일 진행 | 기기 | 안 함 | 백업·복원은 P1(파일) |
| 지향 메모 | 기기 | 안 함 | 분석 이벤트에도 넣지 않음. 기기 백업에는 지금 포함(아래 열린 결정) |
| 세례명·영명축일 | 기기 | 안 함 | 종교 정보 |
| 설정 | 기기 | 안 함 | |
| "지금 쓰는 앱" 응답 | 기기 | 분석 동의 시 익명 이벤트 | H5 |
| 분석 이벤트 | — | 동의 시에만, 익명 | 광고 ID·기기 고유 식별자 없음 |
| 영적 예물(제목·대상·항목·합계·닉네임 선택) | Supabase 서울 리전 | 함 | 익명 인증, RLS, 연락처 없음, 마감 후 보관 기간이 지나면 자동 삭제. **서버에 남는 유일한 종교 관련 데이터** → 동의 흐름·처리방침 법률 검토 대상 |
| 앱 안 피드백 | 서버(도구 미정) | 사용자가 보낼 때 | 연락처 없음 |

- 스토어 개인정보 표기(Apple 개인정보 라벨, Play 데이터 보안)는 위 표와 일치시킨다.
- **기기 백업(개인정보 결정 필요, 기본값 유지)**: Android 자동 백업(`android:allowBackup="true"`, Google 계정 백업)과 iOS iCloud·기기 백업(Application Support 포함)에 기도 기록 DB와 설정 파일이 들어간다. `oratio.db`에는 54일·9일기도 진행과 **지향 메모**(`novena.intention`)도 있어 함께 들어간다 — 앱이 보내지는 않지만 메모가 사용자 계정의 클라우드 백업으로 기기를 떠난다(02 §8-4 수용 기준 "지향 메모는 기기에만"과 임시 규칙 P18). 사용자가 기기를 바꿔도 기록이 이어지는 장점이 있지만, 종교 활동 기록이 사용자 계정의 클라우드 백업에 남는다. 지금은 플랫폼 기본값을 유지하고 열린 결정으로 둔다. 빼기로 하면 Android는 `dataExtractionRules`/`fullBackupContent`로 `oratio.db`·`datastore/`를 제외하고, iOS는 파일에 `NSURLIsExcludedFromBackupKey`를 설정한다.

---

## 7. 전례력 엔진 명세 (core:liturgy)

### 7-1. 원칙과 범위
- 한국 전례력을 담은 라이브러리나 API가 없다 → **순수 Kotlin(commonMain) + kotlinx-datetime으로 직접 구현**한다.
- romcal·LitCal은 보편 전례력 테스트 대조용(개발 시점 오라클)으로만 참고한다. 앱은 실행 중에 네트워크를 쓰지 않는다.

| 참고 구현체 | 라이선스 | 메모 |
|---|---|---|
| romcal | MIT, TS, 3.0.0-dev.140 | 국가 전례력 약 60개, 한국 없음·ko 로케일 없음. 2026-10-03 보편 전례력 99행 대조(§8-6) |
| LitCal API | Apache-2.0, PHP, v5.7(2025-12-16) | VA/CA/IT/NL/US + dev HR. 2026-10-03 25개 연도 대조(§8-6) |
| calendarium-romanum | LGPL-3/MIT, Ruby | |
| paranSaeu/LiturgicalCalendar | 라이선스 없음 | Kotlin 한국어 취미 프로젝트 — **재사용 불가, 참고만** |
| Java/Kotlin 라이브러리 | — | 유지보수 중인 것 없음 |

| 구분 | 범위 |
|---|---|
| **골격** (PR #4) | ① 부활절(Meeus/Jones/Butcher) ② 이동 축일 ③ 시기 판정 ④ 시기 색 + 성지 주일·성금요일·성령 강림 홍색 |
| **P0** (feat/liturgy-p0) | 13단계 순위(§7-8), 시간 전례 주간·요일(`TemporalDay`), 독서 주기, 성월, 성인력 P0(대축일·축일·의무 기념일) + 한국 고유(9/20 대축일, 5/29, 12/8 칭호), 이동·생략·기념(commemoration), 설·한가위 기원 미사와 7/5 신심 미사, 한국어 표기(`core.liturgy.ko`), 검수 문서([07](07-liturgical-calendar-review.md))와 출시 게이트 |
| **P1** | 선택 기념일(카탈로그 `Tier.P1` 행 추가만 하면 되도록 구조는 P0에 있음), 토요일 성모 기념, 특별 주일(군인 주일 등 연도별 발표 데이터) |

### 7-2. 부활절 (Meeus/Jones/Butcher)
리서치 ③ 원문 그대로(정수 나눗셈). 2026년 적용 시 4/5, CBCK 발표와 일치.
```
a=Y%19; b=Y/100; c=Y%100; d=b/4; e=b%4; f=(b+8)/25; g=(b-f+1)/3
h=(19a+b-d-g+15)%30; i=c/4; k=c%4; l=(32+2e+2i-h-k)%7; m=(a+11h+22l)/451
month=(h+l-7m+114)/31; day=(h+l-7m+114)%31+1
```

### 7-3. 이동 축일 (E = 부활절)
| 축일 | 계산 | 한국 | 2026 |
|---|---|---|---|
| 재의 수요일 | E−46 | | 2/18 |
| 주님 수난 성지 주일 | E−7 | | 3/29 |
| 성금요일 | E−2 | | 4/3 |
| 부활 대축일 | E | | 4/5 |
| 주님 승천 | E+42 | **주일로 옮김** (보편 전례력의 목요일 E+39 대신 — E+39는 도출/일반 지식, 감수 대상) | 5/17 |
| 성령 강림 | E+49 | | 5/24 |
| 교회의 어머니 복되신 동정 마리아 기념일 | E+50 | | 5/25 |
| 삼위일체 | E+56 | | 5/31 |
| 성체 성혈 | E+63 | **주일로 옮김** | 6/7 |
| 예수 성심 | E+68 | | 6/12 |
| 티 없으신 성모 성심 기념일 | E+69 | | 6/13 |
| 주님 공현 | 1/2–8 사이 주일 | **주일로 옮김** | 1/4 |
| 주님 세례 | 공현 다음 주일. 공현이 1/7이나 1/8이면 그다음 월요일 | | 1/11 |
| 그리스도왕 | 대림 제1주일 −7일 | | 11/22 |
| 대림 제1주일 | 11/27–12/3 사이 주일(11/30에 가장 가까운 주일) | | 11/29 |
| 성가정 | 성탄 팔일 축제 안의 주일. 성탄이 주일이면 **12/30**(도출, 감수 대상 — 2022-12-30 대조) | | 12/27 |

- 2026년 값은 모두 CBCK와 일치(리서치 ③).
- 함수: `trinity`, `sacredHeart`, `christTheKing`, `holyFamily`가 P0에서 추가됐다(§7-12).

### 7-4. 시기 경계와 판정 (v0)
| 시기 | 시작 | 끝 | 기본 색 |
|---|---|---|---|
| 대림 | 대림 제1주일 | 12/24 | 자색 |
| 성탄 | 12/25 | 주님 세례 (다음 해 1월) | 백색 |
| 연중 (전반) | 주님 세례 다음 날 | 재의 수요일 전날 | 녹색 |
| 사순 | 재의 수요일 | 성주간 수요일 | 자색 |
| 파스카 성삼일 | 성목요일 | 성토요일 | 날짜별(아래) |
| 부활 | 부활 대축일 | 성령 강림 대축일 | 백색 |
| 연중 (후반) | 성령 강림 다음 날 | 대림 제1주일 전날 | 녹색 |

```
season(d):
  E = easter(d.year); adv1 = advent1(d.year); bap = baptism(d.year)
  d <= bap            -> CHRISTMAS   // 1/1 ~ 주님 세례
  d <  E-46           -> ORDINARY
  d <  E-3            -> LENT
  d <  E              -> TRIDUUM     // 성목·성금·성토 (날짜 단위)
  d <= E+49           -> EASTER
  d <  adv1           -> ORDINARY
  d <  12/25          -> ADVENT
  else                -> CHRISTMAS
```
- **날짜 단위 단순화**: 실제 성삼일은 성목요일 저녁 주님 만찬 미사부터 부활 주일 저녁기도까지다(일반 지식 — 리서치 미수록, 감수 대상). 엔진은 날짜 단위로 판정하므로 성목요일~성토요일을 성삼일로, 부활 주일을 부활 시기 첫날로 둔다(감수 대상).

### 7-5. 전례색과 테마
| 날 | 색 |
|---|---|
| 시기 기본 (`seasonColor`) | 대림·사순 자 / 성탄·부활 백 / 연중 녹. 성삼일은 시기 색이 없어 그날 색과 같다 |
| 전례일이 있는 날 (`color`) | 그 전례일의 색(GIRM 346): 순교자·사도·복음사가(요한 제외)·수난·성 십자가 현양·성령 강림은 **홍**, 위령의 날·재의 수요일·성토요일은 **자**, 그 밖은 **백** |
| 주님 수난 성지 주일 (E−7) | 홍 (전례일 `palm_sunday…`) |
| 성목요일 (E−3) | 백 (주님 만찬 미사 기준 — 도출/일반 지식, 감수 대상) |
| 성금요일 (E−2) | 홍 |
| 성토요일 (E−1) | **자 (임시)** — 낮 미사 없음, 부활 성야는 날짜 단위로 부활 주일에 포함(§7-4). CBCK 2026 매일미사 대조 대상([07](07-liturgical-calendar-review.md) F-8) |
| 대림 제3주일·사순 제4주일 | **자** (장미색은 선택, 엔진은 내지 않는다) |

- GIRM 346: 백·홍·녹·자 기본. 장미색은 대림 제3주일·사순 제4주일 선택(2026 매일미사는 사순 제4주일 [자]). 흑색은 위령 미사 가능, 금색은 장엄한 날 대체. 한국 장례 미사 색 특칙 미확인.
- 불변식: `color == celebration?.color ?: seasonColor` (전 범위 sweep으로 검사, §8-6).
- **그날의 전례색은 전례일 머리 배지에만 쓴다**([03-design-system.md](03-design-system.md) §3-3). 테마 accent는 항상 Blue다(2026-10-11). 그 전에는 shared가 등급을 보고 테마 accent를 따로 정했다(`pinned ?: (if (day.rank.isFeastOrHigher) day.color else day.seasonColor)`, 기념일·평일은 시기 색 유지) — 개편으로 없앴다.

  | 값 | 정하는 곳 | 규칙 |
  |---|---|---|
  | `LiturgicalDay.color` — 그날의 전례색 | core:liturgy | 그날 거행하는 전례의 색. 기념일이면 기념일 색. 헤더에 색 이름(텍스트)과 견본으로 표시 |
  | `LiturgicalDay.seasonColor` — 시기 색 | core:liturgy | 위 표 '시기 기본' |

  | 날짜 | `color` (헤더 배지) |
  |---|---|
  | 2026-09-20 한국 순교자 대축일 (주일) | 홍 |
  | 2026-05-29 복자 윤지충 바오로와 동료 순교자 기념일 (연중) | 홍 |
  | 2026-05-25 교회의 어머니 기념일 | 백 |
  | 2025-05-29 같은 기념일 (부활 시기) | 홍 |
  | 2026-03-29 주님 수난 성지 주일 | 홍 |
  | 2026-05-31·06-07·06-12·11-22·11-01·12-08·12-27 | 백 |
  | 2027-02-22 성 베드로 사도좌 축일 (사순 평일) | 백 | Gold |
  | 2026-11-02 위령의 날 | 자 | Violet (순위 3 — [07](07-liturgical-calendar-review.md) F-6) |
  | 2026-02-17 설 (기원 미사는 테마를 바꾸지 않음) | 녹 | Green |

### 7-6. 주간 번호 (`TemporalDay`)
리서치 ③ 공식(정수 나눗셈). 2026-05-28 = 제8주간으로 CBCK와 일치. 33주만 있는 해 자동 처리.
```
연중 전반부 (주님 세례 ~ 재의 수요일 전날):
  B' = 주님 세례 당일(주일인 경우) 또는 그 이전 주일
  week = (d − B') / 7 + 1
연중 후반부 (성령 강림 다음 날 ~ 대림 제1주일 전날):
  S = d 당일 또는 그 이전 주일
  week = 35 − (대림 제1주일 − S) / 7
대림: (d − 대림 제1주일) / 7 + 1                       // 1–4
사순: 재의 수요일 ~ 그 토요일 = 0, 이후 (d − 사순 제1주일) / 7 + 1   // 0–5
부활: (d − E) / 7 + 1                                   // 팔일 축제 1, 부활 제2주일부터 2–8
```

| `TemporalDay` | 날짜 | 한국어 형식(초안, [07](07-liturgical-calendar-review.md) B) |
|---|---|---|
| `Advent(week, dayOfWeek, decemberDay)` | 대림 제1주일 ~ 12/24 (`decemberDay`는 12/17–24 평일) | 대림 제{w}주일 / 대림 제{w}주간 {요일} |
| `ChristmasOctave(day, dayOfWeek)` | 12/25(1) ~ 1/1(8) | 성탄 팔일 축제 제{n}일 |
| `ChristmasTime(januaryDay, afterEpiphany, dayOfWeek)` | 1/2 ~ 주님 세례 | 1월 {n}일 / 주님 공현 대축일 후 {요일} |
| `Lent(week, dayOfWeek)` | 재의 수요일 ~ 성지 주일 전 토요일 | 재의 수요일 후 {요일} / 사순 제{w}주일 / 사순 제{w}주간 {요일} |
| `HolyWeek(dayOfWeek)` | 성지 주일 ~ 성토요일 | 성주간 {요일} |
| `EasterOctave(dayOfWeek)` | E ~ E+6 | 부활 팔일 축제 {요일} |
| `Easter(week, dayOfWeek)` | E+7 ~ E+49 | 부활 제{w}주일(제2주일은 "(하느님의 자비 주일)") / 부활 제{w}주간 {요일} |
| `Ordinary(week, dayOfWeek)` | 연중 두 부분 | 연중 제{w}주일 / 연중 제{w}주간 {요일} |

- 2026은 전반부가 제6주간(2/17)에서 끝나고 성령 강림 다음 날(5/25)이 제8주간이다 — 제7주간 생략(공식에서 도출, CBCK 대조 필요). 리서치 표기: 2026 연중 시기 34주간.
- 그리스도왕 대축일 = 연중 제34주일. `LiturgicalDay.week`는 `temporal?.week`(성주간·성탄 팔일 축제·성탄 시기는 null).

### 7-7. 독서 주기
| 구분 | 공식 | 2026 |
|---|---|---|
| 전례년 Y (`liturgicalYear(date)`) | 대림 제1주일부터 시작하는 해 = 대림 이후 해의 연도 | 2025-11-30 ~ 2026-11-28 = 전례년 2026 |
| 주일 (`SundayCycle`) | Y % 3: 1 = 가해(A), 2 = 나해(B), 0 = 다해(C) | 가해 (CBCK 일치) |
| 평일 (`WeekdayCycle`) | 홀수해 1해(I), 짝수해 2해(II) | 짝수해 = 2해 (CBCK 일치) |

- 도출: 2026-11-29(대림 제1주일)부터는 전례년 2027 → 나해·1해(CBCK 대조 필요). 모든 날에 두 주기를 넣는다.

### 7-8. 우선순위와 이동
**순위표** (`LiturgicalRank`, UNLY 59 = CBCK '전례력의 이해' 13단계. `level = ordinal + 1`, 순서는 테스트로 고정)

| 단계 | 값 | 해당 |
|---|---|---|
| 1 | `TRIDUUM` | 성목·성금·성토(날짜 단위), 부활 대축일 |
| 2 | `PRINCIPAL` | 성탄·공현·승천·성령 강림, 대림·사순·부활 주일, 재의 수요일, 성주간 월–수, 부활 팔일 축제 |
| 3 | `SOLEMNITY` | 보편 전례력 대축일, 위령의 날 |
| 4 | `PROPER_SOLEMNITY` | 고유 대축일 — 한국: 9/20 |
| 5 | `FEAST_OF_THE_LORD` | 주님 축일(2/2·8/6·9/14·11/9 라테라노, 주님 세례, 성가정) |
| 6 | `SUNDAY` | 성탄 시기·연중 주일 |
| 7 | `FEAST` | 성모·성인 축일 |
| 8 | `PROPER_FEAST` | 고유 축일 (한국 P0 없음) |
| 9 | `PRIVILEGED_WEEKDAY` | 12/17–24 평일, 성탄 팔일 축제, 사순 평일(재의 수요일 다음 목–토 포함) |
| 10 | `MEMORIAL` | 보편 의무 기념일 |
| 11 | `PROPER_MEMORIAL` | 고유 의무 기념일 — 한국: 5/29 |
| 12 | `OPTIONAL_MEMORIAL` | 선택 기념일 (P1) |
| 13 | `WEEKDAY` | 그 밖의 평일 |

`isFeastOrHigher` = 1–8단계(테마 규칙, §7-5).

**카탈로그 → 순위**: 대축일 = 3(한국 고유 4), 축일 = 7(주님 축일 5), 의무 기념일 = 10(한국 고유 11), 선택 기념일 = 12. 성탄·공현·승천·성령 강림·재의 수요일·성지 주일은 2, 성삼일·부활은 1, 위령의 날은 3(등급 없음).

**하루 결정** (`YearContext.resolve`)
```
base = 그날의 시간 전례(시기, TemporalDay, 순위 1·2·6·9·13, seasonColor)
pool = 그날의 시간 전례 전례일 + 그날로 배치된 대축일 + 그날 날짜의 축일·기념일(이동하지 않는다)
정렬 = (순위, 출처 [시간 전례 < 보편 < 한국], 대상 [주님 < 성모 < 성인], id 순)   // 동순위 판정 T1·T2·T3
winner = 1등이 base 순위 이하(같으면 전례일이 이긴다)이고 선택 기념일이 아니면 그 전례일, 아니면 없음
rank = winner?.rank ?: base 순위;  color = winner?.color ?: seasonColor
특전 평일(9)이면 진 기념일은 commemorations, 평일(13)이면 진 선택 기념일은 optionalMemorials(P1), 그 밖에는 생략
```

**대축일 배치** (`placeSolemnities`, 연도별 한 번. 3/19, 3/25, 6/24, 6/29, 8/15, 9/20, 11/1, 11/2, 12/8을 날짜순으로)
1. 제날짜의 모든 경쟁자(시간 전례 순위, 시간 전례 전례일, 이미 배치된 대축일)를 이기면 제날짜.
2. 아니면 이동:
   - 주님 탄생 예고가 성지 주일 ~ 부활 제2주일이면 → **부활 제2주일 다음 월요일**(UNLY 60, 팔일 축제 뒤) — 2024 → 4/8
   - 성 요셉이 성주간(성지 주일 포함)이면 → **성지 주일 전 토요일**(2008 관행) — 2008 → 3/15
   - 대림·사순·부활 주일(성지 주일·부활 제외)이면 → **다음 월요일**(UNLY 5, 개정) — 12/8 → 12/9
   - 그 밖에는 **가장 가까운 빈 날**(UNLY 60). 빈 날 = 순위 9 이상인 평일이고 1–8단계 전례일·배치가 없는 날. 거리가 같으면 **앞날**(2022 세례자 요한 → 6/23)
3. 배치는 그해 안에서 끝난다(sweep으로 검사, 최대 15일).

**임시 규칙** (근거가 없거나 한국 결정이 필요한 것 — [07](07-liturgical-calendar-review.md) §F)
| 규칙 | 지금 값 |
|---|---|
| 같은 날 시간 전례 성모 기념일(성모 성심·교회의 어머니)과 다른 의무 기념일 | 성모 기념일(T1/T2). 교회의 어머니는 경신성사성 2018-03-24 알림 그대로. 성모 성심은 Prot. 2671/98/L 알림(둘 다 선택, LitCal이 따름)과 2018 알림(성모 우선, 성모 성심을 같은 예로 듦)이 엇갈려 임시([07](07-liturgical-calendar-review.md) §F-3) |
| 성체 성혈(주일)·예수 성심과 겹치는 6/24·6/29 (2057, 2068) | 6/23, 6/28 (선례 없음) |
| 설·한가위 기원 미사 | 순위 5단계 이하(5–13)인 날만 제시(GIRM 374 유추). 2032 설 = 재의 수요일 → 제시 안 함 |
| 7/5 신심 미사 | 매년 `votiveMasses`에 넣고, 그날 전례(주일 포함)는 그대로 |
| 위령의 날 테마 | 순위 3이라 자색 |
| 성토요일 색 | 자색 |
| 성탄이 주일인 해의 성가정 | 12/30 |
| 규칙의 시대 | 현재 규칙을 모든 연도(1583–4099)에 적용(예: 2008년에도 교회의 어머니 기념일) |

### 7-9. 한국 전례력 사실 (CBCK 매일미사 기준)
| 날짜 | 전례일 | 등급/비고 | 엔진 |
|---|---|---|---|
| 9/20 | [홍] 성 김대건 안드레아 사제와 성 정하상 바오로와 동료 순교자들 | 대축일. 2026년은 주일인데도 대축일로 거행 | 보편 의무 기념일을 한국 패치로 대축일(순위 4)로 올림 |
| 7/5 | [홍] 한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 | **현재 대축일 아님.** 2019 추계 총회 결정으로 "과거 대축일이었던 7월 5일에 신심 미사를 성대하게". 2026 표기도 "신심 미사" | `VotiveMass(ANDREW_KIM_TAEGON_DEVOTIONAL, DEVOTIONAL, RED)` |
| 5/29 | [홍] 복자 윤지충 바오로와 동료 순교자들 | 한국 고유 기념일(2014 시복). 2026은 성 바오로 6세 교황과 함께 표기. gcatholic 6/1 표기는 CBCK와 불일치 → CBCK 따름 | 고유 의무 기념일(순위 11). 바오로 6세(선택 기념일)는 P1 |
| 12/8 | 한국 교회의 수호자, 원죄 없이 잉태되신 복되신 동정 마리아 | 대축일. 대림 주일과 겹치면 다음 날(예: 2024 12/9) | 순위 변화 없음, 한국어 칭호만 다름 |
| 음력 1/1 | [백] 설 | 2026-02-17, 기원 미사 선택 | `VotiveMass(SEOLLAL, OPTIONAL_VOTIVE, WHITE)` |
| 음력 8/15 | [백] 한가위 | 2026-09-25, 수확 감사 미사 선택 | `VotiveMass(CHUSEOK, OPTIONAL_VOTIVE, WHITE)` |

- 의무 축일: 모든 주일, 성탄(12/25), 천주의 성모 마리아(1/1), 성모 승천(8/15). 공현·승천·성체 성혈은 주일로.
- 성령 강림 후 목요일 '영원한 대사제 축일'은 한국 전례력에 없음(2026-05-28은 연중 제8주간 목요일).
- 특별 주일(용어집): 해외 원조 1월 마지막 주일, 성소 부활 제4주일, 홍보 주님 승천, 생명 5월 첫째 주일, 청소년 5월 마지막 주일, 교황 성 베드로·바오로 근처 주일, 농민 7월 셋째 주일, 조부모와 노인 7월 넷째 주일, 전교 10월 마지막 주일 전 주일, 평신도 연중 제32주일, 인권 대림 제2주일, 자선 대림 제3주일.
- 군인 주일은 용어집 "10월 첫 주일"이지만 2026 매일미사는 10/11(한가위 연휴 회피). **용어집이 최신이 아니므로 연도별 CBCK 발표를 정답으로 한다.** 특별 주일은 P0 엔진에 없다(P1: 연도별 발표 데이터).

### 7-10. 성월
| 월 | 성월 (`DevotionMonth`) |
|---|---|
| 3월 | 성 요셉 (`ST_JOSEPH`) |
| 5월 | 성모 (`MARY`) |
| 6월 | 예수 성심 (`SACRED_HEART`) |
| 9월 | 순교자 (`MARTYRS`) |
| 10월 | 묵주 기도(전교의 달) (`ROSARY`) |
| 11월 | 위령 (`HOLY_SOULS`, 11/1~8 전대사) |
- 성월은 색이 아니라 문구·추천 기도로만 반영한다([03-design-system.md](03-design-system.md) §3-4). `KoreanLiturgicalText.devotionNote(day)`가 문구를 낸다.

### 7-11. 음력 명절
- 설(음력 1/1), 한가위(음력 8/15). 윤달이 아닌 달 기준.
- **개발 시점에 생성한 표를 번들**한다(`data/LunarHolidayTable.kt`, 2020–2050). 앱은 런타임에 음력을 계산하거나 API를 호출하지 않는다.
  - 생성기: `tools/lunar/generate.py` + `korean_lunar_calendar==0.4.0`(MIT — 설치된 패키지 메타데이터 `License-Expression: MIT`로 확인, KASI 기준 표). 실행일 2026-10-03, 재실행 시 바이트 동일.
  - KASI 음양력 API(data.go.kr 15012679) 대조는 `--kasi-key`로 실행한다. **아직 실행하지 않았다**(키 없음). 헤더에 대조 여부가 기록된다.
  - 라이브러리 데이터가 2050년에 끝나므로 표도 2050년까지다. 범위 밖 연도는 기원 미사를 내지 않는다(`LiturgicalCalendar.lunarHolidayYears`).

### 7-12. 공개 API
```kotlin
// core:liturgy — commonMain, UI 의존 없음
enum class LiturgicalSeason { ADVENT, CHRISTMAS, ORDINARY, LENT, TRIDUUM, EASTER }
enum class LiturgicalColor { GREEN, VIOLET, ROSE, WHITE, RED }
enum class LiturgicalRank { TRIDUUM, PRINCIPAL, SOLEMNITY, PROPER_SOLEMNITY, FEAST_OF_THE_LORD, SUNDAY, FEAST,
    PROPER_FEAST, PRIVILEGED_WEEKDAY, MEMORIAL, PROPER_MEMORIAL, OPTIONAL_MEMORIAL, WEEKDAY;
    val level: Int; val isFeastOrHigher: Boolean }                       // level 1..13, 1–8 = 축일 이상
enum class CelebrationGrade { SOLEMNITY, FEAST, MEMORIAL, OPTIONAL_MEMORIAL }
enum class CalendarSource { PROPER_OF_TIME, GENERAL_ROMAN, KOREA }
enum class CelebrationId(val key: String) { CHRISTMAS("nativity_of_the_lord"), /* … 119개 */ }  // key 추가만, romcal id
data class Celebration(val id: CelebrationId, val grade: CelebrationGrade?, val rank: LiturgicalRank,
    val color: LiturgicalColor, val source: CalendarSource, val transferredFrom: LocalDate? = null)
sealed interface TemporalDay { val dayOfWeek: DayOfWeek; val week: Int?
    /* Advent, ChristmasOctave, ChristmasTime, Lent, HolyWeek, EasterOctave, Easter, Ordinary — §7-6 */ }
enum class SundayCycle { A, B, C }; enum class WeekdayCycle { I, II }
enum class DevotionMonth { ST_JOSEPH, MARY, SACRED_HEART, MARTYRS, ROSARY, HOLY_SOULS }
enum class VotiveKind { OPTIONAL_VOTIVE, DEVOTIONAL }
enum class VotiveMassId(val key: String) { SEOLLAL("seollal"), CHUSEOK("chuseok"),
    ANDREW_KIM_TAEGON_DEVOTIONAL("andrew_kim_taegon_devotional") }
data class VotiveMass(val id: VotiveMassId, val kind: VotiveKind, val color: LiturgicalColor)

data class LiturgicalDay(
    val date: LocalDate,
    val season: LiturgicalSeason,
    val color: LiturgicalColor,                        // 그날의 전례색(헤더). == celebration?.color ?: seasonColor
    val seasonColor: LiturgicalColor = color,          // 시기 색(기념일·평일의 테마)
    val rank: LiturgicalRank = LiturgicalRank.WEEKDAY,
    val temporal: TemporalDay? = null,                 // 엔진은 항상 채운다
    val celebration: Celebration? = null,              // 지내는 전례일(없으면 시간 전례의 날)
    val commemorations: List<Celebration> = emptyList(),   // 특전 평일에 기념만 하는 기념일
    val optionalMemorials: List<Celebration> = emptyList(), // P1
    val sundayCycle: SundayCycle? = null,
    val weekdayCycle: WeekdayCycle? = null,
    val devotionMonth: DevotionMonth? = null,
    val votiveMasses: List<VotiveMass> = emptyList(),  // 설·한가위 기원 미사, 7/5 신심 미사
) { val week: Int? get() = temporal?.week }

object LiturgicalCalendar {
    val supportedYears: IntRange      // 1583..4099
    val lunarHolidayYears: IntRange   // 2020..2050 (음력 표 범위)
    fun easter(year: Int): LocalDate
    fun epiphany(year: Int): LocalDate      // 1/2–8 사이 주일
    fun baptism(year: Int): LocalDate       // 주님 세례
    fun ashWednesday(year: Int): LocalDate  // E−46
    fun palmSunday(year: Int): LocalDate    // E−7
    fun goodFriday(year: Int): LocalDate    // E−2
    fun ascension(year: Int): LocalDate     // E+42 (주일)
    fun pentecost(year: Int): LocalDate     // E+49
    fun trinity(year: Int): LocalDate       // E+56
    fun corpusChristi(year: Int): LocalDate // E+63 (한국은 주일)
    fun sacredHeart(year: Int): LocalDate   // E+68
    fun advent1(year: Int): LocalDate       // 대림 제1주일
    fun christTheKing(year: Int): LocalDate // advent1 − 7
    fun holyFamily(year: Int): LocalDate    // 12/26–31 주일, 없으면 12/30
    fun liturgicalYear(date: LocalDate): Int
    fun dayOf(date: LocalDate): LiturgicalDay
    fun daysIn(year: Int): List<LiturgicalDay>                     // 1/1–12/31, 연도 계산 한 번
    fun observedDate(id: CelebrationId, year: Int): LocalDate?     // 이동 반영, 생략이면 null
}

// core.liturgy.ko — 한국어 표기(엔진은 이 패키지를 import하지 않는다)
data class DayTitle(val primary: String, val secondary: String?, val notes: List<String>)
object KoreanLiturgicalText {
    fun season(season: LiturgicalSeason): String          // "연중 시기"
    fun color(color: LiturgicalColor): String             // "녹색"
    fun grade(grade: CelebrationGrade): String            // "대축일"
    fun temporalTitle(temporal: TemporalDay): String      // "연중 제26주간 월요일"
    fun celebrationName(celebration: Celebration, withGrade: Boolean = true): String
    fun votiveName(votive: VotiveMass): String            // "설 기원 미사"
    fun devotionNote(day: LiturgicalDay): String?         // "순교자 성월"
    fun title(day: LiturgicalDay): DayTitle
    fun cycles(day: LiturgicalDay): String                // "가해 · 2해"
    fun accessibilitySummary(day: LiturgicalDay): String  // "연중 시기, 녹색, 연중 제26주간 월요일"
}

// shared — 전례색 → 배지 색(03 §3-1). 구현은 shared/ThemeAccent.kt (매핑 WHITE → Gold). 테마 accent는 항상 Blue(2026-10-11)
fun LiturgicalColor.toOratioAccent(): OratioAccent
```
- 시각·시간대는 받지 않는다(날짜만). 기도일 변환은 호출하는 쪽(§6-2)의 책임이다.
- 모든 연도 함수와 `dayOf(date)`·`daysIn`·`liturgicalYear`·`observedDate`는 `supportedYears` 밖에서 `IllegalArgumentException`을 던진다. 범위를 넓히는 것은 API 변경이므로 테스트도 함께 고친다.
- `LiturgicalDay` 확장 규칙: 새 필드는 **기본값과 함께 덧붙인다**(골격의 3인자 생성자 호출이 그대로 컴파일된다).
- `ROSE`는 열거형에 두되 엔진은 출력하지 않는다.
- 내부 구성(`internal`): `internal/YearAnchors`(연도 기준일, 일수 계산은 epoch day), `internal/YearContext`(연도별 배치·하루 결정), `internal/Precedence`, `data/ProperOfTime`(19)·`GeneralRomanCalendar`(99)·`KoreaProperCalendar`(패치 2)·`LunarHolidayTable`(생성), `ko/KoreanNames`(이름 + 검수 상태). 캐시나 가변 상태는 없다.
- 한국어 이름·형식은 모두 검수 상태(`Draft`/`ResearchCited`/`Compared`)를 가지며, 검수는 [07-liturgical-calendar-review.md](07-liturgical-calendar-review.md)에서 한다.

---

## 8. 테스트 케이스

`./gradlew :core:liturgy:allTests` (jvm·iosSimulatorArm64; android 타깃은 테스트 없음). 검수 문서·출시 게이트 테스트는 jvm에서만 돈다.

### 8-1. 골격 픽스처
**부활절**
| 연도 | 기대값 | 근거 |
|---|---|---|
| 2024 | 03-31 | plan |
| 2025 | 04-20 | plan |
| 2026 | 04-05 | CBCK 일치 |
| 2027 | 03-28 | plan |
| 가장 이른 날짜 | 03-22 (예: 1818, 2285) | 알고리즘 범위 검증(도출) |
| 가장 늦은 날짜 | 04-25 (예: 1943, 2038) | 알고리즘 범위 검증(도출) |

**2026 CBCK 발표값** — '기대' 열의 날짜는 §7-12의 날짜 함수로, '시기'·'색' 열은 `dayOf()`로 검증한다.
| 날짜 | 기대 | 시기 | 색 |
|---|---|---|---|
| 2026-01-04 | 주님 공현 | 성탄 | 백 |
| 2026-01-11 | 주님 세례 | 성탄 | 백 |
| 2026-02-18 | 재의 수요일 | 사순 | 자 |
| 2026-03-29 | 주님 수난 성지 주일 | 사순 | **홍** |
| 2026-04-03 | 성금요일 | 성삼일 | **홍** |
| 2026-04-05 | 부활 대축일 | 부활 | 백 |
| 2026-05-17 | 주님 승천(주일) | 부활 | 백 |
| 2026-05-24 | 성령 강림 | 부활 | **홍** |
| 2026-06-07 | 성체 성혈 대축일(주일) | 연중 | 백 (§8-2) |
| 2026-11-29 | 대림 제1주일 | 대림 | 자 |

**2027**
| 날짜 | 기대 |
|---|---|
| 2027-02-10 | 재의 수요일 |
| 2027-11-28 | 대림 제1주일 |

**시기 판정**
| 날짜 | 기대 |
|---|---|
| 2026-09-28 | 연중 시기, 녹색 |
| 2026-12-13 (대림 제3주일) | 대림, **자색** (장미색 아님) |

- 골격 테스트 이전(P0): `assertDay`는 시기·색만 비교한다. 전 범위 색 sweep은 `seasonColor` 규칙 + 불변식 `color == celebration?.color ?: seasonColor`로 옮겼다. 축일과 겹치는 경계 날짜(12/26 성 스테파노, 11/30 성 안드레아, 성령 강림 다음 날 교회의 어머니)는 시기 색으로 비교하고, 그날 색은 따로 검사한다.

### 8-2. 한국 고유 전례일·주간·주기 (P0 구현, `CbckFixturesTest` 등)
| 날짜 | 기대 | 확인 포인트 | 상태 |
|---|---|---|---|
| 2026-09-20 | 한국 순교자 대축일 [홍], 순위 4 | 주일이어도 대축일, 테마 Red | 통과 |
| 2026-07-05 | 신심 미사 [홍], 대축일 **아님** | 2019 결정 반영: 연중 제14주일 + `votiveMasses` | 통과 |
| 2026-05-29 | 복자 윤지충 바오로와 동료 순교자 기념일 [홍] | `color` 홍, 테마는 Green(§7-5). 바오로 6세(선택)는 P1 | 통과 |
| 2026-12-08 | 한국 교회의 수호자 대축일 | 화요일 → 이동 없음 | 통과 |
| 2024-12-08 → 2024-12-09 | 대축일 다음 날로 이동 | 12/8이 대림 제2주일 | 통과 |
| 2026-02-17 | 설 [백] | 음력 표, 기원 미사 줄, 테마 Green | 통과 |
| 2026-09-25 | 한가위 [백] | 음력 표 | 통과 |
| 2026-05-28 | 연중 제8주간 목요일 | 영원한 대사제 축일 없음 | 통과 |
| 2026-05-31 | 삼위일체 대축일 | E+56, 엘리사벳 방문 축일 생략 | 통과 |
| 2026-06-07 | 성체 성혈 대축일(주일) | E+63 | 통과 |
| 2026-06-12 | 예수 성심 대축일 | E+68 | 통과 |
| 2026-11-22 | 그리스도왕 대축일 | 대림1 −7 | 통과 |
| 2026-12-27 | 성가정 축일 | 팔일 축제 안 주일, 성 요한 사도 생략 | 통과 |
| 2026-10-11 | 군인 주일 | 용어집과 다름 → 연도별 데이터 | **P1로 미룸**(특별 주일 데이터 없음) |
| 2026 주일 | 가해 / 평일 2해 | 독서 주기 | 통과 |
| 2024 주님 탄생 예고 | 04-08로 이동 | 우선순위 | 통과 |

그 밖의 2026 CBCK 대조 대상: 02-22(사순 제1주일, 베드로 사도좌 생략), 02-23·03-07(사순 평일 기념), 04-07·04-11(부활 팔일 축제, 기념일 생략), 05-03(부활 제5주일), 05-25(교회의 어머니), 06-13(성모 성심 vs 성 안토니오), 07-26(주일), 10-18(주일, 성 루카 생략), 11-01·11-02, 01-02(성 바실리오·그레고리오). 지난해: 2022-12-30, 2023-05-29, 2024-04-08, 2025-04-25, 2025-05-29, 2025-11-09, 2025-11-30. 모두 `// [cbck] … not yet compared`.

### 8-3. 공식에서 도출한 경계 케이스 (CBCK 대조 후 확정)
| 케이스 | 기대(도출) |
|---|---|
| 2024 공현 1/7 → 주님 세례 | 2024-01-08(월), 1/9 연중 제1주간 화요일 |
| 2030-12-08(주일, 대림 제2주일) | 12/9로 이동 |
| 2026-09-28 주간 | 연중 제26주간 월요일 |
| 2026 연중 전반부 마지막 | 2026-02-17 = 제6주간 |
| 2026-05-25 | 연중 제8주간(제7주간 생략) |
| 2026-11-29 독서 주기 | 나해 · 1해 |

### 8-4. 정답 데이터 원칙
- 연도별 CBCK 발표(매일미사 일자별 페이지)를 **사람이 대조**해 테스트 케이스로 고정한다. 방법과 대상 목록은 [07-liturgical-calendar-review.md](07-liturgical-calendar-review.md).
- CBCK 정책상 **스크래핑·자동 수집·AI 학습은 하지 않는다**("자동화 도구(AI 학습, 로봇, 매크로, 스파이더, 스크래퍼 등)" 불허). URL은 사람이 열어 보라고 테스트 주석과 docs/07에 둔다.
- 각 케이스에 출처(CBCK 페이지 URL)와 대조한 날짜를 주석으로 남긴다.
  - 주석 형식(`core/liturgy` 테스트): `// [cbck] <축일> — https://missa.cbck.or.kr/DailyMissa/yyyymmdd, not yet compared`. 사람이 그 페이지를 대조하면 `not yet compared`를 `compared YYYY-MM-DD`(대조한 날)로 바꾼다.
  - 다른 태그: `[derived]` 규칙 + 날짜 계산, `[practice]` 로마의 지난 해 처리, `[oracle] LitCal과 일치(2026-10-03 확인)`, `[provisional]` 임시 규칙.
  - 현황(2026-10-03): CBCK 픽스처는 모두 `not yet compared`다(2026·2027 링크 61곳 — 일자 페이지 `DailyMissa/yyyymmdd` 60곳, 연간 전례력 `Liturgy/2026` 1곳). 리서치 ③이 CBCK 발표와 일치한다고 보고했을 뿐, 사람이 매일미사 일자별 페이지와 대조한 케이스는 아직 없다.
- 보편 전례력은 romcal·LitCal을 테스트 오라클로 쓰되, 한국 고유 규칙(공현·승천·성체 성혈 주일 이동, 9/20, 12/8, 7/5, 5/29, 설·한가위)은 CBCK만 정답으로 한다.
- 용어집이 최신이 아니므로 특별 주일 등은 연도별 발표를 우선한다.
- 지도 신부 감수 결과(시기 경계 단순화, 성토요일 색, 4일 주기 순서 등)는 확정되면 테스트에 반영한다.

### 8-5. P0 경계 사례 (`PrecedenceTest`)
| # | 날짜 | 기대 | 근거 |
|---|---|---|---|
| A1 | 2024-03-25 (성주간 월) | 주님 탄생 예고 → 04-08 | UNLY 60, LitCal 일치 |
| A2 | 2027·2032-03-25 (성목요일) | → 04-05 | 〃 |
| A3 | 2029·2040-03-25 (성지 주일) | → 04-09 | 〃 |
| A4 | 2035-03-25 (부활), 2008-03-25 (부활 화) | → 2035-04-02, 2008-03-31 | 〃, 2008 관행 |
| A5 | 2057-03-25 (사순 제3주일) | → 03-26 | UNLY 5 |
| J1 | 2023·2028·2034-03-19 (사순 주일) | 성 요셉 → 03-20 | UNLY 5, LitCal 일치 |
| J2 | 2008-03-19 (성주간 수), 2035 (성주간 월), 2062 (성지 주일) | → 03-15, 03-17, 03-18 | 2008 관행, LitCal 일치 |
| I1 | 2024·2030·2041-12-08 (대림 제2주일) | → 12-09, 12/8은 순위 2·전례일 없음 | UNLY 5 |
| S1 | 2022·2033-06-24 | 예수 성심, 세례자 요한 → 06-23 | CDW 2022, LitCal 일치 |
| S2 | 2057·2068 | 세례자 요한 → 06-23, 베드로 바오로 → 06-28 | 임시(LitCal: 미정·6/30) |
| L1 | 2025·2031-02-02, 2028·2034-08-06, 2025·2031-09-14, 2025·2031-11-09 | 주님 축일이 연중 주일 대체, 테마는 축일 색 | UNLY 59 |
| L2 | 2026-11-01, 2026-09-20, 2027-08-15, 2025-06-29, 2029-06-24, 2025-11-02 | 대축일·위령의 날이 주일 대체 | 〃 |
| F1 | 2026-02-22, 05-03, 10-18, 2025-11-30, 2026-12-27, 2025-12-28, 2027-12-26 | 주일·성가정과 겹친 축일 생략 | 〃 |
| F2 | 2025·2038-04-25 | 성 마르코 생략(팔일 축제) | 〃 |
| F3 | 2027-02-22 | 사순 평일의 축일 유지, 테마 Gold | 〃 |
| M1 | 2026-02-23, 03-07 (+ 2023-02-23, 2025-03-07 재의 수요일 다음 목–토) | 기념만(commemorations), 자색 | UNLY 16b. LitCal은 목–토에 기념일 유지 |
| M2 | 2027-02-10, 2026-04-07·04-11, 2033-04-11, 2026-07-26, 2022·2028-01-02 | 기념일 생략, 기념도 없음 | UNLY 59 |
| M3 | 2026-01-02 | 성 바실리오·그레고리오 유지(성탄 평일 13) | 〃 |
| M4 | 2026-06-13, 2025-06-28, 2027-06-05, 2028-06-05 | 시간 전례 성모 기념일 우선 | 임시(T1/T2) |
| M5 | 2023·2034-05-29 | 교회의 어머니, 5/29 생략 | 순위 10 > 11 |
| M6 | 2028-06-24, 2030-06-29, 2038-07-03, 2035-05-14, 2021-06-11 | 낮은 쪽 생략 | UNLY 59 |
| K1 | 2025-05-29 (부활 제6주간 목) | 5/29 유지, 홍, 테마 Gold | 한국 승천은 주일 |
| K2 | 2033-05-29 (승천), 2039-05-29 (성령 강림) | 5/29 생략 | |
| C1 | 2022·2033·2039 (성탄이 주일) | 성가정 12/30 | 도출 |
| T1 | 2026-05-31 | 삼위일체, 엘리사벳 방문 생략 | |
| V1 | 2023-01-22 (주일), 2023-09-29 (대천사 축일), 2032-02-11 (재의 수요일) | 설·한가위 기원 미사 제시, 제시, 제외 | 임시 |
| V2 | 2026·2037-07-05 (주일) | 주일 + 신심 미사, 대축일 아님 | 2019 결정 |

### 8-6. 불변식·골든·오라클·게이트
- **전 범위(1583–4099) 한 번의 sweep**(`CalendarSweepTest`, 연도마다 `daysIn` 한 번): 시기 순서·길이, 시기 색, 성삼일 색, 장미색 없음, `color` 불변식, 주간 범위(대림 1–4, 사순 0–5, 부활 2–8, 연중 1–34)와 주일에만 바뀜, 대림 전 주일 = 제34주일, 독서 주기, 기념은 9단계 날에만, 선택 기념일 없음(P0), 시간 전례 전례일은 해마다 한 번, 고정 대축일 9개는 해마다 정확히 한 번·그해 안·15일 이내 이동.
- **1900–2200 매일** `dayOf(d) == daysIn(y)[i]`.
- **충돌 골든**(`CollisionGoldenTest`): 2000–2100의 대축일 이동, 평범한 주일이 아닌 것에 밀린 축일·대축일, 다른 전례일에 밀린 기념일 425건 + 2020–2050 설·한가위가 주일·축일 이상과 겹친 18건(2032 설 = 재의 수요일 → 제외).
- **키 스냅샷**(`CelebrationKeysTest`): `CelebrationId.key`·`VotiveMassId.key`는 추가만 된다.
- **카탈로그**(`CatalogIntegrityTest`): id마다 행 하나, 행 수(시간 전례 19, 보편 대축일 7·위령 1·축일 24·의무 기념일 67, 한국 패치 2), 2/29 없음, 순위 유도, GIRM 346 색.
- **오라클**(2026-10-03, 개발 시점에만): romcal 3.0.0-dev.140 — 보편 고정 99행 날짜·등급·색 일치. LitCal 5.7(주일 이동 설정, 25개 연도 9,131일) — 날마다 그날 지내는 전례일(LitCal은 등급 3 이상 최고 행, 엔진은 `celebration`)을 비교해 42일이 다르다(같은 날 먼저 받은 응답으로는 44일): 한국 고유 22, 성모 성심 겹침 7(LitCal은 둘 다 선택), 재의 수요일 다음 목–토 기념일 8(LitCal 유지), 2057·2068 이동 4(먼저 받은 응답 6), 2008 교회의 어머니 1. 색 차이는 예수 성심(LitCal 홍, 엔진 백 — 엔진이 맞다), 성토요일(LitCal 부활 성야 백, 엔진 임시 자), 9/20(LitCal 백). 마리아 막달레나는 LitCal에 아직 기념일. 상세는 [07](07-liturgical-calendar-review.md) A-5.
- **검수 문서**(`ReviewDocTest`, jvm): docs/07 생성 구간이 카탈로그·한국어 이름과 같은지. 갱신 `-Poratio.updateReviewDoc=true`. 엔진 파일이 `ko`를 import하지 않는지도 검사.
- **출시 게이트**(`ReleaseGateTest`, jvm): `./gradlew :core:liturgy:jvmTest -Poratio.releaseGate=true` — 미검수 한국어 문자열(현재 171개)이나 2026·2027 CBCK 링크(`DailyMissa/…`·`Liturgy/…` 둘 다)에 `not yet compared`가 남은 줄(현재 61곳)이 있으면 실패. 기본 실행에서는 건너뛰고, 링크 형식 판정만 늘 검사한다.
- **성능**: iOS 시뮬레이터 테스트 약 10초(sweep 메시지는 실패할 때만 만든다).

---

## 9. 기도 구조 데이터

### 9-1. 묵주기도 요일별 신비 (Rosarium Virginis Mariae 38항, 권장)
| 요일 | 신비 |
|---|---|
| 월·토 | 환희 |
| 화·금 | 고통 |
| 수·주일 | 영광 |
| 목 | 빛 |
- 사용자가 다른 신비를 고를 수 있다. 신비 제목(20개)은 CBCK 승인 대상으로 보고 승인 전에는 신비 이름(환희·빛·고통·영광)만 표시한다.

**F2 구현 (shared `feature/rosary/`, core:data `rosary/`)**
| 항목 | 내용 |
|---|---|
| 요일 규칙 | `RosaryMystery.forWeekday(day)`(core:data). F2 기본 신비는 **기도일**의 요일(00:00–02:59는 전날 요일) |
| 순서 콘텐츠 | `RosaryOrderJson.kt`의 JSON 문자열(§6-1 스키마, `category: "rosary-order"`, 문서 `placeholder`, 기도 8개 `pending`·`blocks: []`, `reviewStatus: draft`). 알 묶음 `cross`·`large`·`small`·`end`와 앞 알에 붙는 `none`, `repeat`, `decades: 5`. 파서(`parseRosaryOrder`)는 승인 안 된 본문, 모르는 기도 id, `repeat < 1`, 단 수 ≠ 5, 앞 알 없는 `none`을 거부한다. 승인된 본문이 오면 `composeResources/files`로 옮긴다. 신비 제목은 콘텐츠에 없다 |
| 탭 모델 | 한 탭 = 한 알, 61탭: 구역 0 시작(십자가·큰 알·작은 알 3) · 1–5 단(큰 알 + 작은 알 10) · 6 마침(알 없음). medium은 단계 15·26·37·48·59를 누를 때(16·27·38·49·60번째 탭), success는 61번째 |
| 저장 | DataStore Preferences 파일 `oratio_rosary.preferences_pb`(설정 파일 옆, 따로 둔 파일 — 탭마다 쓰고, 손상되면 묵주 진행만 초기화). 키 `rosary_mystery`(저장 id) · `rosary_section` · `rosary_bead` · `rosary_prayer_day`(ISO) · `rosary_haptics`(없으면 켬). 네 진행 값이 모두 있고 올바를 때만 진행 중. 구역·알은 번들 순서로 보정해 읽는다. `RosaryRepository`: `progress`·`preferences` Flow, `save`(한 번의 edit), `redate(day)`(날짜만), `clear`, `setHapticsEnabled`. Room은 쓰지 않는다 |
| 쓰기 순서 | 기도 화면 ViewModel의 한 줄 큐(공정한 Mutex + NonCancellable): 탭·되돌리기마다 저장, 화면을 바로 닫아도 끝까지. 완료 = `setCompleted(세션 기도일, ROSARY, true)` → `clear()` 순(사이에 앱이 죽으면 마침에서 다시 열리고 기록은 upsert) |
| 기록일 | 시작·이어서 바치기·기도 화면 다시 만들기 때의 기도일(docs/02 §8-3 기도일 규칙). 화면을 연 채 03:00을 넘기면 그대로 |
| 진입점 | `RosaryKey(mystery)` = 시작·이어하기 화면. `mystery` = 미리 고를 신비, null = 그 기도일의 신비(RVM 38). 진행 중인 묵주기도는 언제나 먼저 보인다(이어서 바칠 카드), 다른 신비로 시작하면 화면 안 확인 뒤 바꾼다. `RosaryPrayingKey` = 기도 화면(인자 없음, 저장소에서 읽음, 하단 탭 없음) |
| F5 연결점 (읽기만, F2는 예약하지 않음) | `PrayerRecordRepository.completedOn(prayerDay)`에 ROSARY → 그날 묵주기도 알림 취소. `RosaryRepository.progress` → "이어서 바쳐 볼까요? 고통의 신비 · 2단 4번째 알 차례예요"(`resumeLabel`). `RosaryMystery.forWeekday` → "오늘은 고통의 신비를 바치는 날이에요". 딥 링크 대상 `RosaryKey()` |

### 9-2. 54일 기도 구조
| 항목 | 내용 |
|---|---|
| 하루 | 묵주기도 5단 |
| 구간 | 27일 청원 + 27일 감사 |
| 기원 | 1884 나폴리 포르투나 아그렐리 |
| 원형 신비 주기 | 환희 → 고통 → 영광 3일 주기 (27 = 3×9) |
| 4일 주기 | 빛의 신비를 넣은 4일 주기가 국내 통용되나 공식 규정 없음(미확인) → 시작할 때 고르는 옵션 |
| 묵상문 | 「묵주기도로 드리는 9일기도」(아베마리아 출판사) 등 제3자 권리 → 싣지 않는다 |

계산 (F3, `core:data` `novena/NovenaSchedule` — 날짜·신비 계산은 이 한 곳)
```
dayDate(n)  = startDate + (n − 1)일          // n = 1..54 (9일기도 1..9)
phase(n)    = n ≤ 27 ? 청원 : 감사            // 9일기도는 구간 없음 (임시 P5)
mystery(n)  = cycle[(n − 1) % cycle.size]   // 3일 [환희, 고통, 영광] 기본 · 4일 [환희, 빛, 고통, 영광] (임시 P1–P3)
```
- 4일 주기에서는 27이 4로 나누어떨어지지 않아 28일차(감사 시작)가 주기 중간에 온다 → **임시 규칙 P2: 끊지 않고 이어 간다**(28일째 = 영광, 54일째 = 빛). 감사 구간에서 다시 시작하는 대안은 `mysteryOf` 한 줄로 바꿀 수 있다. 감수로 정한다.
- 신비와 구간은 날짜가 아니라 **일차**로 정해진다 → 이어 가기로 날짜가 바뀌어도 순서는 그대로다.
- 이어 가기(shift): "fromDay일째가 newDate에 온다". 일차 n의 날짜 = n 이하인 fromDay를 가진 가장 늦은(seq가 큰) shift의 newDate + (n − fromDay)일, 없으면 시작일 + (n − 1)일. 기록은 일차에 붙어 있어 날짜가 바뀌어도 사라지지 않는다.
- 기록이 없는 날 안내: 그 기도일 전에 예정된 마지막 날부터 거꾸로, 기록도 가져옴도 아닌 날이 이어진 구간만 묻는다(보충하기로 답한 날은 다시 묻지 않음). 이어 가기 = 그 구간 첫날을 오늘로 옮김(종료일이 그만큼 뒤로). 오늘을 먼저 체크했으면 그 기록이 첫날로 옮겨진다.
- 가져오기: 시작한 날(월·일) 또는 오늘 일차로 시작일을 정하고, 앞의 날들은 '가져옴'(`imported_through`).
- 동시 진행 상한 4개: iOS 대기 알림 64 ≥ 4개 × 12일 + 삼종기도 3 + 묵주기도 7 + 여유 4(예약 수는 F5 소유 임시값, `NovenaLimits`).
- 검증: 손으로 계산한 픽스처(07-03 → 07-29·07-30·08-25, 월·연 경계, 2028-02-29), java.time 오라클(2020–2035 모든 시작일, 무작위 이어 가기 1만 건), 시드 고정 무작위 이력 불변식(`NovenaInvariantsTest`).

### 9-3. 레지오 마리애 뗏세라 순서 (P1 레지오 모드)
Concilium 영문판 기준 구조, 한국어는 통용 명칭. **한국어판 권리자 미확인 → 기도문 문구(첫 구절 포함)는 싣지 않고 이름만 쓴다.**

| 부분 | 순서 |
|---|---|
| ① 시작 기도 | 성호경 → 성령 송가 → 계응 → 기도 → 시작 계응(시편 51,17 — 일반 지식, 감수 대상) → 영광송 → 묵주 기도 5단 + 성모 찬송 → 계응과 기도 → 호칭(예수 성심, 성모 성심, 성 요셉, 성 요한 사도, 성 루도비코 마리아 몽포르) → 성호경 |
| ② 까떼나 (주회 중간) | 후렴(아가 6,10 — 일반 지식, 감수 대상) → 마니피캇 → 영광송 → 후렴 → 원죄 없으신 잉태 계응 → 중개자 기도 |
| ③ 마침 기도 | 성호경 → 성모님의 보호를 청하는 기도(Sub tuum praesidium — 라틴어 명칭은 일반 지식, 리서치 미수록, 감수 대상) → 호칭(모든 은총의 중재자 또는 쁘레시디움 명칭, 세 대천사, 천사들, 세례자 요한, 베드로·바오로) → 레지오 기도 → 떠난 단원을 위한 기도 → 성호경 |

---

## 10. CMP iOS 함정과 대응 (2025–2026)
| 영역 | 내용 | 대응 |
|---|---|---|
| 한글 줄바꿈 | CMP-10864(2026-09-27 등록, 미해결): iOS에서 한글이 음절 단위로 줄바꿈. SkParagraph가 locale을 받지 않고 Android 외 플랫폼에는 WordBreak 옵션 없음. UIKit에는 hangulWordPriority(iOS 14+) | U+2060 삽입 유틸 스파이크(03 §4-4). 실패 시 UIKitView 네이티브 텍스트(스크롤 interop CMP-10398) |
| 한글 IME | CMP-7667/7670 자모 분리(1.8.0 수정), CMP-10455 marked text 중 Dialog/BottomSheet 크래시(2026-07 수정), CMP-10746 iOS 26.6 입력 세션 재시작(2026-09 수정, 포함 버전 미확인) | 실기기 BottomSheet/Dialog 한글 입력 회귀 테스트, `usingNativeTextInput(true)`(실험적) 검토 |
| CJK 선택 | CMP-10584 길게 누르면 1글자만 선택, CMP-10706(미해결) | CBCK 허락 전에는 기도문 복사·텍스트 선택을 제공하지 않는다(05 §4·§9-4). 허락되면 선택 대신 "전체 복사" 버튼(`licenseStatus = approved` + `copyAllowed`, §6-1) |
| 폰트 | CMP-8542 iOS FontFamily.Default에서 W500/W300 무시(미해결), CMP-10193 iOS '볼드체 텍스트' CJK 미적용(1.13.0-alpha01 수정), CMP-10337 localeList가 CJK 글리프 선택 미반영(미해결) | 한글 폰트 번들, 필요한 굵기 포함 |
| VoiceOver | CMP-9333 다이얼로그 후 포커스 점프, CMP-10207 TextField 미낭독, CMP-10735 LazyList 과다 안내, CMP-10834 토글 off 미안내, CMP-9822 TabRow semantics 누락(모두 미해결) | VoiceOver 수동 QA 필수(03 §7-2) |
| Dynamic Type | 1.5.0부터 fontScale 지원, 1.13.0-alpha01 개선(#3306) | 최대 글자 크기 레이아웃 검증 |
| 스크롤 | CMP-8152 iOS FPS drop(미해결) | 구형 기기 프로파일링 |
| 바이너리 크기 | Skia 번들. 2023 보고 70→86MB(#3632), 2024 보고 빈 CMP 앱 50.8MB vs 비-CMP 1.7MB(#4855), 최신 미확인 | 실제 다운로드 크기 측정 |
| 빌드 | AGP 9.4 호환표 밖, Material3 alpha만, multiplatform-settings 장기 무릴리스, 2027-04 Xcode 27 필수 | 버전 고정, 업그레이드 계획 |

---

## 11. 골격 검증
| 항목 | 방법 | 기준 |
|---|---|---|
| 단위 테스트 | `./gradlew :core:liturgy:allTests :core:designsystem:allTests :shared:allTests` | §8-1 픽스처, 대비 4.5:1, 줄바꿈 유틸 모두 통과 |
| Android 빌드·실행 | `./gradlew :androidApp:assembleDebug` → `Pixel_3a_API_33_arm64-v8a`에 설치·실행 → `adb exec-out screencap` | 카탈로그가 뜨고 스크린샷 확보 |
| iOS 빌드·실행 | `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -destination 'platform=iOS Simulator,name=iPhone 16,OS=18.5' build` (OS를 빼면 `OS:latest`로 해석되어, iPhone 16이 18.5 런타임에만 있는 개발 머신에서는 실패. `generic/platform=iOS Simulator`도 가능) → `xcrun simctl install/launch` → `xcrun simctl io booted screenshot` | 카탈로그가 뜨고 스크린샷 확보. Xcode 26.6 + Kotlin 2.4.20 조합의 경고는 기록 |
| 한글 줄바꿈 (핵심) | iOS·Android에서 보정 전/후를 배율 100%·200%로 비교 | 보정 후 어절 단위로 줄바꿈, 200%에서도 넘침 없음 |
| 폰트 | 명조·고딕 굵기별 렌더링 | iOS에서도 굵기 차이가 보임(CMP-8542 회피 확인) |
| 테마 | 전례색 5종 × 라이트/다크 | 모든 조합이 토큰대로 전환되고 텍스트 라벨이 함께 표시됨 |
| 접근성 | iOS Accessibility Inspector, Android TalkBack | 색 견본의 라벨이 읽히고 포커스 순서가 정상 |
| 앱 크기 | debug APK, iOS .app 크기 | 수치를 기록해 폰트 서브셋 필요 여부를 판단(빈 CMP 앱 약 50MB라는 보고가 있음) |

완료 기준: 표를 모두 통과하고, 두 플랫폼 스크린샷을 사용자에게 보여 확인받는다.

---

## 12. 패키지명
| 항목 | 값 |
|---|---|
| Android applicationId | `com.soo.oratio` |
| iOS bundle id | `com.soo.oratio` |
| Kotlin 루트 패키지 | `com.soo.oratio` |
| 모듈 namespace | 앱 모듈과 달라야 한다(AGP 9 KMP 라이브러리 제약). 권장: `com.soo.oratio.shared`, `.designsystem`, `.liturgy` |
| App Group (P1 위젯) | 권장: `group.com.soo.oratio` |

---

## 13. 참고 출처 (리서치 ③)
툴체인
- https://kotlinlang.org/docs/releases.html
- https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html
- https://github.com/JetBrains/compose-multiplatform/releases
- https://kotlinlang.org/docs/multiplatform/whats-new-compose-112.html
- https://kotlinlang.org/docs/multiplatform/whats-new-compose-111.html
- https://kotlinlang.org/docs/multiplatform/whats-new-compose-110.html
- https://kotlinlang.org/docs/multiplatform/whats-new-compose-190.html
- https://developer.android.com/build/releases/agp-9-0-0-release-notes
- https://developer.android.com/build/releases/gradle-plugin
- https://kotlinlang.org/docs/multiplatform/multiplatform-project-agp-9-migration.html
- https://blog.jetbrains.com/kotlin/2026/05/new-kmp-default-structure/
- https://developer.apple.com/news/upcoming-requirements/
- https://developer.apple.com/news/?id=k1mtkt1k
- https://support.google.com/googleplay/android-developer/answer/11926878

라이브러리
- https://kotlinlang.org/docs/multiplatform/compose-navigation-3.html
- https://developer.android.com/jetpack/androidx/releases/navigation3
- https://developer.android.com/jetpack/androidx/releases/room
- https://developer.android.com/kotlin/multiplatform/datastore
- https://developer.android.com/jetpack/androidx/releases/glance
- https://github.com/InsertKoinIO/koin/releases
- https://github.com/ZacSweers/metro/releases
- https://github.com/Tweener/alarmee
- https://github.com/mirzemehdi/KMPNotifier
- https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-usage.html

플랫폼
- https://developer.android.com/about/versions/14/changes/schedule-exact-alarms
- https://developer.android.com/training/notify-user/channels
- https://developer.apple.com/forums/thread/811171
- https://developer.apple.com/documentation/widgetkit/keeping-a-widget-up-to-date
- https://developer.apple.com/documentation/AlarmKit
- https://github.com/vaazh-studios/widgetbridge

CMP 함정
- https://youtrack.jetbrains.com/issue/CMP-10864
- https://youtrack.jetbrains.com/issue/CMP-7670
- https://youtrack.jetbrains.com/issue/CMP-8542
- https://kotlinlang.org/docs/multiplatform/compose-ios-accessibility.html
- https://github.com/JetBrains/compose-multiplatform/issues/3632

전례력
- https://www.liturgyoffice.org.uk/Calendar/Info/GNLY.pdf
- https://missa.cbck.or.kr/LiturgyInfo
- https://missa.cbck.or.kr/Liturgy/2026
- https://missa.cbck.or.kr/DailyMissa/20260920
- https://missa.cbck.or.kr/DailyMissa/20260705
- https://missa.cbck.or.kr/DailyMissa/20260529
- https://missa.cbck.or.kr/DailyMissa/20261011
- https://cbck.or.kr/Glossary/Supplement/1
- https://github.com/romcal/romcal
- https://github.com/Liturgical-Calendar/LiturgicalCalendarAPI
- https://www.data.go.kr/data/15012679/openapi.do
- https://legionofmary.ie/images/uploads/files/Legion_of_Mary_Tessera_EN.pdf
- https://www.catholictimes.org/article/20240929500019
