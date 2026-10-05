# 06. 골격 검증 기록

> 목적: KMP 골격(shared · core:designsystem · core:liturgy + Android·iOS 진입점)이 실제로 맞물려 빌드·실행되는지,
> 계획 §7(= [04-architecture.md](04-architecture.md) §11) 표의 항목별로 **실행한 명령과 실제로 본 결과**를 남긴다.
>
> - 검증일: 2026-10-03 · 브랜치 `feat/skeleton-integration` · 검증 대상 코드 커밋 `5bda520`
>   (보완 검증 02:00–02:35는 `f2c5bcd`, 2차 보완 03:05–03:20은 `e816a75`에서 빌드. `5bda520` 이후 커밋은 문서·주석만 바꿔 앱 동작은 같다)
> - 01~05 문서는 PR #1(squash, 2026-10-02)로 main에 병합됐다. 이 문서의 커밋 해시는 main(PR #1·#2 squash) 위로 스택을 다시 쌓은 뒤의 값이다.
> - 스크린샷은 `assets/skeleton/`에 긴 변 1200px 이하로 줄여 담았다. 테마 대조표 2장만 글자를 읽을 수 있게 가로 2000px다.
>   원본은 커밋하지 않았다.

## 1. 요약

| 항목 | 판정 | 한 줄 결과 |
|---|---|---|
| 단위 테스트 | 통과 | 3개 모듈 101개 테스트 × 2타깃 = 202회 실행, 실패 0 (XML 집계) |
| Android 빌드·실행 | 통과 | debug APK 18,591,992 B, 에뮬레이터에서 카탈로그 실행·스크린샷 |
| iOS 빌드·실행 | 통과 | `** BUILD SUCCEEDED **`, debug .app 60,616 KB, 시뮬레이터 실행·스크린샷 |
| 오늘의 전례색 연결 | 통과 | 2026-10-03 → Green. 에뮬레이터 날짜를 바꾸면 12-25 → Gold, 04-03 → Red |
| 한글 줄바꿈 (핵심) | 통과 | 양 플랫폼 모두 배율 100%·200%에서 보정 전은 어절 중간, 보정 후는 공백에서만 끊김. 긴 어절은 카드 안에서 글자 단위로 줄바꿈(넘침 없음). Android는 글꼴 2.0×배율 200%도 확인 |
| 폰트 | 통과 | 굵기 카드 5줄(Serif Regular·SemiBold, Sans Regular·Medium·SemiBold)이 양 플랫폼에서 서로 구분됨. iOS의 Sans Medium도 Regular·SemiBold와 다름(CMP-8542 회피 확인) |
| 테마 | 통과 | 5색 × 라이트/다크 10개 조합을 양 플랫폼에서 화면으로 확인. 선택 칩 ✓·"현재 색" 라벨이 바뀌고, 픽셀 값이 토큰 hex와 20건 모두 일치 |
| 시스템 바 | 통과(Android 한계 있음) | 시스템 라이트·다크와 실행 중 전환 모두 아이콘이 읽힘. Android에서는 카탈로그 안 다크 토글이 바 아이콘에 전달되지 않음(iOS 상태 표시줄은 따라 바뀜) |
| 시스템 글꼴 최대 | 통과 | Android font_scale 2.0, iOS AX 최대에서 앱 콘텐츠 잘림 없음 |
| 접근성 | Android 통과 · iOS 사용자 확인 대기 | Android: TalkBack 14.2를 켜고 76개 항목을 차례로 이동, 낭독 문장을 TalkBack 로그로 확인(라벨·상태·순서 정상). iOS: 시뮬레이터에는 VoiceOver가 없어 XCUITest 접근성 스냅샷(라벨·특성·순서)으로 대신함. 실기기 VoiceOver·Accessibility Inspector는 사용자 확인 대기 |
| 앱 크기 | 기록 | 아래 §4 |

완료 기준(계획 §7) 중 사람이 해야 하는 두 가지가 남아 있다.

1. 두 플랫폼 스크린샷을 사용자에게 보여 확인받는다.
2. iOS 실기기 VoiceOver(또는 Mac의 Accessibility Inspector)로 색 칩·견본 라벨 낭독과 포커스 순서를 확인받는다(§3-10).
   자동화로 본 범위는 §3-10에 적었다. 확인을 생략하려면 사용자가 명시적으로 면제한다.

## 2. 환경

| 항목 | 값 |
|---|---|
| macOS | 26.5.1 (25F80) |
| Xcode | 26.6 (17F113) |
| JDK | Corretto 17.0.13 |
| Gradle / Kotlin / CMP / AGP | 9.5.1 / 2.4.20 / 1.12.1 / 9.3.1 |
| Android 에뮬레이터 | `Pixel_3a_API_33_arm64-v8a` (Android 13, API 33, 1080×2220, 440dpi, 3버튼 내비게이션) |
| iOS 시뮬레이터 | iPhone 16 · iOS 18.5 (22F77) |
| 시간대 | Asia/Seoul (에뮬레이터·호스트 동일) |

## 3. 검증 표 (계획 §7)

### 3-1. 단위 테스트

```bash
rm -rf core/liturgy/build/test-results core/designsystem/build/test-results shared/build/test-results
./gradlew :core:liturgy:allTests :core:designsystem:allTests :shared:allTests --no-build-cache
```

