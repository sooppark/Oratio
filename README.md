# Oratio

한국 천주교 신자를 위한 기도 앱 POC입니다. "오늘의 전례 안에서, 혼자 그리고 함께 바치는 기도"를 목표로 하며,
Kotlin Multiplatform + Compose Multiplatform 공유 UI로 Android와 iOS를 함께 만듭니다.

> 현재 단계: **빌드되는 KMP 골격**. 화면에는 자리표시 텍스트만 표시됩니다.
> 기도문·성경·매일미사 등 CBCK 저작권 본문은 승인 전까지 저장소에 넣지 않습니다.

## 모듈 구조

| 모듈 | 종류 | 역할 |
|---|---|---|
| `androidApp/` | `com.android.application` | Android 진입점(`MainActivity` → `App()`) |
| `iosApp/` | Xcode 프로젝트 (Gradle 모듈 아님) | iOS 진입점(SwiftUI → `MainViewControllerKt.MainViewController()`) |
| `shared/` | KMP 라이브러리 + Compose | 공유 UI 루트 `App()`, iOS 프레임워크 `Shared`(static) 산출 |
| `core/designsystem/` | KMP 라이브러리 + Compose | 디자인 토큰, `OratioTheme`, 번들 폰트(예정) — Material 미사용 |
| `core/liturgy/` | KMP 라이브러리 (순수 Kotlin) | 전례 시기·전례색 엔진(예정). JVM 타깃으로 빠른 테스트 |

의존 방향: `androidApp → shared`, `shared → core:designsystem`, `shared → core:liturgy`.
`designsystem`과 `liturgy`는 서로 의존하지 않습니다.

## 툴체인

| 항목 | 버전 |
|---|---|
| Kotlin | 2.4.20 |
| Compose Multiplatform | 1.12.1 |
| Android Gradle Plugin | 9.3.1 (`com.android.kotlin.multiplatform.library` + `kotlin { android { } }`) |
| Gradle (wrapper) | 9.5.1 |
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

## Android 빌드·실행

```bash
./gradlew :androidApp:assembleDebug        # APK: androidApp/build/outputs/apk/debug/androidApp-debug.apk
./gradlew :androidApp:installDebug         # 연결된 기기/에뮬레이터에 설치
adb shell am start -n io.github.sooppark.oratio/.MainActivity
```

Android Studio에서는 `androidApp` 실행 구성을 선택해 실행합니다.

## iOS 빌드·실행

Xcode에서 `iosApp/iosApp.xcodeproj`를 열고 `iosApp` 스킴을 실행합니다.
빌드 단계의 Run Script가 `./gradlew :shared:embedAndSignAppleFrameworkForXcode`를 호출해 Kotlin 프레임워크를 만듭니다.
`iosApp` 스킴은 공유 스킴(`iosApp.xcodeproj/xcshareddata/xcschemes/iosApp.xcscheme`)으로 커밋되어 있어,
스킴 자동 생성이 꺼진 Xcode나 CI에서도 같은 스킴으로 빌드됩니다.

명령줄:

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath build/ios-derived-data build

xcrun simctl boot "iPhone 16"   # 사용할 시뮬레이터. 이미 부팅되어 있으면 생략
xcrun simctl install booted build/ios-derived-data/Build/Products/Debug-iphonesimulator/Oratio.app
xcrun simctl launch booted io.github.sooppark.oratio
```

- 특정 기기를 지정하려면 `-destination 'platform=iOS Simulator,name=iPhone 16,OS=18.5'`처럼 OS까지 적습니다.
  OS를 빼면 `OS:latest`(Xcode SDK 버전)로 해석되어, 그 런타임에 같은 이름의 기기가 없으면 실패합니다.
- Xcode SDK와 같은 버전의 iOS 플랫폼(시뮬레이터 런타임)이 설치되어 있어야 빌드됩니다.
  `iOS 26.x is not installed` 오류가 나면 `xcodebuild -downloadPlatform iOS`로 설치합니다.
- 실기기에 설치하려면 `iosApp/Configuration/Config.xcconfig`의 `TEAM_ID`에 Apple 개발자 팀 ID를 넣습니다.

## 테스트

```bash
./gradlew :core:liturgy:jvmTest                    # 전례력 엔진 — JVM에서 빠르게
./gradlew :core:liturgy:allTests                   # JVM + iOS 시뮬레이터
./gradlew :core:designsystem:testAndroidHostTest   # 디자인 시스템 commonTest — JVM(Android host)
./gradlew :core:designsystem:allTests              # Android host + iOS 시뮬레이터
```

iOS 시뮬레이터 테스트(`iosSimulatorArm64Test`)는 시뮬레이터를 자동으로 부팅하므로 시간이 더 걸립니다.

## 문서

기획·리서치·디자인 시스템·아키텍처 문서는 `docs/`에, 진행 체크리스트는 `tasks/todo.md`에 있습니다.
