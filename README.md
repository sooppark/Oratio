# Oratio

한국 천주교 신자를 위한 기도 앱 POC입니다. "오늘의 전례 안에서, 혼자 그리고 함께 바치는 기도"를 목표로 하며,
Kotlin Multiplatform + Compose Multiplatform 공유 UI로 Android와 iOS를 함께 만듭니다.

> 현재 단계: **P0 앱 기반**(골격 위에 저장소·오늘 계산·테마 설정·시스템 바·공식 링크). 앱을 켜면 저장된 설정과 오늘의 전례색으로 **디자인 카탈로그**(검증용 하네스, 제품 화면 아님)가 뜹니다. 4탭 쉘과 '나' 화면은 다음 단계입니다.
> 기도문·성경·매일미사 등 CBCK 저작권 본문은 승인 전까지 저장소에 넣지 않습니다. 화면의 예문은 모두 직접 쓴 자리표시 문장입니다.

## 모듈 구조

| 모듈 | 종류 | 들어 있는 것 |
|---|---|---|
| `androidApp/` | `com.android.application` | `OratioApplication`(앱 그래프를 프로세스당 하나 보유), `MainActivity` — 투명 시스템 바로 edge-to-edge를 켜고 `App(graph)`만 호스팅. `<queries>`에 매일미사·가톨릭성경 패키지 |
| `iosApp/` | Xcode 프로젝트 (Gradle 모듈 아님) | SwiftUI 진입점 → `MainViewControllerKt.MainViewController()`(안에서 `App(iosAppGraph)`). 공유 스킴 `iosApp` |
| `shared/` | KMP 라이브러리 + Compose | `App(graph)`(설정 → 오늘 → `resolveTheme` → `OratioTheme`·`SystemBarsEffect` → 지금은 `DesignCatalog`), `app/`(직접 작성한 `AppGraph`, 디버그 전용 `DebugControls` 시계 프리셋, `resolveTheme`, `SystemBarsEffect`), `platform/`(매일미사·성경 공식 앱/웹 바로가기 `launchPlan`), `ThemeAccent.kt`, iOS 프레임워크 `Shared`(static) |
| `core/designsystem/` | KMP 라이브러리 + Compose (Material 미사용) | 색 토큰(라이트·다크·고대비, accent 5종)·대비 계산, `OratioTheme`, 타이포·간격·모양·모션, `OratioText`·`KoreanLineBreak`(한국어 어절 줄바꿈, U+2060), 번들 폰트(Noto Serif KR 2종·Pretendard 3종)와 OFL 원문, `DesignCatalog`. 폰트 상세는 [`core/designsystem/FONTS.md`](core/designsystem/FONTS.md) |
| `core/liturgy/` | KMP 라이브러리 (순수 Kotlin, UI 의존 없음) | `LiturgicalCalendar` — 부활절·이동 축일·전례 시기·전례색(한국 규칙, 1583–4099년). 시계를 읽지 않는다. JVM 타깃으로 빠른 테스트 |
| `core/data/` | KMP 라이브러리 (Compose 없음, JVM 타깃 포함) | 설정 `SettingsRepository`(DataStore Preferences), 기도 기록 `PrayerRecordRepository`(Room 3 + 번들 SQLite, 스키마 `core/data/schemas/`), 기도일 `PrayerDay`, 오늘 `TodayProvider`(자정·03:00 경계에 갱신), 플랫폼별 `createDataComponents()`. Room·DataStore 타입은 internal |
| `scripts/test-counts.sh` | 스크립트 | 모듈·타깃별 테스트 수 집계, 누락·0개·실패면 종료 코드 1 |

의존 방향: `androidApp → shared`, `shared → core:designsystem`, `shared → core:liturgy`, `shared → core:data`.
세 core 모듈은 서로 모릅니다. 전례색 → accent 매핑(`toOratioAccent`, 백색은 Gold)과 고정 색 → accent 매핑은 `shared`가 맡습니다.
자세한 구조와 이유는 [`docs/04-architecture.md`](docs/04-architecture.md) §2–§6.

## 툴체인