`BUILD SUCCESSFUL`. 이전 결과를 지우고 빌드 캐시를 끈 뒤 실행해 테스트 태스크 6개가 모두 실제로 돌았다.
각 모듈의 `build/test-results/<테스트 태스크>/*.xml`을 집계한 결과:

| 모듈 | 타깃 | XML 파일 | 테스트 | 실패·오류·건너뜀 |
|---|---|---|---|---|
| `:core:liturgy` | jvmTest | 5 | 37 | 0 |
| `:core:liturgy` | iosSimulatorArm64Test | 5 | 37 | 0 |
| `:core:designsystem` | testAndroidHostTest | 7 | 59 | 0 |
| `:core:designsystem` | iosSimulatorArm64Test | 7 | 59 | 0 |
| `:shared` | testAndroidHostTest | 1 | 5 | 0 |
| `:shared` | iosSimulatorArm64Test | 1 | 5 | 0 |

- `:shared`의 `ThemeAccentTest`(이번 브랜치에서 추가): 전례색 5종 → accent 매핑, 모든 accent가 정확히 한 번씩 나오는지,
  고정(pinned) 색 우선, 2026년 날짜 8건(10-03 Green, 12-13 대림 제3주일 Violet, 03-29 성지 주일 Red, 04-02 성목요일 Gold,
  04-03 성금요일 Red, 04-05 부활 Gold, 05-24 성령 강림 Red, 12-25 성탄 Gold).
- 테스트가 실제로 검사하는지 확인: 매핑을 일부러 틀리게(WHITE→Rose, pinned 무시) 바꾸면 5개 중 4개가 실패했다. 확인 후 되돌렸다.

### 3-2. Android 빌드·실행

```bash
./gradlew :androidApp:clean :androidApp:assembleDebug     # 2회 반복, 두 번 다 18,591,992 B
adb uninstall io.github.sooppark.oratio && adb install androidApp/build/outputs/apk/debug/androidApp-debug.apk
adb shell am start -W -n io.github.sooppark.oratio/.MainActivity   # Status: ok
adb exec-out screencap -p > <파일>.png
```

새로 설치한 뒤 첫 실행에서 카탈로그가 떴다. 스크롤은 `adb shell input swipe`, 위치 확인은 `uiautomator dump`로 했다.

![Android 라이트·다크](assets/skeleton/android-light-dark.png)

- 왼쪽(라이트): "현재 색: Green · 녹색" 라벨과 Green 칩 선택(✓) 표시. 상태 표시줄 아이콘(시계·와이파이·배터리)과
  3버튼 내비게이션 아이콘이 짙은 색으로 종이 배경 위에 또렷하다. 내비게이션 바 뒤에도 종이 색이 이어진다.
- 오른쪽(다크): 앱을 띄운 채 `adb shell cmd uimode night yes`로 시스템 다크를 켠 직후. 카탈로그가 다크로 다시 시작했고
  ("다크 · 기본 대비 …", 다크 토글 켜짐), 상태 표시줄·내비게이션 아이콘은 흰색이다.

### 3-3. iOS 빌드·실행

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'platform=iOS Simulator,name=iPhone 16,OS=18.5' \
  -derivedDataPath build/ios-derived-data build                    # ** BUILD SUCCEEDED **
xcrun simctl uninstall booted io.github.sooppark.oratio
xcrun simctl install booted build/ios-derived-data/Build/Products/Debug-iphonesimulator/Oratio.app
xcrun simctl launch booted io.github.sooppark.oratio
xcrun simctl io booted screenshot <파일>.png
```

![iOS 라이트·다크](assets/skeleton/ios-light-dark.png)

- 왼쪽(라이트): Green 라벨·선택 표시, 상태 표시줄 글자는 검정으로 종이 위에서 읽힌다.
- 오른쪽(다크): 앱을 띄운 채 `xcrun simctl ui booted appearance dark`. 카탈로그가 바로 다크로 바뀌었고 상태 표시줄 글자는 흰색이다.
- Xcode 26.6 + Kotlin 2.4.20 조합의 경고는 §5.

**iOS 화면 조작 (보완 검증)**: 시뮬레이터에는 스크롤·탭을 스크립트로 넣는 도구가 없어, 커밋하지 않는 UI 테스트 전용
Xcode 프로젝트를 임시 폴더에 따로 만들었다(CocoaPods에 들어 있는 `xcodeproj` gem으로 생성, 대상 앱 없음).
테스트는 `XCUIApplication(bundleIdentifier: "io.github.sooppark.oratio")`로 **위 명령으로 설치한 앱을 그대로** 띄우고,
천천히 끌어 스크롤(`press(forDuration:thenDragTo:)`)·탭·`XCUIScreen.main.screenshot()`·`app.debugDescription`(접근성 스냅샷)을 한다.
앱 코드와 iosApp 프로젝트는 바꾸지 않았다.

```bash
TEST_RUNNER_OUT_DIR=<출력 폴더> xcodebuild test -project OratioProbe.xcodeproj -scheme OratioProbe \
  -destination 'platform=iOS Simulator,id=<UDID>'          # 4개 테스트 ** TEST SUCCEEDED **
