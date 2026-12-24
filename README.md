# Oratio

한국 천주교 신자를 위한 기도 앱 POC입니다. "오늘의 전례 안에서, 혼자 그리고 함께 바치는 기도"를 목표로 하며,
Kotlin Multiplatform + Compose Multiplatform 공유 UI로 Android와 iOS를 함께 만듭니다.
기기에 보이는 앱 이름은 **늘기도**(앱 ID `com.soo.oratio`)이고, 저장소·코드 이름은 Oratio 그대로입니다. 앱 아이콘은 `androidApp/src/main/res/drawable/ic_launcher_*.xml`과 `tools/app-icon/render.swift`(iOS PNG 생성)에 있습니다.

> 현재 단계: **P0 F1·F2·F3 완료, 다음은 F5 알림**(진행 상황은 [`tasks/todo.md`](tasks/todo.md) 맨 위, 작업 규칙은 [`CLAUDE.md`](CLAUDE.md)). 앱을 켜면 하단 4탭(오늘·기도·함께·나)이 뜹니다. 오늘 탭은 F1 화면(전례일 헤더·성월·기도 체크리스트·진행 중인 54일·9일기도·바로가기), 기도 탭은 묵주기도(F2)·54일·9일기도(F3) 카드와 분류별 기도 목록(기도문 상세), 함께는 준비 중 안내입니다.
> 기도문·성경·매일미사 등 CBCK 저작권 본문은 승인 전까지 저장소에 넣지 않습니다. 화면의 예문은 모두 직접 쓴 자리표시 문장입니다.

## 모듈 구조

| 모듈 | 종류 | 들어 있는 것 |
|---|---|---|
| `androidApp/` | `com.android.application` | `OratioApplication`(앱 그래프를 프로세스당 하나 보유), `MainActivity` — 투명 시스템 바로 edge-to-edge를 켜고 `App(graph)`만 호스팅. `<queries>`에 매일미사·가톨릭성경 패키지 |
| `iosApp/` | Xcode 프로젝트 (Gradle 모듈 아님) | SwiftUI 진입점 → `MainViewControllerKt.MainViewController()`(안에서 `App(iosAppGraph)`). 공유 스킴 `iosApp` |
| `shared/` | KMP 라이브러리 + Compose | `App(graph)`(설정 → `resolveTheme` → `OratioTheme`·`SystemBarsEffect` → `AppShell`), `app/`(직접 작성한 `AppGraph`, 디버그 전용 `DebugControls` 시계 프리셋, `resolveTheme`, `SystemBarsEffect`, 4탭 쉘 `AppShell`과 `navigation/`의 `AppKey`·`TabNavigator` — Navigation 3, 탭별 백스택), `feature/me/`(나 v0: 체크리스트 항목·화면 모드, 라이선스, 개발자 메뉴), `feature/today/`(F1 오늘), `feature/pray/`(기도 탭 홈 — 기능별 카드와 분류별 기도 목록, 기도문 상세, `content/`의 기도 목록 콘텐츠·로컬 본문 병합), `feature/rosary/`·`feature/novena/`(F2·F3 진입점), `feature/placeholder/`(함께 안내), `platform/`(매일미사·성경 공식 앱/웹 바로가기 `launchPlan`), `ThemeAccent.kt`(전례색 → 배지 색), iOS 프레임워크 `Shared`(static) |
| `core/designsystem/` | KMP 라이브러리 + Compose (Material 미사용) | 색 토큰(라이트·다크·고대비, Blue 강조색 + 전례색 5종(배지))·대비 계산, `OratioTheme`, 타이포·간격·모양·모션, `OratioText`·`KoreanLineBreak`(한국어 어절 줄바꿈, U+2060), 공통 컴포넌트(화면 틀 `OratioScrollingScreen`·`OratioFeatureCard`, 기도문 `PrayerText`·`PrayerListItem` 등)와 `OratioPreview`, 번들 폰트(Pretendard 3종)와 OFL 원문, `DesignCatalog`. 폰트 상세는 [`core/designsystem/FONTS.md`](core/designsystem/FONTS.md) |
| `core/liturgy/` | KMP 라이브러리 (순수 Kotlin, UI 의존 없음) | `LiturgicalCalendar` — 부활절·이동 축일·시기·주간·독서 주기, 13단계 등급과 이동 규칙, 시간 전례·보편 전례력(대축일·축일·의무 기념일)·한국 고유 전례일, 설·한가위(2020–2050). `ko` 패키지는 한국어 표기(검수 전 초안, [docs/07](docs/07-liturgical-calendar-review.md)). 시계를 읽지 않는다. JVM 타깃으로 빠른 테스트 |
| `core/data/` | KMP 라이브러리 (Compose 없음, JVM 타깃 포함) | 설정 `SettingsRepository`(DataStore Preferences), 기도 기록 `PrayerRecordRepository`(Room 3 + 번들 SQLite, 스키마 `core/data/schemas/`), 기도일 `PrayerDay`, 오늘 `TodayProvider`(자정·03:00 경계에 갱신), 플랫폼별 `createDataComponents()`. Room·DataStore 타입은 internal |
| `content/` | 콘텐츠 템플릿 | `prayers.local.template.json` — 로컬 기도문 본문 파일의 빈 템플릿(아래 "기도문 본문 채우기") |
| `scripts/test-counts.sh` | 스크립트 | 모듈·타깃별 테스트 수 집계, 누락·0개·실패면 종료 코드 1 |