| 항목 | 버전 |
|---|---|
| Kotlin | 2.4.20 |
| Compose Multiplatform | 1.12.1 |
| Android Gradle Plugin | 9.3.1 (`com.android.kotlin.multiplatform.library` + `kotlin { android { } }`) |
| Gradle (wrapper) | 9.5.1 |
| kotlinx-datetime | 0.8.0 |
| kotlinx-coroutines | 1.11.0 |
| Room 3 (`androidx.room3`) + KSP | 3.0.3 + 2.3.12 (sqlite-bundled 2.7.1) |
| DataStore Preferences | 1.2.1 |
| Lifecycle (JetBrains) | 2.11.0 |
| JDK | 17 |
| Android | compileSdk 37 · targetSdk 36 · minSdk 26 |
| iOS | 최소 16.0 · Xcode 26.x |

모든 버전은 `gradle/libs.versions.toml`에 있습니다.

## 준비물

- JDK 17 (`JAVA_HOME` 또는 PATH의 `java`가 17이어야 합니다)
- Android SDK — 프로젝트 루트에 `local.properties`를 만들고 경로를 적습니다(커밋 금지).
  ```properties
  sdk.dir=/Users/<you>/Library/Android/sdk
  ```
  Android SDK Platform 37이 없으면 첫 빌드 때 AGP가 자동으로 설치합니다(SDK 라이선스 동의 필요).
- iOS 빌드: macOS + Xcode 26.x, iOS 시뮬레이터 런타임

## 카탈로그 실행 — Android

```bash
./gradlew :androidApp:assembleDebug        # APK: androidApp/build/outputs/apk/debug/androidApp-debug.apk
./gradlew :androidApp:installDebug         # 연결된 기기/에뮬레이터에 설치
adb shell am start -n io.github.sooppark.oratio/.MainActivity
```

Android Studio에서는 `androidApp` 실행 구성을 선택해 실행합니다.

## 카탈로그 실행 — iOS

Xcode에서 `iosApp/iosApp.xcodeproj`를 열고 `iosApp` 스킴을 실행합니다.
빌드 단계의 Run Script가 `./gradlew :shared:embedAndSignAppleFrameworkForXcode`를 호출해 Kotlin 프레임워크를 만듭니다.

명령줄:

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'platform=iOS Simulator,name=iPhone 16,OS=18.5' \
  -derivedDataPath build/ios-derived-data build