```

### 3-4. 오늘의 전례색 연결 (이번 브랜치)

`App()`이 시계를 한 번 읽어(`Clock.System.todayIn(TimeZone.currentSystemDefault())`)
`LiturgicalCalendar.dayOf(today)` → `themeAccent(day)` → `DesignCatalog(initialAccent = …)`로 넘긴다.
시계를 읽는 곳은 `App()` 한 곳이고, 엔진과 매핑 함수는 순수 함수다.

- 2026-10-03(토, 연중 시기) 실행 → Green (위 스크린샷).
- 실제 연결을 보려고 에뮬레이터 날짜를 잠시 바꿨다(`adb root`, `settings put global auto_time 0`, `date 122512002026.00` 등).
  끝난 뒤 `auto_time 1`로 되돌렸고 에뮬레이터 시계가 호스트와 같아진 것을 확인했다.

![날짜별 테마 accent](assets/skeleton/android-today-accent.png)

왼쪽 2026-12-25 → "현재 색: Gold · 금색", 오른쪽 2026-04-03(성금요일) → "현재 색: Red · 홍색". 토글 색도 각 accent로 바뀌었다.

### 3-5. 한글 줄바꿈 (핵심)

![Android 줄바꿈 비교 100%](assets/skeleton/android-linebreak.png)

- Android 100%: 보정 전 문단은 어절 중간에서 끊긴다(동/안, 내려놓/고, 떠올리/며, 서/로를, 바랍/니다).
  보정 후(U+2060) 문단은 공백에서만 끊긴다.

![Android 줄바꿈 비교 200%](assets/skeleton/android-linebreak-200.png)

- Android 200%: 보정 전(왼쪽)은 창문/을, 내/려놓고, 내/일도, 너그/럽게, 있/기를로 끊기고, 보정 후(오른쪽)는 "저녁 바람이 / 창문을 두드리면 …"처럼 공백에서만 끊긴다.
  그림은 기본 대비에서 스크롤하며 겹쳐 찍은 화면을 이어 붙인 것이다(2차 보완). 처음에는 고대비에서 봤는데, 고대비는 색만 바꾸므로 끊기는 자리는 같다.
- Android 시스템 글꼴 2.0 × 기도문 배율 200%: 보정 후 문단은 공백에서만 끊기고, 긴 어절 견본은 카드 안에서 글자 단위로 줄을 바꾸며
  오른쪽으로 넘치거나 잘리지 않았다(§3-8 그림의 가운데·오른쪽).
- 카탈로그 UI 문구(OratioText)도 본 화면 모두에서 공백에서만 끊겼다(예: "자리표시 / 문장입니다.", "보정 / 켜짐").
- Android 접근성 트리(`uiautomator dump`, 4개 화면)의 텍스트에 U+2060이 0개 → semantics에는 원문이 들어간다.

iOS는 위 §3-3의 UI 테스트로 이번 빌드를 스크롤해 찍었다. 200%는 테스트가 "기도문 배율 키우기" 버튼을 10번 눌러 만들었고,
헤더에 "기도문 배율 200%"가 뜬 것을 확인한 뒤 내려갔다.

![iOS 줄바꿈 비교 100%](assets/skeleton/ios-linebreak-100.png)

- iOS 100%: 보정 전 문단은 어절 중간에서 끊긴다(동/안, 내려놓/고, 떠올리/며, 서/로를, 바랍/니다 — Android 100%와 같은 자리).
  보정 후 문단은 공백에서만 끊긴다. 긴 어절 견본은 카드 안에서 글자 단위로 줄을 바꾸고 넘치지 않는다(그림 아래쪽, 끝부분은 다음 화면에서 확인).

![iOS 줄바꿈 비교 200%](assets/skeleton/ios-linebreak-200.png)

- iOS 200% 왼쪽(보정 전): 창문/을, 내/려놓고, 내/일도, 너그/럽게, 있/기를에서 끊긴다. 너그/럽게의 뒷줄과 있/기를은 그림 아래쪽이라 2차 보완 때 더 내려 찍은 화면에서 확인했다.
- 가운데(보정 후): "저녁 바람이 / 창문을 두드리면 / 하루 동안 마음에 / … / 서로를 너그럽게"처럼 공백에서만 끊긴다.
  마지막 두 줄은 가운데 그림 맨 아래 "바라볼 수 있기를"(일부 가려짐)과 오른쪽 그림 맨 위 "바랍니다."(일부 가려짐)다.
- 오른쪽(긴 어절): "기도시간알림설정 / 화면에서한번에길 / … / 니다 그다음 어절" — 카드 안에서 글자 단위로 줄을 바꾸고 오른쪽으로 넘치거나 잘리지 않는다.
- iOS 접근성 스냅샷(5개 화면)의 라벨에도 U+2060이 0개다.
- 이번 빌드의 iOS 카탈로그 상단 UI 문구는 기본 글자 크기와 Dynamic Type 최대 모두에서 공백에서만 끊겼다
  (예: "Oratio 디자인 / 카탈로그", "아니며, / 예문은", "기도문 / 배율 100%").

### 3-6. 폰트

- Android: "굵기 확인" 카드에서 Serif Regular / SemiBold, Sans Regular / Medium / SemiBold 다섯 줄의 굵기가 서로 구분된다(배율 100%).

![Android 굵기 카드](assets/skeleton/android-weights.png)

  타이포 견본의 크기 표기(prayerBody 20/34 → 배율 200%에서 40.0/68.0sp)도 화면에서 확인했다.
- iOS: 같은 카드를 §3-3의 UI 테스트로 스크롤해 찍었다(배율 100%).

![iOS 굵기 카드](assets/skeleton/ios-weights.png)

  다섯 줄의 굵기가 모두 다르다. CMP-8542(iOS `FontFamily.Default`가 W500/W300을 무시)에 걸리는 굵기인 W500 Sans Medium이
  Sans Regular보다 굵고 Sans SemiBold보다 가늘게 그려진다 → 굵기마다 Font를 따로 등록한 회피책이 iOS에서 동작한다.
  Serif Regular / SemiBold도 구분된다. (카탈로그에 W300 견본은 없다. 번들 폰트에도 Light 굵기는 넣지 않았다)
- 폰트 서브셋·라이선스·없는 글리프는 `core/designsystem/FONTS.md`.

### 3-7. 테마 · 고대비 · 기도문 배율

![Android 고대비 + 기도문 배율 200%](assets/skeleton/android-hc-200.png)

- 고대비 토글을 켜고 기도문 배율을 200%까지 올린 뒤(헤더: "라이트 · 고대비 · 기도문 배율 200% · 줄바꿈 보정 켜짐") 타이포그래피 섹션으로 내렸다.
  prayerDisplay 56.0/80.0sp, prayerBody 40.0/68.0sp로 커졌고, UI 스타일(캡션)은 그대로다. 줄은 공백에서만 바뀐다.

**5색 × 라이트/다크 (보완 검증)**: 새로 실행한 앱에서 칩 5개를 차례로 누르고, 카탈로그 안 다크 토글을 켠 뒤 다시 5개를 눌러
매번 찍었다. Android는 `uiautomator dump`로 칩 위치를 찾아 `adb shell input tap`, iOS는 §3-3의 UI 테스트로 눌렀다.
두 그림 모두 위 줄이 라이트, 아래 줄이 다크이고 왼쪽부터 Green · Violet · Rose · Gold · Red다.

![Android 테마 5색 × 라이트/다크](assets/skeleton/android-theme-matrix.png)

![iOS 테마 5색 × 라이트/다크](assets/skeleton/ios-theme-matrix.png)

- 10개 조합 모두 "현재 색: …" 라벨, 선택 칩의 ✓와 테두리·채움이 누른 색으로 바뀌고, 헤더 둘째 줄이 "라이트 …"/"다크 …"로 바뀐다.
  색 견본 점마다 텍스트 라벨(예: "Rose · 장미색")이 붙어 있어 색만으로 구분하지 않는다.
- 토큰 대조: 원본 스크린샷에서 켜져 있는 "줄바꿈 보정" 스위치 트랙(= `accent`)과 종이(= `paper`)의 픽셀 값을 `ffmpeg`로 뽑아
  `ColorTokens.kt`와 비교했다. 양 플랫폼 20건이 모두 정확히 일치했다.

  | accent | 라이트 `accent` | 다크 `accent` |
  |---|---|---|
  | Green | `#2F6B4A` | `#7FB592` |
  | Violet | `#5E3F86` | `#B7A1DA` |
  | Rose | `#A8506F` | `#E39AB3` |
  | Gold | `#8A6A1F` | `#D9B75F` |
  | Red | `#9E2F2F` | `#E08A80` |

  종이도 라이트 `#FAF7F0`, 다크 `#1A1714`로 플랫폼마다 10개 화면 모두 토큰과 같다.