의존 방향: `androidApp → shared`, `shared → core:designsystem`, `shared → core:liturgy`, `shared → core:data`.
세 core 모듈은 서로 모릅니다. 전례색 → accent 매핑(`toOratioAccent`, 백색은 Gold)은 `shared`가 맡습니다. 전례색은 전례일 배지에만 쓰고, 앱 강조색은 항상 Blue입니다.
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
| Navigation 3 (JetBrains) | 1.1.2 |
| kotlinx-serialization | 1.11.0 |
| JDK | 21 (Gradle 데몬 · 바이트코드 대상) |
| Android | compileSdk 37 · targetSdk 36 · minSdk 26 |
| iOS | 최소 16.0 · Xcode 26.x |

모든 버전은 `gradle/libs.versions.toml`에 있습니다.

## 준비물

- JDK 21 — Gradle 데몬은 `gradle/gradle-daemon-jvm.properties`가 정한 JDK 21로 돕니다. `./gradlew`는 JDK 17 이상이면 실행되고, JDK 21이 없으면 Gradle이 찾거나 내려받습니다. 바이트코드 대상(`libs.versions.toml`의 `java`)도 21입니다.
- Android Studio Quail 2 (2026.1.2) 이상 — AGP 9.3을 지원하는 첫 버전입니다. 이전 버전에서는 Gradle sync가 "incompatible version (AGP 9.3.1)"로 멈춥니다.
- Android SDK — 프로젝트 루트에 `local.properties`를 만들고 경로를 적습니다(커밋 금지).
  ```properties
  sdk.dir=/Users/<you>/Library/Android/sdk
  ```
  Android SDK Platform 37이 없으면 첫 빌드 때 AGP가 자동으로 설치합니다(SDK 라이선스 동의 필요).
- iOS 빌드: macOS + Xcode 26.x, iOS 시뮬레이터 런타임

## 앱 실행 — Android

```bash
./gradlew :androidApp:assembleDebug        # APK: androidApp/build/outputs/apk/debug/androidApp-debug.apk
./gradlew :androidApp:installDebug         # 연결된 기기/에뮬레이터에 설치
adb shell am start -n com.soo.oratio/.MainActivity
```

Android Studio에서는 `androidApp` 실행 구성을 선택해 실행합니다.

## 앱 실행 — iOS

Xcode에서 `iosApp/iosApp.xcodeproj`를 열고 `iosApp` 스킴을 실행합니다.
빌드 단계의 Run Script가 `./gradlew :shared:embedAndSignAppleFrameworkForXcode`를 호출해 Kotlin 프레임워크를 만듭니다.

명령줄:

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'platform=iOS Simulator,name=iPhone 16,OS=18.5' \
  -derivedDataPath build/ios-derived-data build

