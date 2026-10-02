# 06. 골격 검증 기록

> 목적: KMP 골격(shared · core:designsystem · core:liturgy + Android·iOS 진입점)이 실제로 맞물려 빌드·실행되는지,
> 계획 §7(= [04-architecture.md](04-architecture.md) §11) 표의 항목별로 **실행한 명령과 실제로 본 결과**를 남긴다.
>
> - 검증일: 2026-10-03 · 브랜치 `feat/skeleton-integration` · 검증 대상 코드 커밋 `2c4537f`
> - 01~05 문서는 docs PR(`docs/poc-plan`)로 들어온다. 그 전에는 이 문서의 01~05 링크가 열리지 않는다.
> - 스크린샷은 `assets/skeleton/`에 `sips -Z 1200`으로 줄여 담았다(긴 변 1200px). 원본은 커밋하지 않았다.

## 1. 요약

| 항목 | 판정 | 한 줄 결과 |
|---|---|---|
| 단위 테스트 | 통과 | 3개 모듈 101개 테스트 × 2타깃 = 202회 실행, 실패 0 (XML 집계) |
| Android 빌드·실행 | 통과 | debug APK 18,591,992 B, 에뮬레이터에서 카탈로그 실행·스크린샷 |
| iOS 빌드·실행 | 통과 | `** BUILD SUCCEEDED **`, debug .app 60,616 KB, 시뮬레이터 실행·스크린샷 |
| 오늘의 전례색 연결 | 통과 | 2026-10-03 → Green. 에뮬레이터 날짜를 바꾸면 12-25 → Gold, 04-03 → Red |
| 한글 줄바꿈 (핵심) | Android 통과 · iOS 부분 | Android 100%·200%·글꼴 2.0×배율 200%에서 어절 단위. iOS는 100% 비교 스크린샷만(디자인 단계 캡처 재사용) |
| 폰트 | Android 통과 · iOS 부분 | Android에서 5종 굵기 구분. iOS 굵기 카드는 이번 실행에서 캡처하지 못함 |
| 테마 | 부분 | 본 조합: Green 라이트·다크(양 플랫폼), Gold·Red 라이트, Green 고대비. 10개 조합 전체를 눈으로 보지는 않음(대비는 테스트로 강제) |
| 시스템 바 | 통과(한계 있음) | 시스템 라이트·다크와 실행 중 전환 모두 아이콘이 읽힘. 카탈로그 안 다크 토글은 바 아이콘에 전달되지 않음 |
| 시스템 글꼴 최대 | 통과 | Android font_scale 2.0, iOS AX 최대에서 앱 콘텐츠 잘림 없음 |
| 접근성 | 미완 | Android 접근성 트리만 확인. TalkBack·VoiceOver 실제 낭독, Accessibility Inspector는 하지 않음 |
| 앱 크기 | 기록 | 아래 §4 |

완료 기준(계획 §7)의 마지막 조건 "두 플랫폼 스크린샷을 사용자에게 보여 확인받는다"는 아직 남아 있다.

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
`build/test-results/*/*.xml`을 집계한 결과:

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
- Android 200%(고대비): 보정 전은 창문/을, 내/려놓고, 너그/럽게, 있/기를로 끊기고, 보정 후는 "저녁 바람이 / 창문을 두드리면 …"처럼 공백에서 끊긴다.
- Android 시스템 글꼴 2.0 × 기도문 배율 200%: 보정 후 문단은 공백에서만 끊기고, 긴 어절 견본은 카드 안에서 글자 단위로 줄을 바꾸며
  오른쪽으로 넘치거나 잘리지 않았다(§3-8 오른쪽 그림).
- 카탈로그 UI 문구(OratioText)도 본 화면 모두에서 공백에서만 끊겼다(예: "자리표시 / 문장입니다.", "보정 / 켜짐").
- Android 접근성 트리(`uiautomator dump`, 4개 화면)의 텍스트에 U+2060이 0개 → semantics에는 원문이 들어간다.

![iOS 줄바꿈 비교 100%](assets/skeleton/ios-linebreak-100.png)

- iOS 100%: **이번 실행의 캡처가 아니다.** 디자인 시스템 단계(2026-10-03 00:21, 같은 시뮬레이터)에 임시 화면으로 찍은 것을 재사용했다.
  시뮬레이터에서 스크롤을 스크립트로 넣을 수단(XCUITest 타깃, idb 등)이 없어 이번 빌드의 카탈로그를 줄바꿈 섹션까지 내리지 못했다.
  그림에서 보정 전은 "고/마웠던"에서 끊기고, 보정 후는 공백에서만 끊긴다.
- iOS 200%: 디자인 단계 샘플은 차이를 가려내지 못했고, 이번 실행에서도 확인하지 못했다(§6).
- 이번 빌드의 iOS 카탈로그 상단 UI 문구는 기본 글자 크기와 Dynamic Type 최대 모두에서 공백에서만 끊겼다
  (예: "Oratio 디자인 / 카탈로그", "아니며, / 예문은", "기도문 / 배율 100%").