- 고대비는 Green(위 그림)만 화면으로 봤다. 모든 조합(고대비 포함)의 텍스트 대비 4.5:1은 `:core:designsystem`의 대비 테스트가 강제한다.
- 아래 줄 상태 표시줄: 시스템은 라이트인 채로 카탈로그 안 토글만 켠 상태다. Android는 아이콘이 짙은 색 그대로라 다크 종이 위에서
  거의 보이지 않는다(§3-9 한계). iOS는 상태 표시줄 글자가 흰색으로 바뀌어 읽힌다.

### 3-8. 시스템 글꼴 최대

![Android font_scale 2.0](assets/skeleton/android-fontscale-max.png)

- 왼쪽: `adb shell settings put system font_scale 2.0` 후 재실행한 상단. 칩은 한 줄에 하나·둘씩 다시 배치되고 글자가 잘리지 않는다.
  상태 표시줄 시계("2:25")는 시스템 UI가 키운 글자라 위쪽이 잘려 보인다(앱과 무관).
  스크롤하면 시스템 시계 글자가 상태 표시줄 높이(66px)를 넘어 그 아래로 지나가는 앱 콘텐츠와 겹쳐 보인다.
  앱 콘텐츠 자체는 상태 표시줄 inset(66px)에서 정확히 잘린다(확대해 확인).
- 가운데: 글꼴 2.0 × 기도문 배율 200%의 보정 후 문단. 공백에서만 줄이 바뀌고 넘침이 없다.
- 오른쪽: 같은 조건의 긴 어절 견본. "기도시간알림설 / 정화면에서한번 / … / 지확인합니다 / 그다음 어절"로 카드 안에서 글자 단위로 줄을 바꾸고 넘치지 않는다.
- 세 장 모두 보완 검증 때 다시 찍었다(앞 판의 오른쪽 그림에는 긴 어절 카드가 없었다). 끝난 뒤 `font_scale 1.0`으로 되돌렸다.

![iOS Dynamic Type 최대](assets/skeleton/ios-dynamic-type-max.png)