xcrun simctl boot "iPhone 16"   # 사용할 시뮬레이터. 이미 부팅되어 있으면 생략
xcrun simctl install booted build/ios-derived-data/Build/Products/Debug-iphonesimulator/Oratio.app
xcrun simctl launch booted com.soo.oratio
```

- `-destination`은 OS까지 적습니다. OS를 빼면 `OS:latest`(Xcode SDK 버전)로 해석되어, 그 런타임에 같은 이름의 기기가 없으면 실패합니다.
  기기와 무관하게 빌드만 하려면 `-destination 'generic/platform=iOS Simulator'`.
- Xcode SDK와 같은 버전의 iOS 플랫폼(시뮬레이터 런타임)이 설치되어 있어야 빌드됩니다.
  `iOS 26.x is not installed` 오류가 나면 `xcodebuild -downloadPlatform iOS`로 설치합니다.
- 실기기에 설치하려면 `iosApp/Configuration/Config.xcconfig`의 `TEAM_ID`에 Apple 개발자 팀 ID를 넣습니다.

## 기도문 본문 채우기 (내 기기에서만)

기도 목록 15개에는 오래된 라틴어 원문을 이 저장소에서 직접 옮긴 본문이 들어 있습니다(`PrayerCatalogJson.kt`, 원문은 [docs/12](docs/12-prayer-texts-verification.md)). 공식 기도문 본문(CBCK 저작)은 저장소에 올리지 않습니다. 공식 본문을 아래 **로컬 파일**에 직접 붙여 넣으면 그 빌드에서만 직접 옮긴 본문 대신 보입니다.

**텍스트로 붙여 넣기 (쉬운 방법)**

1. `cp content/prayers.local.example.txt content/prayers.local.txt`
2. `content/prayers.local.txt`의 각 `## 기도-id` 아래에 기도서에서 복사한 본문을 붙여 넣습니다.
   - 응답 줄은 `>`(또는 `●`), 선창 줄은 `+`(또는 `○`), 다 함께는 `◎`, 사제·주송자 부분은 `╋`·`┼`·`✠`, 지시문 줄은 `*`로 시작합니다. 나머지 줄은 본문입니다.
   - 빈 줄은 문단을 나눕니다.
3. `python3 tools/prayers/txt2json.py`를 실행합니다. 아래 로컬 JSON이 만들어집니다.
4. 앱을 다시 빌드합니다.

`content/prayers.local.txt`도 git에 올라가지 않습니다. JSON을 직접 고치고 싶으면 아래 방법을 씁니다.

1. 템플릿을 로컬 경로로 복사합니다(복사본은 `.gitignore`에 올라 있어 `git status`에 나타나지 않습니다).
   ```bash
   cp content/prayers.local.template.json shared/src/commonMain/composeResources/files/prayers.local.json
   ```
2. 복사본에서 채울 기도의 `blocks`에 본문을 붙여 넣습니다. 본문은 한 줄씩 `lines` 배열에 넣습니다(지시문은 `text` 한 줄). 쓰지 않는 칸은 비워 두거나 지워도 됩니다. 같은 종류를 여러 번 써도 되고 쓴 순서대로 나옵니다.

   | `type` | 쓰임 | 화면 모양 |
   |---|---|---|
   | `rubric` | 지시문("다 함께" 등) | 짧은 블루 선 + 작은 블루 글자 |
   | `versicle` | 선창(기도서 ○) | "○ 선창" + 본문 |
   | `response` | 응답(●) | "● 응답" 블루 알약 라벨 + 옅은 블루 상자, 굵게, 스크린 리더는 "응답"이라고 알림 |
   | `together` | 다 함께(◎) | "◎ 함께" 블루 알약 라벨 + 옅은 블루 상자, 굵게 |
   | `leader` | 사제·주송자(╋·┼·✠). 옛 값 `sign`도 받음 | "✠ 주송" + 본문 |
   | `body` | 본문 | 본문 |

   ```json
   { "id": "hail-mary", "title": "성모송", "blocks": [
     { "type": "body", "lines": ["여기에 본문 첫 줄을", "둘째 줄을 붙여 넣으세요."] }
   ] }
   ```
   - `id`가 번들 목록과 같은 항목만 합쳐집니다(제목·분류·순서는 번들 목록이 정합니다). 모르는 `id`, 본문이 빈 칸, 모르는 `type`은 건너뜁니다.
   - 옛 형식처럼 `"text"`에 줄바꿈 `\n`을 넣어 써도 읽습니다. 파일이 깨졌거나 없으면 앱은 번들 목록만으로 동작하고 크래시하지 않습니다.
3. 다시 빌드합니다(`./gradlew :androidApp:installDebug` 또는 Xcode 실행). 파일은 Android APK와 iOS 앱 번들 양쪽에 들어갑니다. 본문이 합쳐진 기도는 상세에 그 본문이 나오고, 직접 옮긴 글이라는 안내는 사라집니다.