### 3-6. 폰트

- Android: "굵기 확인" 카드에서 Serif Regular / SemiBold, Sans Regular / Medium / SemiBold 다섯 줄의 굵기가 서로 구분된다(스크린샷 `android-fonts.png`, 커밋하지 않음).
  타이포 견본의 크기 표기(prayerBody 20/34 → 배율 200%에서 40.0/68.0sp)도 화면에서 확인했다.
- iOS: 상단 화면에서 제목(Sans SemiBold)과 본문(Sans Regular)의 굵기 차이는 보인다. 5종 굵기 카드는 스크롤 수단이 없어 이번 실행에서 캡처하지 못했다.
- 폰트 서브셋·라이선스·없는 글리프는 `core/designsystem/FONTS.md`.

### 3-7. 테마 · 고대비 · 기도문 배율

![Android 고대비 + 기도문 배율 200%](assets/skeleton/android-hc-200.png)

- 고대비 토글을 켜고 기도문 배율을 200%까지 올린 뒤(헤더: "라이트 · 고대비 · 기도문 배율 200% · 줄바꿈 보정 켜짐") 타이포그래피 섹션으로 내렸다.
  prayerDisplay 56.0/80.0sp, prayerBody 40.0/68.0sp로 커졌고, UI 스타일(캡션)은 그대로다. 줄은 공백에서만 바뀐다.
- 이번 실행에서 눈으로 본 accent·모드 조합: Green 라이트·다크(양 플랫폼), Green 고대비(Android), Gold·Red 라이트(Android, 날짜 변경).
  Violet·Rose와 나머지 다크·고대비 조합은 이번에 화면으로 보지 않았다. 모든 조합의 텍스트 대비 4.5:1은
  `:core:designsystem`의 대비 테스트(ContrastMatrixTest 등)가 강제한다.
- 카탈로그 안 다크 토글을 켜면 종이는 다크로 바뀌지만 Android 시스템 바 아이콘은 짙은 색 그대로라 거의 보이지 않았다(아래 §3-9 한계).

### 3-8. 시스템 글꼴 최대

![Android font_scale 2.0](assets/skeleton/android-fontscale-max.png)

- 왼쪽: `adb shell settings put system font_scale 2.0` 후 재실행한 상단. 칩은 한 줄에 하나·둘씩 다시 배치되고 글자가 잘리지 않는다.
  상태 표시줄 시계("1:12")는 시스템 UI가 키운 글자라 위쪽이 잘려 보인다(앱과 무관).
  스크롤하면 시스템 시계 글자가 상태 표시줄 높이(66px)를 넘어 그 아래로 지나가는 앱 콘텐츠와 겹쳐 보인다.
  앱 콘텐츠 자체는 상태 표시줄 inset(66px)에서 정확히 잘린다(확대해 확인).
- 오른쪽: 글꼴 2.0 × 기도문 배율 200%의 보정 후 문단. 공백에서만 줄이 바뀌고 넘침이 없다.
- 끝난 뒤 `font_scale 1.0`으로 되돌렸다.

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
  - `App()`: 카탈로그를 `key(isSystemInDarkTheme())`로 감쌌다. 시스템 설정이 바뀌면 카탈로그가 그 테마로 새로 시작해 바 아이콘과 어긋나지 않는다.
    대신 그때 accent 선택·배율·스크롤 위치도 처음 값으로 돌아간다(검증용 하네스라 받아들임).
- 확인: 시스템 라이트로 첫 실행, 실행 중 다크 전환, 다시 라이트 전환 — Android 세 경우 모두 아이콘이 읽혔다. iOS도 실행 중 라이트↔다크 전환에서 상태 표시줄이 읽혔다.
- **한계**: 카탈로그 안 다크 토글은 `DesignCatalog` 내부 상태라 Activity에 전달되지 않는다. 시스템 라이트에서 토글을 켜면
  다크 종이 위에 짙은 아이콘이 남는다(Android에서 확인). iOS도 구조가 같아 같은 현상이 예상되지만 입력 도구가 없어 확인하지 못했다.

### 3-10. 접근성

- Android `uiautomator dump`(TalkBack이 쓰는 접근성 트리):
  - 색 칩은 checkable 노드이고 선택된 칩만 checked. 각 칩 라벨("✓ Green · 녹색", "Violet · 자색" …)이 텍스트로 들어 있다.
  - 표시 설정 토글 3개는 checkable 노드(켜진 것만 checked)이고 라벨이 함께 있다.
  - 배율 스테퍼: "기도문 배율 줄이기" / "기도문 배율 키우기" / 값 "기도문 배율 100%"가 content-desc로 노출된다.
  - 트리 순서는 화면 위→아래 순서와 같다.