- `xcrun simctl ui booted content_size accessibility-extra-extra-extra-large` 직후에는 실행 중인 앱의 글자 크기가 바뀌지 않았다.
  앱을 다시 실행하자 반영됐다(그림). 제목이 "Oratio 디자인 / 카탈로그"로 공백에서 두 줄이 되고, 보이는 범위에서 잘림은 없다.
- 끝난 뒤 `content_size large`(원래 값)로 되돌렸다.

### 3-9. 시스템 바 (이번 브랜치에서 수정)

- 원인(재현함): 바 아이콘은 시스템 다크 설정을 따르고, 카탈로그는 처음에만 시스템 설정을 읽은 뒤 자기 상태(rememberSaveable)를 유지한다.
  앱을 띄운 채 시스템 다크를 켜면 Activity가 다시 만들어지면서 아이콘은 흰색이 되는데 카탈로그는 저장된 라이트 상태로 복원되어,
  흰 아이콘이 밝은 종이 위에 놓였다(수정 전 임시 빌드 — `App()` = `DesignCatalog(Green)`, 기본 `enableEdgeToEdge()` — 로 재현.
  시스템 라이트에서 새로 실행했을 때는 아이콘이 짙은 색으로 정상이었다).
- 수정:
  - `MainActivity`: 시스템 다크 설정으로 고른 명시적 `SystemBarStyle`(투명 바: 다크면 `dark(TRANSPARENT)`, 아니면 `light(TRANSPARENT, TRANSPARENT)`)로 `enableEdgeToEdge`.
    3버튼 내비게이션의 시스템 반투명 막이 없어지고 종이 색이 끝까지 이어진다.
  - `App()`: 카탈로그를 `key(isSystemInDarkTheme())`로 감쌌다. 시스템 설정이 바뀌면 카탈로그가 그 설정의 테마로 시작해,
    카탈로그 안 다크 토글을 건드리지 않았다면 종이 색이 바 아이콘과 어긋나지 않는다.
- 부수 효과 — 시스템 설정을 바꿀 때 남는 카탈로그 상태 (2차 보완에서 정정. 처음 기록은 "늘 처음 값으로 돌아간다"였다):
  - Android: 상태가 시스템 설정별로 따로 남는다. 어떤 설정으로 처음 바꾸면 accent·배율·토글·스크롤이 처음 값으로 시작하고,
    앞서 쓰던 설정으로 돌아오면 그 설정에서 쓰던 상태가 되살아난다. 카탈로그 안 다크 토글도 되살아나므로, 시스템 라이트에서 켜 둔 토글은
    라이트로 돌아오면 다시 켜져 있다(그때는 아래 한계처럼 다크 종이 위에 짙은 아이콘).
    확인(API 33): 라이트에서 Violet·다크 토글 켬·120% → 시스템 다크: Green·100%(처음 값). 여기서 Gold·90%로 바꿈 → 시스템 라이트: Violet·토글 켬·120%
    → 시스템 다크: Gold·90%. 스크롤 위치도 같은 식으로 되살아났다. 앱을 강제 종료하고 다시 켜면 모두 처음 값이다.
  - 원인: uiMode가 바뀌면 Activity가 다시 만들어진다. 이때 Compose의 저장 상태 레지스트리는 아직 꺼내 쓰지 않은 복원 값을 다음 저장에 그대로 넘긴다
    (`SaveableStateRegistryImpl.performSave`가 남은 `restored`로 맵을 시작함 — runtime-saveable 소스로 확인).
    그래서 `key(false)` 아래 rememberSaveable 값이 다크 인스턴스를 거쳐 남아 있다가, `key(false)`가 돌아오면 다시 쓰인다.
  - iOS(18.5 시뮬레이터, XCUITest로 실행 중 외관 전환): 바꿀 때마다 처음 값으로 시작한다(라이트에서 Violet·120% → 다크: Green·100% → 라이트: Green·100%).
    화면이 다시 만들어지지 않아 저장·복원이 일어나지 않으므로, composition에서 빠진 `key` 쪽 rememberSaveable 값은 그대로 버려진다.
  - 검증용 하네스라 받아들인다.
- 확인: 시스템 라이트로 첫 실행, 실행 중 다크 전환, 다시 라이트 전환 — Android 세 경우 모두 아이콘이 읽혔다. iOS도 실행 중 라이트↔다크 전환에서 상태 표시줄이 읽혔다.
- **한계 (Android)**: 카탈로그 안 다크 토글은 `DesignCatalog` 내부 상태라 Activity에 전달되지 않는다. 시스템 라이트에서 토글을 켜면
  다크 종이 위에 짙은 아이콘이 남는다(§3-7 Android 그림 아래 줄).
- iOS는 보완 검증에서 확인했다: 시스템 라이트에서 카탈로그 안 토글을 켜면 상태 표시줄 글자가 흰색으로 바뀌어 다크 종이 위에서 읽힌다
  (§3-7 iOS 그림 아래 줄). 앱 코드는 상태 표시줄 스타일을 정하지 않으므로 Compose의 iOS 호스트가 정한 결과로 보이며, 원인은 확인하지 않았다.

### 3-10. 접근성