- 이 파일이 들어간 빌드(APK·IPA)를 다른 사람에게 배포하지 마세요. 본문 사용 허락이 정해지기 전에는 로컬에서만 씁니다([docs/05](docs/05-cbck-license-request.md)).
- 본문이 허락되어 저장소에 넣기로 정해지면 `licenseStatus: "approved"`로 번들 목록(`PrayerCatalogJson.kt`)에 옮깁니다([docs/04 §6-1](docs/04-architecture.md)).

## 화면 미리 보기 (Compose Preview)

Android Studio에서 화면이나 컴포넌트 파일(예: `feature/today/TodayScreen.kt`, `component/OratioButton.kt`)을 열고 Split 또는 Design 보기를 고르면 `@Preview`가 그려집니다(Android 대상만, iOS 미리 보기는 Compose Multiplatform이 지원하지 않음). 규칙은 [`CLAUDE.md`](CLAUDE.md) "Compose UI 규칙"과 [docs/03 §9](docs/03-design-system.md).

## 앱에서 볼 수 있는 것

- **하단 4탭**(오늘·기도·함께·나, 아이콘 + 글자). 탭마다 화면·스크롤이 유지되고, 선택된 탭을 다시 누르면 그 탭의 첫 화면으로 돌아갑니다.
  뒤로(Android 뒤로 버튼·iOS 왼쪽 가장자리 스와이프)는 탭 안에서 한 단계 → 다른 탭의 첫 화면이면 오늘로 → 오늘 첫 화면이면 앱을 나갑니다(Android).
  화면 전환은 200ms 크로스페이드이고, 시스템의 동작 줄이기(애니메이션 삭제)가 켜져 있으면 바로 바뀝니다.
- **오늘**: F1 화면 — 전례일 헤더, 성월 안내, 기도 체크리스트, 매일미사·성경 바로가기([docs/08](docs/08-f1-verification.md)). 자정·기도일 경계(03:00)·앱 복귀 때 재시작 없이 바뀝니다.
- **기도**: 위쪽 '안내하며 바치는 기도'에 묵주기도·54일·9일기도 카드가 있고(누르면 각 기능 화면), 그 아래에 기도 목록이 분류별로 이어집니다
  (기본 기도 7 · 때에 맞는 기도 6 · 고백·청원 2). 줄을 누르면 기도문 전체를 읽는 화면이 열립니다. 기도문 본문은 저작권 때문에 저장소에 없어서,
  본문이 없는 기도는 이름·분류와 "본문은 아직 준비 중이에요" 안내만 보입니다. 내 기기에서만 본문을 보려면 아래 "기도문 본문 채우기"를 따르세요. 복사·공유는 없습니다.
- **묵주기도**(F2, [docs/02 §8-3](docs/02-product.md)): 기도 탭 카드에 오늘의 신비·이어서 바칠 위치·오늘 바침이 보입니다. 시작 화면에서 신비를 고르면(기본은 기도일의 요일 신비)
  기도 화면이 열리고, '한 알 되돌리기' 아래 영역 어디든 누르면 한 알씩 넘어갑니다(61탭). 알마다 짧게, 한 단을 마치면 더 강하게, 다 마치면 다른 진동이 울리고, 위치는 화면과 스크린 리더로도 알려 줍니다.
  탭마다 기기에 저장해 앱을 다시 켜도 이어서 바칠 수 있고, 기도 중에는 화면이 꺼지지 않으며 하단 탭이 숨습니다. 마치면 오늘 체크리스트에 기도일 기준으로 기록됩니다.
  기도문 본문은 없고 기도 이름과 순서만 안내합니다(지도 신부 감수 전 초안).
- **54일·9일기도**(F3, [docs/02 §8-4](docs/02-product.md)): 진행 중인 기도(오늘 몇째 날·청원/감사·신비, 동시 4개까지)와 지난 기도 목록, 새 기도 시작과 진행 중인 기도 가져오기(시작한 날이나 오늘 일차),
  상세(오늘 카드, 54칸·달력 보기, 날짜별 그날 바쳤어요·보충, 기록이 없는 날의 보충하기·이어 가기, 일정 기록, 지향 메모 — 기기에만 저장, 보관·삭제).
  오늘 탭에는 '진행 중인 기도'로 오늘 일차 체크와 기록이 없는 날 안내가 보입니다. 디버그 빌드에서는 54일·9일기도 목록 아래 앱 날짜 버튼(하루·사흘 넘기기, 2026-07-03, 실제 시각)이 있습니다.
