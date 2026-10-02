# Oratio POC — 작업 체크리스트

- 기준 계획: `~/.claude/plans/spicy-wishing-rainbow.md` 6장(실행 단계)·7장(검증)
- 이번 범위: **문서 + 빌드되는 KMP 골격**(디자인 토큰·테마·검증용 카탈로그). 제품 화면(P0 F1~F8)은 다음 단계.
- 패키지·번들 ID: `io.github.sooppark.oratio` (첫 스토어 업로드 전까지 변경 가능)

## 브랜치·PR 구성 (리뷰 편의를 위해 스택 구조)
| 브랜치 | PR 대상 | 내용 |
|---|---|---|
| `docs/poc-plan` | `main` | docs/01~05 (리서치, 제품, 디자인 시스템, 아키텍처, CBCK 신청서 초안) |
| `feat/kmp-scaffold` | `main` | 이 체크리스트, Gradle·모듈 골격, androidApp/iosApp 진입점 |
| `feat/core-liturgy` | `feat/kmp-scaffold` | 전례 시기·전례색 엔진 + 테스트 |
| `feat/core-designsystem` | `feat/core-liturgy` | 토큰, OratioTheme, 폰트, 대비·줄바꿈 테스트, 카탈로그 화면 |
| `feat/skeleton-integration` | `feat/core-designsystem` | App() 연결, 양 플랫폼 실행 검증 기록 |

병합 순서: docs(아무 때나) / scaffold → liturgy → designsystem → integration

## 체크리스트
### 1. 준비
- [x] 브랜치·워크트리 생성
- [x] 이 체크리스트 작성

### 2. 문서 (`docs/poc-plan`)
- [ ] `docs/01-research.md` — 국내·해외 앱 비교, 리뷰 인용, 불만·기회, 라이선스, 통계, 출처
- [ ] `docs/02-product.md` — 포지셔닝, 페르소나, 차별화, 정보 구조, 기능 리스트(P0 수용 기준), 검증 설계, 로드맵, 리스크
- [ ] `docs/03-design-system.md` — 원칙, 토큰, 전례 테마 규칙, 타이포, 컴포넌트 명세, 접근성 기준
- [ ] `docs/04-architecture.md` — 툴체인, 모듈, 라이브러리, 플랫폼 연동, 전례력 엔진 명세, 데이터·프라이버시
  - 골격과 맞출 것: compileSdk **37**(CMP 1.12 AAR 요구) · targetSdk 36, KMP 모듈 DSL은 `kotlin { android { … } }`,
    iOS 검증 명령의 destination은 `platform=iOS Simulator,name=iPhone 16,OS=18.5` 또는 `generic/platform=iOS Simulator`
    (OS를 빼면 `OS:latest`로 해석되어 이 머신에서 exit 70)
- [ ] `docs/05-cbck-license-request.md` — CBCK 저작권 사용 승인 신청서 초안

### 3. KMP 골격 (`feat/kmp-scaffold`)
- [x] Gradle wrapper, version catalog(Kotlin 2.4.20 / CMP 1.12.1 / AGP 9.3.1), settings
  - Gradle 9.5.1(AGP 9.3 최소 9.5.0), compileSdk **37**(CMP 1.12 AAR 요구) · targetSdk 36 · minSdk 26
- [x] 모듈: `androidApp`, `shared`, `core:designsystem`, `core:liturgy`, `iosApp`(Xcode)
  - iosApp은 kmp.jetbrains.com 위저드 산출물 기반(pbxproj 수작업 없음)
- [x] Android·iOS 빌드 및 실행 확인
  - Android: `:androidApp:assembleDebug` → Pixel_3a_API_33 실행, 자리표시 텍스트 렌더링 확인 (debug APK 9.5MB)
  - iOS: `xcodebuild … -destination 'platform=iOS Simulator,name=iPhone 16,OS=18.5'` → 실행 확인 (debug .app 41MB)
  - 테스트 경로: `:core:liturgy:allTests`(jvm + iOS sim), `:core:designsystem:allTests`(Android host + iOS sim)
    — 골격에는 테스트 소스가 없어 `NO-SOURCE`/`SKIPPED`로 통과한다(실제 실행 여부는 4·5단계에서 확인)