- Android `uiautomator dump`(TalkBack이 쓰는 접근성 트리):
  - 색 칩은 checkable 노드이고 선택된 칩만 checked. 각 칩 라벨("✓ Green · 녹색", "Violet · 자색" …)이 텍스트로 들어 있다.
  - 표시 설정 토글 3개는 checkable 노드(켜진 것만 checked)이고 라벨이 함께 있다.
  - 배율 스테퍼: "기도문 배율 줄이기" / "기도문 배율 키우기" / 값 "기도문 배율 100%"가 content-desc로 노출된다.
  - 트리 순서는 화면 위→아래 순서와 같다.

**Android TalkBack (보완 검증)**: 에뮬레이터에 들어 있는 TalkBack 14.2를 켜고 카탈로그를 새로 띄운 뒤, 처음 포커스(제목)에서 "다음 항목"을 75번 눌러 76개 항목을 읽게 했다.

```bash
adb shell settings put secure enabled_accessibility_services \
  com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService
adb shell settings put secure accessibility_enabled 1
# 다음 항목 = TalkBack 기본 키맵 Alt+→. adb `input`으로 넣은 Alt+→ 조합과 스와이프는 TalkBack 이동으로 처리되지 않아,
# 에뮬레이터 키보드 장치("qwerty2", 번호는 `getevent -i`로 확인)에 커널 이벤트로 넣었다(adb root 필요)
adb shell 'K=/dev/input/event12; sendevent $K 1 56 1; sendevent $K 0 0 0; sendevent $K 1 106 1; sendevent $K 0 0 0;
           sendevent $K 1 106 0; sendevent $K 0 0 0; sendevent $K 1 56 0; sendevent $K 0 0 0'
```

낭독 문장은 TalkBack 로그 단계를 verbose로 올려(TalkBack 설정 파일에 `pref_log_level=2`, 끝난 뒤 지움) logcat의 `Actors: act() … text="…"`에서 읽었다.
음성은 듣지 않았다(기기 언어 en-US, TTS 음성 en-US). 처음 열 때 포커스는 제목에 놓인다. 76개 중 앞부분:

| 순서 | TalkBack이 읽은 문장 |
|---|---|
| 1 | Oratio 디자인 카탈로그. Heading |
| 2–4 | 안내 캡션 → "현재 색: Green · 녹색" → "라이트 · 기본 대비 · 기도문 배율 100% · 줄바꿈 보정 켜짐" |
| 5 | 전례색 accent. Heading |
| 6 | Selected. ✓ Green · 녹색. Radio button. 1 of 5. In list. 5 items |
| 7–10 | Not selected. Violet · 자색. Radio button. 2 of 5 … Not selected. Red · 홍색. Radio button. 5 of 5 |
| 11 | 표시 설정. Heading. Out of list |
| 12–14 | 꺼짐. 다크 모드 (밤 기도). Switch / 꺼짐. 고대비 모드. Switch / 켜짐. 줄바꿈 보정 (U+2060). Switch |
| 16–18 | 기도문 배율 줄이기. −. Button / 기도문 배율 100% / 기도문 배율 키우기. +. Button |
| 21–27 | 견본 한 줄씩: "paper · 배경. #FAF7F0 · paper 대비 1.00:1" … "inkSubtle · 비활성·경계 전용 (텍스트 금지). #8A8075 · paper 대비 3.62:1" |
| 30–34 | accent 카드 한 장씩: "Green · 녹색 (현재). onAccent 6.22:1. … accent #2F6B4A · container #E3EFE6 · onAccent #FFFDF8" … Red |
| 35–70 | 타이포그래피 견본(이름 → 예문), 굵기 카드 5줄, 줄바꿈 비교 캡션·문단(보정 전/후 모두 원문), 긴 어절 |

- 색 칩·견본의 라벨이 모두 읽히고, 선택 상태(Selected/Not selected)와 위치(1 of 5)가 함께 나온다. 스위치는 상태를 한 번만 읽는다.
- 포커스 순서는 화면 위→아래, 칩은 왼쪽→오른쪽·윗줄→아랫줄이다. 이동하는 동안 TalkBack이 화면을 자동으로 스크롤했다(중간 스크린샷으로 확인).
- 낭독 문장 76개에 U+2060이 0개다.
- 발견: −/+ 버튼은 설명 뒤에 기호도 읽는다("기도문 배율 줄이기. −. Button"). 버튼 안 기호 텍스트가 버튼 노드에 합쳐지기 때문이다
  (`CatalogParts.kt` `StepButton`). 선택된 칩도 "Selected" 뒤에 보이는 ✓를 함께 읽는다(`AccentChip`).
  카탈로그(검증용 하네스) 문제라 이번 브랜치에서는 고치지 않고 §6에 남긴다.
- 끝난 뒤 TalkBack을 끄고(`enabled_accessibility_services` 삭제, `accessibility_enabled 0`) 로그 설정을 지우고 `adb unroot`했다.

**iOS (보완 검증, 대체 수단)**: iOS 시뮬레이터에는 VoiceOver가 없다. §3-3의 UI 테스트가 남긴 접근성 스냅샷(`app.debugDescription`,
VoiceOver와 Accessibility Inspector가 읽는 것과 같은 UIAccessibility 트리)으로 다음을 확인했다.