xcrun simctl boot "iPhone 16"   # 사용할 시뮬레이터. 이미 부팅되어 있으면 생략
xcrun simctl install booted build/ios-derived-data/Build/Products/Debug-iphonesimulator/Oratio.app
xcrun simctl launch booted io.github.sooppark.oratio
```

- `-destination`은 OS까지 적습니다. OS를 빼면 `OS:latest`(Xcode SDK 버전)로 해석되어, 그 런타임에 같은 이름의 기기가 없으면 실패합니다.
  기기와 무관하게 빌드만 하려면 `-destination 'generic/platform=iOS Simulator'`.
- Xcode SDK와 같은 버전의 iOS 플랫폼(시뮬레이터 런타임)이 설치되어 있어야 빌드됩니다.
  `iOS 26.x is not installed` 오류가 나면 `xcodebuild -downloadPlatform iOS`로 설치합니다.
- 실기기에 설치하려면 `iosApp/Configuration/Config.xcconfig`의 `TEAM_ID`에 Apple 개발자 팀 ID를 넣습니다.

## 카탈로그에서 볼 수 있는 것

- 전례색 accent 5종(텍스트 라벨 포함) — 처음에는 오늘 날짜의 전례색이 선택되어 있습니다.
- 다크(밤 기도)·고대비·줄바꿈 보정 토글, 기도문 배율 90–200%(10% 단위)
- neutral·accent 토큰과 측정 대비, 타이포그래피 견본과 굵기 확인, 줄바꿈 보정 전/후 비교, 간격·모양, 폰트 라이선스

알아 둘 점:
- 시스템 바 아이콘 색은 **앱 테마 설정**(기본: 시스템 따라가기)을 따릅니다. 설정을 바꾸는 '나' 화면은 다음 단계라 지금은 시스템 설정과 같습니다.
  카탈로그 안의 다크 토글은 카탈로그 자체 상태라 시스템 바에 전달되지 않습니다(`docs/06` §3-9). iOS 상태 표시줄은 카탈로그 안 다크 토글에도 따라 바뀌는 것을 골격 단계에서 확인했습니다.
- 시스템 다크 설정을 바꾸면 카탈로그가 그 테마로 시작합니다. 남는 상태는 플랫폼마다 다릅니다(`docs/06` §3-9).
  - Android: 처음 바꾸는 설정이면 accent·배율·토글·스크롤이 처음 값으로 시작하고, 앞서 쓰던 설정으로 돌아오면 그 설정에서 쓰던 상태가 되살아납니다.
    카탈로그 안 다크 토글도 되살아나므로, 시스템 라이트에서 켜 둔 토글은 라이트로 돌아오면 다시 켜져 있습니다.
  - iOS: 바꿀 때마다 처음 값으로 시작합니다.
- 오늘 날짜는 앱을 켠 채로도 자정·기도일 경계(03:00)에 바뀌고, 시간대·시계 변경은 1분 안에, 앱으로 돌아오면 바로 반영됩니다. 날짜가 바뀌어 전례색이 달라지면 카탈로그의 accent 선택도 그날의 색으로 돌아갑니다.
- 디버그 빌드에는 시계 프리셋(`DebugControls`)이 있습니다. 화면에서 고르는 메뉴는 다음 단계('나' → 개발자)에서 붙습니다.

## 테스트

```bash
# 전부, 정직하게: 이전 결과와 빌드 캐시 없이 돌린 뒤 XML로 수를 센다
rm -rf */build/test-results core/*/build/test-results
./gradlew allTests --no-build-cache        # JVM/Android host + iOS 시뮬레이터
scripts/test-counts.sh                     # 모듈·타깃별 표. 누락·0개·실패면 종료 코드 1

./gradlew :core:liturgy:jvmTest                    # 전례력 엔진 — JVM에서 빠르게
./gradlew :core:designsystem:testAndroidHostTest   # 디자인 시스템 — JVM(Android host)
./gradlew :core:data:jvmTest                       # 설정·기도 기록·기도일·TodayProvider — JVM(번들 SQLite)
./gradlew :shared:testAndroidHostTest              # 테마 결정·바로가기 순서·앱 그래프 — JVM(Android host)
```

예상 테스트 수(2026-10-03, `scripts/test-counts.sh`로 확인):

| 모듈 | 타깃 | 테스트 |
|---|---|---|
| core/liturgy | jvmTest · iosSimulatorArm64Test | 37 · 37 |
| core/designsystem | testAndroidHostTest · iosSimulatorArm64Test | 59 · 59 |
| core/data | jvmTest · iosSimulatorArm64Test | 38 · 38 |
| shared | testAndroidHostTest · iosSimulatorArm64Test | 18 · 18 |
| 합계 | | 304 |

- `BUILD SUCCESSFUL`만 보지 말고 결과 XML의 테스트 수를 확인합니다. 테스트 소스가 없으면 `NO-SOURCE`로도 통과하고, Gradle의 `failOnNoDiscoveredTests`는 iOS 네이티브 테스트를 다루지 않습니다.
  정확한 수까지 확인하려면 `scripts/test-counts.sh core/data:jvmTest=38 shared:testAndroidHostTest=18`처럼 `=N`을 붙입니다.
- core:data는 Android host 테스트 대신 `jvm()` 타깃으로 테스트합니다(번들 SQLite 네이티브 라이브러리가 Android host 테스트에서는 로드되지 않음).
- iOS 시뮬레이터 테스트(`iosSimulatorArm64Test`)는 시뮬레이터를 자동으로 부팅하므로 시간이 더 걸립니다.

## 문서

- [`docs/06-skeleton-verification.md`](docs/06-skeleton-verification.md) — 골격 검증 기록: 실행한 명령, 테스트 수, 앱 크기, 스크린샷, 알려진 경고, 남은 문제
- `docs/01`~`05`(리서치·제품·디자인 시스템·아키텍처·CBCK 신청서 초안)와 `docs/README.md`(문서 목차)는 PR #1로 main에 병합됐습니다.
- 진행 체크리스트와 리뷰: [`tasks/todo.md`](tasks/todo.md)