- [x] iosApp 공유 스킴(`xcshareddata/xcschemes/iosApp.xcscheme`) 커밋 — 스킴 자동 생성이 꺼진 환경에서도 빌드
- [x] `.gitignore`에 서명 키(`*.jks`, `*.keystore`, `keystore.properties`, `*.p12`)·배포 산출물(`*.apk`, `*.aab`, `*.ipa`) 추가
- [x] `core:liturgy`는 `kotlinx-datetime`을 `api`로 노출(공개 API가 `LocalDate`를 쓰므로 `:shared` 컴파일 클래스패스에 필요)

### 4. core:liturgy (`feat/core-liturgy`)
- [x] 부활절(Meeus/Jones/Butcher), 이동 축일, 시기 판정, 전례색
  - `LiturgicalCalendar`(1583–4099년, 범위 밖은 `IllegalArgumentException`), 시계를 읽지 않는 순수 함수.
    성목요일 백색, 성토요일 임시값 자색(`HOLY_SATURDAY_COLOR`, 감수 대상), 장미색은 내지 않음
- [x] 2024~2027 픽스처 테스트 (CBCK 2026 발표값 포함)
  - 37개 테스트 × (jvm, iosSimulatorArm64). CBCK 2026 값은 리서치 ③ 출처이며 사람 대조 전(테스트 주석에 명시)
- [x] `jvmTest`가 테스트를 실제로 실행하는지 확인 — `core/liturgy/build/test-results/jvmTest/*.xml`의 테스트 수 > 0
  (`BUILD SUCCESSFUL`만으로는 부족: 테스트 소스가 없으면 `NO-SOURCE`로도 통과한다)
  - 2026-10-03 통합 브랜치에서 결과를 지우고 `--no-build-cache`로 재실행: jvmTest XML 5개·37개, iosSimulatorArm64Test 5개·37개, 실패 0

### 5. core:designsystem (`feat/core-designsystem`)
- [x] 색 토큰(라이트·다크, 전례색 5종), 폰트 번들(Noto Serif KR, Pretendard)
  - 고대비 포함. Noto Serif KR 2종(한글 서브셋)·Pretendard 3종(원본), OFL 원문 번들 — `core/designsystem/FONTS.md`
- [x] `OratioTheme`, Spacing·Shape
- [x] 대비 4.5:1 테스트, 한국어 어절 줄바꿈 유틸(U+2060) + 테스트
  - 59개 테스트 × (androidHost, iosSimulatorArm64). `OratioText`(표시엔 U+2060, semantics엔 원문)
- [x] 디자인 카탈로그 화면(검증용)

### 6. 통합·검증 (`feat/skeleton-integration`)
- [x] `App()` = 오늘의 시기 색 → OratioTheme → 카탈로그
  - `shared`의 `LiturgicalColor.toOratioAccent()`·`themeAccent(day, pinned)`, 시계는 `App()`에서만 읽음(`2f3ff22`)
  - 2026-10-03 → Green. 에뮬레이터 날짜를 바꿔 12-25 → Gold, 04-03 → Red 확인(날짜는 자동으로 되돌림)
- [x] `:shared` 테스트 — `ThemeAccentTest` 5개 × (androidHost, iosSimulatorArm64), 실패 0(`466b5c5`)
- [x] Android 시스템 바 아이콘 대비 — 시스템 설정 기준 명시적 `SystemBarStyle` + 카탈로그를 시스템 다크에 key로 묶음(`2c4537f`).
  카탈로그 안 다크 토글은 바에 전달되지 않음(한계, docs/06 §3-9)
- [x] Android·iOS 실행, 스크린샷, 한글 줄바꿈·폰트·테마·배율 확인 — `docs/06-skeleton-verification.md`, `docs/assets/skeleton/`
  - Android: 라이트·다크, 고대비 + 배율 200%, 줄바꿈 100%·200%, font_scale 2.0(× 배율 200%), 굵기 카드
  - iOS: 라이트·다크(실행 중 전환), Dynamic Type 최대(재실행 후 반영)
  - [ ] iOS 이번 빌드로 줄바꿈 비교·굵기 카드 캡처 — 스크롤을 넣을 수단이 없어 못 함(100% 비교는 디자인 단계 캡처 재사용)
  - [ ] TalkBack·VoiceOver 실제 낭독·포커스 순서, iOS Accessibility Inspector — 하지 않음(Android 접근성 트리만 확인)