- 색 칩 5개는 `Button`이고 라벨은 "✓ Green · 녹색", "Violet · 자색" …, 선택된 칩만 `Selected` 특성이 있다.
- 표시 설정 3개는 `Switch`, 라벨은 "다크 모드 (밤 기도)", 값은 "꺼짐"/"켜짐"으로 한 번씩만 들어 있다.
- 견본 줄은 화면에 들어오면 한 요소로 합쳐진 라벨을 갖는다(예: "paper · 배경, #FAF7F0 · paper 대비 1.00:1",
  "Green · 녹색 (현재), onAccent 6.22:1, …"). 요소 순서는 화면 위→아래, 칩은 왼쪽→오른쪽이다.
- −/+ 버튼 라벨은 "기도문 배율 줄이기, −"로 Android와 같은 이유로 기호가 붙는다.
- 남은 것: 실기기 VoiceOver의 실제 낭독·스와이프 순서, 또는 Mac Accessibility Inspector로 보는 확인은 사람이 해야 한다 → §1 완료 조건 2.

### 3-11. 앱 크기 → §4

## 4. 앱 크기

| 산출물 | 이번 브랜치 (`5bda520`) | 통합 직전 (`883650a`, 같은 명령) | 골격 (scaffold) |
|---|---|---|---|
| debug APK (`:androidApp:clean :androidApp:assembleDebug`) | **18,591,992 B** | 18,608,376 B | 9,486,121 B |
| iOS debug `Oratio.app` (`du -sk`, 위 xcodebuild 명령) | **60,616 KB** | 54,276 KB | 약 41 MB |
| └ `Oratio.debug.dylib` | 49,090,640 B | 42,600,336 B | — |

- 통합 직전 값은 `git archive 883650a`로 커밋을 임시 폴더에 풀어 같은 명령으로 빌드해 쟀다.
- APK: 통합 전후 차이는 −16 KiB로 의미 있는 변화가 없다. debug APK는 R8 없이 라이브러리 dex를 모두 담으므로 App()이 무엇을 쓰든 크기가 거의 같다.
- iOS: +6,340 KB. `App()`이 이제 `DesignCatalog`와 `LiturgicalCalendar`를 부르므로, 전에는 Kotlin/Native가 빼 버리던 카탈로그·엔진·kotlinx-datetime 코드가
  링크된다(dylib +6.5 MB). 폰트는 그 전부터 들어 있었다.
- 폰트 기여분(`core/designsystem/FONTS.md`): 번들 합계 12,774,232 B. APK 안에서는 deflate로 9,033,775 B,
  iOS .app에는 압축 없이 들어간다. scaffold → 폰트 추가(통합 직전 `883650a`) 시 debug APK 9,486,121 B → 18,608,376 B, 이 브랜치는 18,591,992 B(위 표).
- 빈 CMP 앱 약 50 MB라는 외부 보고와 비교하면 debug .app 60.6 MB 중 약 12.8 MB가 폰트다. 출시 판단에는 release 빌드·IPA(다운로드) 크기를 따로 재야 한다(§6).

## 5. 알려진 경고

| 출처 | 내용 | 판단 |
|---|---|---|
| Gradle 구성 단계(모든 빌드) | `:core:liturgy` — "The 'commonTest' source directory exists, but android host tests are not enabled" | 의도된 구성. liturgy 테스트는 `jvm()` 타깃에서 돈다. 필요하면 `android.sync.suppressAgpWarnings=GENERIC`로 숨길 수 있으나 그대로 둠 |
| Xcode ld | `object file (…/Shared.framework/Shared[1553](libicu.icudtl_dat.o)) was built for newer 'iOS-simulator' version (18.5) than being linked (16.0)` | Compose(Skiko)의 ICU 데이터 객체가 배포 대상 16.0보다 높은 버전으로 빌드됨. 시뮬레이터 실행에는 영향 없음. 실기기·release에서 다시 확인 |
| Xcode appintentsmetadataprocessor | `Metadata extraction skipped. No AppIntents.framework dependency found.` | 무해(App Intents 미사용) |
| Xcode note | Run script 'Compile Kotlin Framework' will be run during every build | 위저드 기본값. Kotlin 프레임워크 증분 판단은 Gradle이 한다 |
| Kotlin 컴파일 | 이번 실행 로그에서 `w:` 경고 없음 | 대부분의 모듈은 빌드 캐시에서 복원됐고, 새로 컴파일된 `:shared`·`:androidApp`에서 경고 없음 |

## 6. 남은 문제와 후속

1. ~~**카탈로그 안 다크 토글 ↔ 시스템 바**~~ — **해소(P0 1단계)**: 테마 설정이 `core:data` 설정 저장소로 올라갔고 `SystemBarsEffect`가 앱 테마로 바를 정한다([04-architecture.md](04-architecture.md) §5-5, 오늘 화면 라이트·다크 [08-f1-verification.md](08-f1-verification.md) §3-3). 원래 내용: 토글 상태가 호스트에 닿지 않는다(Android에서 아이콘이 안 보임. iOS는 지금도 따라 바뀜).
   다음 단계에서 테마 설정을 `shared`로 올리면(설정 저장소) Android는 그 값으로 `SystemBarStyle`을, iOS는 상태 표시줄 스타일을 명시적으로 정한다.
2. **시스템 테마 변경 시 카탈로그 상태**: `key(isSystemInDarkTheme())`의 대가. Android는 시스템 설정별로 상태가 따로 남아 돌아오면 되살아나고,
   iOS는 바꿀 때마다 처음 값이다(§3-9). 제품 화면은 저장된 설정 하나를 쓰므로 해당 없음.
