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
- [ ] 부활절(Meeus/Jones/Butcher), 이동 축일, 시기 판정, 전례색
- [ ] 2024~2027 픽스처 테스트 (CBCK 2026 발표값 포함)
- [ ] `jvmTest`가 테스트를 실제로 실행하는지 확인 — `core/liturgy/build/test-results/jvmTest/*.xml`의 테스트 수 > 0
  (`BUILD SUCCESSFUL`만으로는 부족: 테스트 소스가 없으면 `NO-SOURCE`로도 통과한다)

### 5. core:designsystem (`feat/core-designsystem`)
- [ ] 색 토큰(라이트·다크, 전례색 5종), 폰트 번들(Noto Serif KR, Pretendard)
- [ ] `OratioTheme`, Spacing·Shape
- [ ] 대비 4.5:1 테스트, 한국어 어절 줄바꿈 유틸(U+2060) + 테스트
- [ ] 디자인 카탈로그 화면(검증용)

### 6. 통합·검증 (`feat/skeleton-integration`)
- [ ] `App()` = 오늘의 시기 색 → OratioTheme → 카탈로그
- [ ] Android·iOS 실행, 스크린샷, 한글 줄바꿈·폰트·테마·배율 확인
- [ ] 앱 크기 기록, README 빌드 방법
- [ ] 리뷰 섹션 작성

## 리뷰
(통합 단계에서 작성)