- **함께**: 준비 중 안내와 나로 가는 버튼.
- **나**: 오늘 체크리스트에 보일 기도(삼종기도·아침기도·저녁기도·묵주기도·성찰), 화면 모드(시스템 설정·라이트·다크),
  오픈소스 라이선스. 바꾸면 바로 저장되고 앱을 다시 켜도 유지됩니다. 상태 표시줄·내비게이션 바 아이콘도 화면 모드를 따릅니다.
- **나 › 개발자**(디버그 빌드만): 디자인 카탈로그(검증용 하네스, 제품 화면 아님 — 자체 다크·고대비·배율 토글은 카탈로그 안에만 적용)와
  시계 프리셋(`오늘 02:59:30`, `2026-04-05 02:59:30`, `2026-05-24 23:59:30`, 실제 시각으로). iOS 시뮬레이터는 시계를 바꿀 수 없어 앱의 '지금'만 옮깁니다. 앱을 다시 켜면 실제 시각으로 돌아옵니다.

## 테스트

```bash
# 전부, 정직하게: 이전 결과와 빌드 캐시 없이 돌린 뒤 XML로 수를 센다
rm -rf */build/test-results core/*/build/test-results
./gradlew allTests --no-build-cache        # JVM/Android host + iOS 시뮬레이터
scripts/test-counts.sh                     # 모듈·타깃별 표. 누락·0개·실패면 종료 코드 1

./gradlew :core:liturgy:jvmTest                    # 전례력 엔진 — JVM에서 빠르게
./gradlew :core:designsystem:testAndroidHostTest   # 디자인 시스템 — JVM(Android host)
./gradlew :core:data:jvmTest                       # 설정·기도 기록·기도일·TodayProvider — JVM(번들 SQLite)
./gradlew :shared:testAndroidHostTest              # 테마 결정·내비게이션 규칙·NavKey 저장·나 설정·바로가기·오늘 화면 상태 — JVM(Android host)
```

예상 테스트 수(2026-12-24, `scripts/test-counts.sh`로 확인):

| 모듈 | 타깃 | 테스트 |
|---|---|---|
| core/liturgy | jvmTest · iosSimulatorArm64Test | 117 · 111 (jvm에만 검수 문서 동기화·출시 게이트 테스트가 더 있음) |
| core/designsystem | testAndroidHostTest · iosSimulatorArm64Test | 77 · 119 (iOS에는 Compose UI 시맨틱스 테스트가 더 있음) |
| core/data | jvmTest · iosSimulatorArm64Test | 121 · 116 (jvm에만 java.time 오라클·스키마 파일 테스트가 더 있음) |
| shared | testAndroidHostTest · iosSimulatorArm64Test | 296 · 283 (Android host에만 진동 계획 테스트, 템플릿·.gitignore 파일 테스트, 알람·채널·수신 테스트가 더 있고 iOS에는 알림 요청 변환 테스트가 더 있음) |
| 합계 | | 1240 |

- `BUILD SUCCESSFUL`만 보지 말고 결과 XML의 테스트 수를 확인합니다. 테스트 소스가 없으면 `NO-SOURCE`로도 통과하고, Gradle의 `failOnNoDiscoveredTests`는 iOS 네이티브 테스트를 다루지 않습니다.
  `scripts/test-counts.sh`는 인자 없이 돌리면 위 표의 수와 정확히 같은지까지 확인합니다. 일부만 보려면 `scripts/test-counts.sh shared:testAndroidHostTest=296`처럼 넘깁니다.
- core:data는 Android host 테스트 대신 `jvm()` 타깃으로 테스트합니다(번들 SQLite 네이티브 라이브러리가 Android host 테스트에서는 로드되지 않음).
- iOS 시뮬레이터 테스트(`iosSimulatorArm64Test`)는 시뮬레이터를 자동으로 부팅하므로 시간이 더 걸립니다.

## 문서

- [`docs/06-skeleton-verification.md`](docs/06-skeleton-verification.md) — 골격 검증 기록: 실행한 명령, 테스트 수, 앱 크기, 스크린샷, 알려진 경고, 남은 문제
- `docs/01`~`05`(리서치·제품·디자인 시스템·아키텍처·CBCK 신청서 초안)와 `docs/README.md`(문서 목차)는 PR #1로 main에 병합됐습니다.
- 진행 체크리스트와 리뷰: [`tasks/todo.md`](tasks/todo.md)