3. ~~**날짜는 실행할 때 한 번만 읽는다**~~ — **해소(P0 1단계)**: `TodayProvider`가 자정·기도일 경계에 정확히, 최대 60초마다, 앱 복귀 때 즉시 갱신한다. 자정·03:00 전환과 기기 시계 변경을 재시작 없이 확인([08](08-f1-verification.md) §3-4~3-7). 원래 내용: 앱을 켠 채 자정을 넘기면 다시 실행할 때까지 전날 accent가 남는다. F1(오늘 화면)에서 날짜 변경·시간대 변경을 구독한다.
4. ~~**기념일·축일 테마 규칙**~~ — **해소(P0 1단계)**: `themeAccent`가 등급 규칙(`rank.isFeastOrHigher`면 그날 색, 아니면 `seasonColor`)을 쓴다. 2026-09-20 Red, 05-29 Green(헤더 홍색) 등 테스트와 기기 확인([08](08-f1-verification.md) §3-1·§3-10). 원래 내용: 골격 엔진은 전례일(celebration)을 내지 않으므로 테마는 `day.color` 그대로다. 다음 단계에서 기념일은 시기 색(`seasonColor`)을
   유지하고 대축일·축일은 자기 색을 쓴다([03-design-system.md](03-design-system.md) §3-3, [04-architecture.md](04-architecture.md) §7-5).
   예: 2026-09-20 한국 순교자 대축일은 지금은 Green, 다음 단계에서 Red가 되어야 한다.
5. **iOS 스크린 리더 사람 확인 (완료 조건)** — 남음. F1 오늘 화면도 같은 확인이 필요하다([08](08-f1-verification.md) §1): 실기기 VoiceOver 낭독·스와이프 순서 또는 Accessibility Inspector. Android TalkBack은 로그로 확인했지만
   음성(한국어 TTS 발음)은 듣지 않았다 — 한국어 기기에서 들어 보는 것도 같이 한다.
6. **iOS UI 자동화를 저장소에 두기** — 남음(F1 검증도 임시 XCUITest로 했다, [08](08-f1-verification.md) §3-11): 이번 iOS 조작은 커밋하지 않은 임시 UI 테스트 프로젝트로 했다(§3-3). 제품 화면이 생기면
   iosApp에 UI 테스트 타깃을 정식으로 추가해 같은 검증을 반복 가능하게 한다.
7. ~~**카탈로그 −/+ 버튼·선택 칩의 기호 낭독**~~ — **해소(P0 1단계)**: 디자인 시스템 컴포넌트가 보이는 기호(✓·−·+)를 낭독에서 뺀다(docs/03 §6 공통 규칙). 오늘 화면 TalkBack 로그에서 체크 항목은 "완료됨. 삼종기도. Check box"로 기호 없이 읽힌다([08](08-f1-verification.md) §3-11). 원래 내용: "기도문 배율 줄이기. −", "Selected. ✓ Green · 녹색"처럼 보이는 기호까지 읽힌다(§3-10).
   `feat/core-designsystem`의 `StepButton`·`AccentChip`에서 기호 텍스트를 semantics에서 빼면 된다(제품 컴포넌트를 만들 때 같은 규칙 적용).
8. **Dynamic Type 실시간 반영**: 시뮬레이터에서 글자 크기 변경이 실행 중인 앱에 바로 반영되지 않았다(재실행 후 반영). 실기기에서 다시 확인한다.
9. **Android font_scale 2.0 상태 표시줄 겹침** — 남음(F1에서도 같은 현상, [08](08-f1-verification.md) §3-9): 시스템 시계 글자가 상태 표시줄 높이를 넘는 시스템 UI 동작. 앱 조치 없음.
10. **ICU ld 경고**(§5), **release 빌드·IPA 크기 측정**: 출시 준비 단계에서.
11. 엔진 쪽 이월 항목(이번 브랜치 범위 밖): 성토요일 색은 임시값 자색, 장미색은 엔진이 내지 않음, CBCK 2026 픽스처는 사람 대조 전.

## 7. 정리 상태

검증이 끝난 뒤 기기를 원래대로 돌렸다: 에뮬레이터 `font_scale 1.0`, `cmd uimode night no`, `auto_time 1`(시계 = 호스트),
시뮬레이터 `appearance light`, `content_size large`. 최종 빌드를 두 기기에 다시 설치한 뒤 에뮬레이터·시뮬레이터를 종료하고 Gradle 데몬을 멈췄다.

보완 검증 뒤에도 같은 상태로 돌렸다. 추가로 TalkBack을 끄고(`enabled_accessibility_services` 삭제, `accessibility_enabled 0`)
TalkBack 로그 설정을 지웠으며 `adb unroot`했다. 두 기기에는 `f2c5bcd` 빌드(앱 코드는 `5bda520`와 같음)가 설치된 채로 종료했다.

2차 보완(`e816a75` 빌드)과 독립 검증 3회차가 끝난 뒤 2026-10-03 03:50에 두 기기를 다시 켜서 상태를 확인했다: 에뮬레이터 `font_scale 1.0`, `Night mode: no`, `auto_time 1`,
접근성 서비스 없음(`accessibility_enabled 0`), adb 비루트(uid 2000), 앱 설치 시각 03:40. 시뮬레이터 `appearance light`, `content_size large`, 앱 설치됨. 확인 후 두 기기를 종료했다.