- [x] 앱 크기 기록, README 빌드 방법
  - debug APK 18,591,992 B, iOS debug .app 60,616 KB(통합 직전 54,276 KB, 차이는 카탈로그·엔진 코드 링크)
- [x] 리뷰 섹션 작성
- [ ] 두 플랫폼 스크린샷을 사용자에게 보여 확인받기(계획 §7 완료 기준)

## 리뷰
### 한 일 (`feat/skeleton-integration`)
- `App()`이 오늘 날짜(`kotlin.time.Clock` → 시스템 시간대 → `LocalDate`)로 전례일을 구하고, 그 전례색의 accent로 `DesignCatalog`를 연다.
  매핑(`toOratioAccent`, 백색 → Gold)과 `themeAccent(day, pinned)`는 `shared`에만 있고 core 모듈은 서로 모른다.
- `:shared`에 `withHostTest {}` + `commonTest`(kotlin-test)를 연결하고 매핑 테스트 5개를 추가했다.
- Android 시스템 바: 원인(시스템 설정을 따르는 바 vs 저장된 상태를 따르는 카탈로그)을 재현한 뒤, 명시적 `SystemBarStyle`(투명 바)과
  `key(isSystemInDarkTheme())`로 고쳤다. `MainActivity`는 `App()` 호스팅만 한다.
- 검증 기록 `docs/06-skeleton-verification.md`, 스크린샷 8장, README 갱신.

### 검증 근거
- `./gradlew :core:liturgy:allTests :core:designsystem:allTests :shared:allTests --no-build-cache`(결과 삭제 후): 37·59·5개 × 2타깃 = 202회, 실패 0.
- 매핑을 일부러 틀리게 바꾸면 `ThemeAccentTest` 5개 중 4개 실패 → 테스트가 실제로 검사함을 확인하고 되돌림.
- `:androidApp:clean :androidApp:assembleDebug` 2회 모두 18,591,992 B. xcodebuild `** BUILD SUCCEEDED **`, .app 60,616 KB.
- 에뮬레이터(API 33)·시뮬레이터(iOS 18.5)에 새로 설치해 스크린샷을 찍고 한 장씩 눈으로 확인했다(관찰 내용은 docs/06 §3).

### 계획과 다른 점
- 계획 §6-1의 단일 브랜치 대신 스택 브랜치 5개로 나눴다(위 표).
- iOS 줄바꿈 비교 스크린샷은 이번 빌드가 아니라 디자인 단계 캡처를 재사용했다. iOS 굵기 카드는 캡처하지 못했다.
- 접근성 행(TalkBack·VoiceOver·Accessibility Inspector)은 수행하지 않았다.
- 테마 10개 조합(5색 × 라이트/다크)을 모두 화면으로 보지는 않았다. 대비는 단위 테스트가 모든 조합을 강제한다.
- 시스템 바는 시스템 다크 설정만 따른다(카탈로그 안 토글은 core API를 늘리지 않고는 호스트에 닿지 않음). 그 대신 시스템 설정이 바뀌면 카탈로그 상태가 초기화된다.
- docs 스크린샷 중 3장은 두 화면을 나란히 붙인 합성 이미지다(파일 수를 8장으로 유지).

### 남은 문제 · 후속
- 테마 설정을 `shared`로 올려(설정 저장소) 카탈로그·제품 화면의 다크 상태로 Android `SystemBarStyle`·iOS 상태 표시줄을 정한다.
- 날짜는 실행할 때 한 번 읽는다 → F1에서 날짜·시간대 변경 구독.
- 기념일은 시기 색 유지, 대축일·축일은 자기 색(엔진에 celebration·`seasonColor`가 생긴 뒤 `themeAccent` 확장).
- 스크린 리더 실사용 QA, iOS UI 자동화(XCUITest 타깃) 검토, 시뮬레이터 Dynamic Type 실시간 미반영의 실기기 확인.
- Xcode ld 경고(ICU 객체 18.5 vs 배포 대상 16.0), release 빌드·IPA 크기 측정은 출시 준비 단계에서.
- CBCK 2026 픽스처 사람 대조, 성토요일 색 감수(엔진 이월 항목).