- 하지 않은 것: TalkBack·VoiceOver를 켜고 실제로 읽히는 문장과 포커스 이동 확인, iOS Accessibility Inspector. → §6 남은 문제.

### 3-11. 앱 크기 → §4

## 4. 앱 크기

| 산출물 | 이번 브랜치 (`2c4537f`) | 통합 직전 (`96d366e`, 같은 명령) | 골격 (scaffold) |
|---|---|---|---|
| debug APK (`:androidApp:clean :androidApp:assembleDebug`) | **18,591,992 B** | 18,608,376 B | 9,486,121 B |
| iOS debug `Oratio.app` (`du -sk`, 위 xcodebuild 명령) | **60,616 KB** | 54,276 KB | 약 41 MB |
| └ `Oratio.debug.dylib` | 49,090,640 B | 42,600,336 B | — |

- 통합 직전 값은 `git archive 96d366e`로 커밋을 임시 폴더에 풀어 같은 명령으로 빌드해 쟀다.
- APK: 통합 전후 차이는 −16 KiB로 의미 있는 변화가 없다. debug APK는 R8 없이 라이브러리 dex를 모두 담으므로 App()이 무엇을 쓰든 크기가 거의 같다.
- iOS: +6,340 KB. `App()`이 이제 `DesignCatalog`와 `LiturgicalCalendar`를 부르므로, 전에는 Kotlin/Native가 빼 버리던 카탈로그·엔진·kotlinx-datetime 코드가
  링크된다(dylib +6.5 MB). 폰트는 그 전부터 들어 있었다.
- 폰트 기여분(`core/designsystem/FONTS.md`): 번들 합계 12,774,232 B. APK 안에서는 deflate로 9,033,775 B,
  iOS .app에는 압축 없이 들어간다. scaffold → 폰트 추가 시 debug APK 9,486,121 B → 18,591,992 B.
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

1. **카탈로그 안 다크 토글 ↔ 시스템 바**: 토글 상태가 호스트에 닿지 않는다. 다음 단계에서 테마 설정을 `shared`로 올리면(설정 저장소)
   Android는 그 값으로 `SystemBarStyle`을, iOS는 상태 표시줄 스타일을 정한다.
2. **시스템 테마 변경 시 카탈로그 상태 초기화**: `key(isSystemInDarkTheme())`의 대가. 제품 화면은 저장된 설정을 쓰므로 해당 없음.
3. **날짜는 실행할 때 한 번만 읽는다**: 앱을 켠 채 자정을 넘기면 다시 실행할 때까지 전날 accent가 남는다. F1(오늘 화면)에서 날짜 변경·시간대 변경을 구독한다.
4. **기념일·축일 테마 규칙**: 골격 엔진은 전례일(celebration)을 내지 않으므로 테마는 `day.color` 그대로다. 다음 단계에서 기념일은 시기 색(`seasonColor`)을
   유지하고 대축일·축일은 자기 색을 쓴다([03-design-system.md](03-design-system.md) §3-3, [04-architecture.md](04-architecture.md) §7-5).
   예: 2026-09-20 한국 순교자 대축일은 지금은 Green, 다음 단계에서 Red가 되어야 한다.
5. **스크린 리더 실사용 확인**: TalkBack·VoiceOver 낭독과 포커스 순서, iOS Accessibility Inspector를 사람이 확인해야 한다.
6. **iOS 자동 스크롤 수단 없음**: 이번 빌드로 iOS 줄바꿈 비교(100%·200%)와 굵기 카드를 캡처하지 못했다. 수동으로 확인하거나 XCUITest 타깃을 추가한다.
7. **Dynamic Type 실시간 반영**: 시뮬레이터에서 글자 크기 변경이 실행 중인 앱에 바로 반영되지 않았다(재실행 후 반영). 실기기에서 다시 확인한다.
8. **Android font_scale 2.0 상태 표시줄 겹침**: 시스템 시계 글자가 상태 표시줄 높이를 넘는 시스템 UI 동작. 앱 조치 없음.
9. **ICU ld 경고**(§5), **release 빌드·IPA 크기 측정**: 출시 준비 단계에서.
10. 엔진 쪽 이월 항목(이번 브랜치 범위 밖): 성토요일 색은 임시값 자색, 장미색은 엔진이 내지 않음, CBCK 2026 픽스처는 사람 대조 전.

## 7. 정리 상태

검증이 끝난 뒤 기기를 원래대로 돌렸다: 에뮬레이터 `font_scale 1.0`, `cmd uimode night no`, `auto_time 1`(시계 = 호스트),
시뮬레이터 `appearance light`, `content_size large`. 최종 빌드를 두 기기에 다시 설치한 뒤 에뮬레이터·시뮬레이터를 종료하고 Gradle 데몬을 멈췄다.
