# Oratio — 작업 체크리스트

# 현재 상태 — 2026-12-24 (새 세션은 여기부터)

- **main**: P0 1단계(앱 기반·F1 오늘), JDK 21, 기도 탭, F2 묵주기도, F3 54일·9일기도, Compose 규칙·Preview, MVI 전환,
  주석 한국어·given-when-then, 기도 목록·기도문 상세와 가독성, 나 탭 설정, 오늘의 한 말씀, 앱 ID·이름·아이콘,
  Serene Tech 디자인 개편, F5 알림이 모두 병합되어 있다(squash, 마지막은 PR #31).
  기도문 본문(`feat/prayer-texts`)은 PR로 올렸다. 테스트 1241개(README 표, `scripts/test-counts.sh`). 작업 규칙은 저장소 루트 `CLAUDE.md`, 교훈은 `tasks/lessons.md`.
- **다음 기능**: F4 영적 예물(사용자가 Supabase 프로젝트를 만들어야 함) → F6·F7 → F8(분석 도구 선택 필요). 시작 전에 계획을 세워 사용자 확인을 받는다.
- **기도문 본문(번들)**: 15개 모두 오래된 라틴어 원문을 직접 옮긴 본문이 들어 있다(`licenseStatus: translated`, 2026-12-24). 원문·검증은 docs/12.
- **공식 기도문 본문(로컬, git 제외)**: 로컬 본문이 번들 본문을 덮어쓴다. 사용자가 `content/prayers.local.txt`에 붙여 넣고 `python3 tools/prayers/txt2json.py`로
  `shared/src/commonMain/composeResources/files/prayers.local.json`을 만든다(README "기도문 본문 채우기").
  저장소에 CBCK 본문을 넣지 않는다 — Claude가 본문을 직접 쓰거나 웹에서 옮겨 적지 않는다(저작권·정확성, 2026-10-10 결정).
- **기기**: 실기기는 Galaxy S25(SM-S931N, USB), Android 에뮬레이터는 Pixel 3a API 33, iOS는 iPhone 16(iOS 18.5) 시뮬레이터로 확인해 왔다.
  개편 전 화면 스크린샷은 저장소 밖 `../Oratio-screenshots/2026-10-10/`에 있다(기도 상세에 사용자가 붙여 넣은 본문이 보여서 저장소에 넣지 않는다). 개편 뒤 화면은 `docs/assets/redesign/`.
- **바로 할 수 있는 정리**: Compose UI 규칙(`CLAUDE.md`, docs/03 §9, 2026-10-05) 적용.
  - [x] `app/ScrollingScreen`(모든 화면의 틀)과 `feature/pray/PrayFeatureCard`(F2·F3 카드)를 `core:designsystem`으로 옮긴다.
    - 증거: `OratioScrollingScreen`·`OratioFeatureCard`(+ 두 기능에 같은 모양이 따로 있던 `OratioSection`·`OratioChipGroup`, 도메인 모르는 `OratioNumberField`·`OratioTextArea`)로 옮김, `allTests` 941개 그대로 통과(0 실패), `:androidApp:assembleDebug`·`linkDebugFrameworkIosSimulatorArm64` 성공. 기능 전용 조각을 남긴 이유는 docs/03 §9-3.
  - [x] 나머지 화면·컴포넌트에 `@Preview`를 단다.
    - 증거: `core:designsystem` 컴포넌트와 `shared/feature` 모든 화면 파일 아래쪽에 `private` Preview(`grep -rc '@Preview'`로 파일별 개수). Android Studio 렌더링은 사용자가 확인한다(헤드리스 환경이라 렌더링은 못 봤고, 두 플랫폼 컴파일만 확인).
  - [x] 모든 화면을 MVI 한 가지 구조로 맞춘다(`refactor/mvi`, docs/04 §2-7, `CLAUDE.md` "Compose UI 규칙").
    - 내용: `shared/app/mvi/`의 `MviViewModel<S, I, E>`·`NoEffect`·`CollectEffects`. 화면 9개(오늘·나·묵주기도 시작/기도/기도 탭 카드·54일기도 목록/양식/상세/지향 메모)가 `XxxScreen(state, onIntent)`·`XxxIntent`·`XxxEffect`로 바뀌고, `XxxActions`·콜백 목록·ViewModel 공개 메서드는 없어졌다. 정적 화면 3개(라이선스·디자인 카탈로그·함께)는 콜백 그대로(이유는 docs/04 §2-7).
    - 증거: 결과 삭제 후 `allTests --no-build-cache` 971개 실패 0(941 → 971: shared 165→180 · 162→177, 타깃마다 +15 = 기반 8 + 이동 effect·쓰기 없음 등 새 테스트 7), `scripts/test-counts.sh` 일치. `:androidApp:assembleDebug`·`assembleRelease`·`:shared:linkDebugFrameworkIosSimulatorArm64` 성공. 화면 동작은 에뮬레이터·시뮬레이터에서 보지 않았다(ViewModel 테스트와 컴파일만) — 사용자 확인 대기에 올렸다.

- **기도 탭 기도 목록·기도문 상세**(`feat/prayer-list`, docs/02 §7, docs/04 §6-1): 기도 탭 홈이 "안내하며 바치는 기도"(묵주기도·54일기도 카드) 아래에 분류별 기도 목록(기본 7·때에 맞는 6·고백·청원 2)을 보이고, 줄을 누르면 기도문 상세(`PrayerDetailKey`)가 열린다.
  - [x] 디자인 시스템 `PrayerText`·`PrayerListItem`(docs/03 §6-2·§6-3), 화면 둘 MVI·Route/Screen·`@Preview`, 번들 목록 JSON(본문 0자)과 로컬 본문 병합(`prayers.local.json`, `licenseStatus: local`).
    - 증거: 결과 삭제 후 `allTests --no-build-cache` 1040개 실패 0(971 → 1040: shared 180→212·177→207, designsystem iOS 96→103), `scripts/test-counts.sh` 일치. `:androidApp:assembleDebug`·`assembleRelease`·`:shared:linkDebugFrameworkIosSimulatorArm64` 성공.
    - 로컬 파일 패키징: 자리표시 내용의 임시 `prayers.local.json`을 두고 debug APK의 `assets/composeResources/com.soo.oratio.shared.generated.resources/files/prayers.local.json`에 들어간 것, iOS 시뮬레이터 테스트에서 `Res`로 읽혀 목록에 `local`로 합쳐지는 것(임시 테스트, 커밋 안 함)을 확인한 뒤 파일을 지웠다. `git check-ignore` 통과, `git status` 깨끗.
    - 화면 동작은 에뮬레이터·시뮬레이터에서 보지 않았다(ViewModel·시맨틱스 테스트와 컴파일만) — 사용자 확인 대기에 올렸다.
  - **사용자 할 일: 기도문 본문은 사용자가 직접 붙여 넣는다.** `content/prayers.local.template.json`을 `shared/src/commonMain/composeResources/files/prayers.local.json`으로 복사해 채우고 다시 빌드한다(README "기도문 본문 채우기"). 저장소에는 본문을 넣지 않고, 이 파일이 든 빌드는 배포하지 않는다.

- **나 탭 설정 분리**(`feat/settings-screen`): 나 탭에는 오늘의 기도 체크리스트만 두고, 오른쪽 위 설정 버튼(`OratioTopBarAction` + `OratioIcon.Settings`)으로 여는 설정 화면(`SettingsKey`)에 화면 모드·테마 색·앱 정보·개발자를 옮겼다.
  - [x] 증거: 결과 삭제 후 `allTests --no-build-cache` 1042개 실패 0(1040 → 1042: shared 212→213·207→208, 설정 버튼 effect 테스트), `scripts/test-counts.sh` OK. `:androidApp:assembleDebug`·`assembleRelease`·`:shared:linkDebugFrameworkIosSimulatorArm64`·iOS 앱 빌드 성공.
  - [x] Android 에뮬레이터(Pixel 3a API 33): 나 → 설정 → 다크 전환 즉시 반영 → 오픈소스 라이선스 → 뒤로 → 뒤로 나 탭. 스크린샷 `docs/assets/settings/`.
  - iOS 시뮬레이터는 설치·실행까지만 했다(탭 조작 도구 없음) — 사용자 확인 대기.

- **오늘 탭 "오늘의 한 말씀"**(`feat/daily-word`): 전례일 머리 아래 카드에 날마다 다른 성인·교부의 말 한 줄과 출처(`OratioQuoteCard`, docs/03 §6-18). 저작권이 끝난 원문을 직접 옮긴 53줄을 달력 날짜(epoch day) 순으로 돌린다.
  - [x] 증거: 결과 삭제 후 `allTests --no-build-cache` 1050개 실패 0(1042 → 1050: shared 213→217·208→212, `DailyWordsTest` 4개), `scripts/test-counts.sh` OK. Android debug·release·iOS 프레임워크·iOS 앱 빌드 성공.
  - [x] Android 에뮬레이터·iOS 시뮬레이터 오늘 탭 스크린샷 `docs/assets/daily-word/`.
  - [x] 카드 배경: 그날 전례색의 빛 번짐(날짜로 모양이 바뀜, 고대비 모드는 없음). `QuoteGlowContrastTest`로 가장 진한 번짐 위 ink·inkMuted 4.5:1 확인(1050 → 1052), S25 실기기 확인(`android-today.png`). iOS 시뮬레이터 화면은 배경 추가 전 것이다.

- **앱 ID·패키지 변경**(`chore/package-rename`): `io.github.sooppark.oratio` → `com.soo.oratio`. Android applicationId·namespace 5개, iOS `PRODUCT_BUNDLE_IDENTIFIER`·`Shared` 프레임워크 bundleId, Kotlin 패키지·폴더 전부, Room 스키마 폴더, Compose 리소스 패키지, 문서·도구.
  - [x] 증거: `clean` 뒤 결과 삭제 `allTests --no-build-cache` 1052개 실패 0, `scripts/test-counts.sh` OK. APK 패키지 `com.soo.oratio`(aapt2), iOS 앱 `CFBundleIdentifier` `com.soo.oratio`. S25 실기기·iOS 시뮬레이터에서 새 ID로 설치·실행 확인.
  - 옛 ID 앱(`io.github.sooppark.oratio`)은 기기에 따로 남아 있다(데이터 옮기지 않음, 출시 전이라 영향 없음).

- **앱 이름·아이콘**(`feat/app-identity`): 기기에 보이는 이름 **늘기도**(Android `app_name`, iOS `CFBundleDisplayName`). 아이콘은 좁고 높은 아치 창 + 십자가(종이색 바탕, 전례 녹색), 가운데 정렬.
  - Android: 적응형 아이콘 벡터(지름 66 안전 영역 안, 0.85배), 테마 아이콘은 같은 전경. iOS: `tools/app-icon/render.swift`로 1024px 기본·다크(투명 바탕)·틴트(흰 도형) PNG.
  - 처음 고른 A안(바닥선 있음)은 크게 보니 묘비처럼 보여서, 사용자가 바닥선 없는 A-2를 골랐다.
  - [x] 증거: APK `application-label '늘기도'`(aapt2), iOS 앱 `CFBundleDisplayName 늘기도`. iOS 시뮬레이터 홈 화면·Android 에뮬레이터 앱 서랍 스크린샷 `docs/assets/app-identity/`. S25는 adb 연결이 끊겨 실기기 아이콘은 못 봤다.

- **기도 상세 가독성 1단계**(`feat/prayer-detail-readability`). 리서치(경쟁 앱 리뷰, KRDS·WCAG·NN/g)를 바탕으로 사용자가 정했다(2026-10-10).
  - 결정: 십자 표시(╋·✠)는 사제·주송자 부분이므로 `sign`을 모두 `leader`(주송)로 바꾼다. 왼쪽 칸에 기호와 글자를 같이 쓴다(○ 선창, ● 응답, ◎ 함께, ✠ 주송). 2단계("한 줄씩 기도")는 나중에 한다.
  - [x] 로컬 JSON 블록에 `lines` 배열을 받는다(`text`도 계속 받음). `leader` 종류를 추가하고, 옛 `sign`은 `leader`로 읽는다. 템플릿과 `txt2json.py`도 같이 바꿨다.
    - 로컬 파일을 새 도구로 다시 만들어 옛 파일과 비교했다. 종류 이름(`sign` → `leader`)과 줄 배열 말고는 차이가 0건이다.
  - [x] `PrayerText`
    - 기호는 Canvas로 그리고, 글자 라벨을 같이 붙였다.
    - 실효 배율이 1.5 이상이면 라벨을 글 위로 올린다.
    - 짧은 합송은 작게 그리고, 블록 사이 간격은 배율에 맞춰 늘린다.
    - (2026-12-24에 없앴다) 꺾인 줄만 1em 들여 쓴다. iOS는 줄마다 `ParagraphStyle`을 걸어야 해서 `OratioText(restLineIndent)`로 처리했다.
  - [x] 기도문 배율 1.5 이상이면 본문·응답 행간을 1.5배로 줄인다.
  - [x] 상세 화면에 화면 켜짐 유지와 "글자 작게·크게"(10%씩, 전역 `prayerScalePercent`)를 넣었다.
  - [x] 증거
    - 결과를 지우고 `allTests --no-build-cache`를 돌렸다. 1064개, 실패 0이다.
      - 1052 → 1064: designsystem 70→71·104→107, shared 217→221·212→216.
      - 새 테스트: 행간, lines·leader 파서, 글자 크기 intent 2개, 라벨 낭독, iOS 꺾인 줄 들여쓰기.
    - `scripts/test-counts.sh` OK. Android debug·release, iOS 프레임워크 빌드 성공.
    - Android 에뮬레이터(Pixel 3a API 33)에서 아침 기도를 100%·200%·다크로 확인했다. 스크린샷은 `docs/assets/prayer-detail/`에 있다.
      - 스크린샷은 같은 길이의 자리표시 문장으로 임시 빌드해 찍었다. 그 뒤 원래 로컬 파일로 되돌렸다.
    - iOS는 꺾인 줄 들여쓰기를 시뮬레이터 테스트로만 확인했다. 화면은 보지 않았다.
  - 다음(2단계): "한 줄씩 기도" 모드. 블록 단위로 넘기고 위치를 "3 / 9"로 보인다.

- **디자인 개편 "Serene Tech"**(`feat/redesign-serene`, 2026-10-11): 사용자가 준 Stitch 시안 3장(오늘·기도 상세·기도 홈)과 `DESIGN.md`를 바탕으로 한다.
  - 결정(사용자): 강조색은 블루로 고정하고, 전례색은 배지·점에만 쓴다(설정의 "테마 색 고정"은 없앤다). 서체는 전부 고딕(Pretendard)이고 명조를 뺀다. 시안에만 있는 기능(낭독·알림 벨·북마크·부제·권장 시각)은 넣지 않는다.
  - 대비 기준에 맞춰 시안 값을 조정했다.
    - 블루: #3182F6 → #1B64DA. 흰 글자 대비가 3.7에서 5.4로 오른다.
    - 연한 회색: #8B95A1 → #7E8894. 회색 바탕에서 3:1 이상이 된다.
    - 민트 #17B26A는 글자 대비 2.5라 쓰지 않는다. 전례 배지는 그날 전례색으로 그린다.
  - [x] 1. 토큰
    - 중립색 라이트·다크와 `OratioAccent.Blue`를 넣었다.
    - 대비 표(`ContrastMatrixTest`) 측정값을 새로 고정했다.
    - 라이트에서 캔버스와 안쪽 묶음 색이 같아져 54일기도 "예정" 칸이 "가져옴"과 똑같아졌다. "예정" 칸을 흰 바탕으로 바꿔 구별했다.
  - [x] 2. 서체: Pretendard 하나로 바꾸고, Noto Serif KR(약 5.8MB)과 라이선스를 지웠다. 제목 자간 테스트를 추가했다.
  - [x] 3. 컴포넌트
    - 카드·버튼·칩·목록 줄·전례일 배지·말씀 카드(빛 번짐 제거)·기도문 응답 상자와 알약 라벨을 바꿨다.
    - 새 컴포넌트: `OratioBadge`, `OratioDock`, `OratioScrollingScreen(bottomBar)`.
  - [x] 4. 강조색 고정
    - `PinnedAccent`·`themeAccent`·`LocalThemeAccent`를 지웠다.
    - DataStore의 옛 `pinned_accent` 값은 다음 저장 때 지운다(테스트 있음).
  - [x] 5. 화면: 오늘·기도 홈·기도 상세(아래 고정 막대)·나(토글 카드)를 바꿨다. 설정의 "테마 색"은 지웠다.
  - [x] 버그 수정: 기도문 행간이 서체 기본값(약 24dp)으로 줄어 있었다.
    - 원인: 꺾인 줄 들여쓰기 때문에 기도문 한 줄이 한 문단이 되는데, 기본 `LineHeightStyle`(Trim.Both)이 문단마다 위아래 여백을 잘라 냈다. 전 PR부터 있던 문제다.
    - 고침: `Trim.None`으로 바꿨다. iOS 테스트 `prayerTextKeepsItsLineHeight`를 추가했다.
  - [x] 6. 증거
    - 결과를 지우고 `allTests --no-build-cache`를 돌렸다. 1049개, 실패 0이다.
      - 1064 → 1049: 강조색 규칙 테스트를 지우고, 행간·자간·배지·번호·옛 설정 정리·Blue 대비 테스트를 더했다.
    - `scripts/test-counts.sh` OK. Android debug·release, iOS 앱 빌드 성공.
    - Android 에뮬레이터: 오늘·기도·기도 상세·나·설정·묵주기도·54일기도를 확인했다.
    - iOS 시뮬레이터: 오늘을 확인했다.
    - 스크린샷은 `docs/assets/redesign/`에 있다. 기도 상세는 자리표시 문장으로 임시 빌드해서 찍었고, 그 뒤 원래 로컬 파일로 되돌렸다.

- **F5 알림**(`feat/f5-reminders`, 2026-11-21 계획 승인): 삼종기도 6·12·18시, 묵주기도·54일·9일기도 리마인더, iOS 대기 알림 64개 이하.
  - 결정 11개와 보충 4개는 docs/02 §8-6 임시 규칙 P1–P15. 라이브러리 없음(Alarmee 미채택).
  - 구조: 계획(`feature/reminder/ReminderPlanner.kt`, 순수 함수)과 실행(`ReminderNotifier` — Android는 알람 하나를 가장 이른 다음 알림에 걸고, iOS는 요청으로 묶어 등록)을 나눈다.
  - [x] M0 기반(직접): 설정 필드 `angelusReminders`·`rosaryReminder`, `NovenaRepository.setReminderTime`, `NovenaLimits` 새 상수, 알림 타입·함수 시그니처·`ReminderNotifier` 포트·`ReminderSync`·그래프 연결(본문은 M1)
    - 증거: `:core:data:jvmTest` 113 → 121개(새 테스트 8개) 실패 0, `:shared:testAndroidHostTest` 212개 실패 0(결과 XML 합계), `:shared:compileAndroidMain`·`compileKotlinIosSimulatorArm64` 성공. iOS 타깃 테스트는 M3에서 돌린다.
  - [x] M1-A 계획 본문 `planReminders`·`dueOnAlarm`·`packForIos`, 문구 `ReminderCopy`, 테스트(직접)
    - 증거: 새 테스트 36개 — `ReminderPlanTest` 18·`IosReminderPackingTest` 11·`AndroidAlarmChainTest` 5·`ReminderCopyToneTest` 2, 전부 통과. "부활"이 부활 시기에만 나오는 것은 2026–2040 전 기간으로 확인한다.
    - 테스트를 쓰다가 허점을 하나 찾아 고쳤다: 오늘 묵주기도를 이미 마친 경우에도 앞 7일이 "연속된 날"이라는 이유로 반복 트리거로 묶여 오늘 저녁에 울릴 뻔했다. 첫 알림이 지금 이후 그 시각의 가장 가까운 순간인지도 확인하도록 고쳤다.
  - [x] M1-B Android 실행기: 알람 하나·`ReminderReceiver`·채널·매니페스트·아이콘·`AppGraphOwner`·권한 요청(워크트리 에이전트, 직접 검토)
    - 증거: androidHostTest 11개(`AlarmModeTest`·`ReminderChannelTest`·`ReminderEpochTest`·`ReminderReceiverTest`), 병합 매니페스트에 권한 3개·리시버·시스템 방송 5개, debug APK 조립. 에뮬레이터는 M3.
  - [x] M1-C iOS 실행기: `UNUserNotificationCenter`·요청 변환·권한 요청·디버그 로그(워크트리 에이전트, 직접 검토)
    - 증거: `IosReminderRequestsTest` 3개(변환 코드에 변이 4개를 넣어 모두 실패하는 것까지 확인), `xcodebuild` `** BUILD SUCCEEDED **`(UserNotifications 자동 링크, Xcode 프로젝트 변경 없음).
    - 병합 뒤 직접 고친 것: 새 id까지 더하면 대기 한도(64)를 넘을 때 먼저 지운다(넘으면 iOS가 늦은 요청을 조용히 버린다), 알림 허용 안내는 iOS 15.4+의 알림 전용 설정 주소로 연다.
  - [x] M1-D 시각 입력: `OratioStepButton`(F3 양식과 공용화, 카탈로그의 디버그 전용 `Stepper`는 모양이 달라 그대로)·`OratioTimeStepper`(직접)
    - 증거: `OratioTimeStepperTest` 5개(host·iOS), `TimeStepperSemanticsTest` 5개(iOS). 카탈로그 시맨틱스 테스트가 기호 글자("−", "+")가 병합 전 트리에서도 낭독 대상이면 실패하는 것을 알고 `OratioStepButton`의 기호에 `clearAndSetSemantics {}`를 달았다.
  - [x] M2 화면: `ReminderSettings…`·설정 진입·`App.kt` 동기화 연결
    - 증거: `ReminderSyncTest` 10·`ReminderSettingsUiStateTest` 7·`ReminderSettingsViewModelTest` 11·`ReminderSettingsCopyToneTest` 3, `SettingsViewModelTest`·`AppGraphTest` 각 1개 추가, `AppKeyTest` 목록에 새 키.
  - [x] M3 검증(기록 `docs/11-f5-verification.md`, 스크린샷 `docs/assets/f5/`)
    - [x] 마지막 코드 변경 뒤 결과 삭제 후 `allTests --no-build-cache` 1232개 실패 0, `scripts/test-counts.sh` OK(1049 → 1232: liturgy 117·111, designsystem 77·119, data 121·116, shared 292·279).
    - [x] 빌드: debug·release APK(release 21,674,686 B, 경고 0), `compileKotlinIosArm64`, `xcodebuild`(iOS 앱).
    - [x] Android 에뮬레이터 API 36: 첫 실행 무권한·켜면 권한 창·거부 안내 카드·기기 설정 열기·알람 하나·콜드 스타트에서 울림·알림 내용·눌러서 앱 열림·그날 완료 시 내일로·정확한 알람 허용 시 `EXACT`·재부팅 뒤 복구·깊은 Doze에서 울림·`TIME_SET` 처리. API 29: 권한 창 없이 `EXACT`.
    - [x] iOS 시뮬레이터(임시 XCUITest, 커밋 안 함): 거부 → 안내 카드 → 설정 앱, 허용 → `pending=3 ids=[angelus-06, angelus-18, rosary]`(두 번 동기화해도 3개).
    - 기기 검증 뒤 두 가지를 고쳤다(문구의 지연 크기 — 비정확 알람은 상한 1시간, 권한 창이 떠 있는 동안 막힘 카드 숨김). 단위 테스트와 전체 재실행으로만 확인했다.
  - [x] PR #31을 올렸고 사용자가 squash로 병합했다. 맨 위 "현재 상태"는 `feat/prayer-texts`에서 갱신했다.

- **기도문 본문**(`feat/prayer-texts`, 2026-12-24): 사용자가 기본 기도 본문을 채워 달라고 했다. 저장소가 공개라 CBCK 문장 대신 직접 옮긴 글로 채웠다.
  - [x] `translated` 상태와 `source`, 본문 15개, 상세 아래 출처 안내, 묵주기도 시작 화면 문구.
  - [x] 증거: 결과 삭제 후 `allTests --no-build-cache` 1241개 실패 0(1232 → 1241: shared 292→297·279→284, designsystem iOS 119→118), `scripts/test-counts.sh` OK. Galaxy Z Fold7에서 15개 본문을 모두 열어 확인(docs/12).

## 사용자 확인 대기 (단계별 항목을 모아 둠)
- [ ] 기도문 본문 15개 번역 검수(docs/12 §4): 지도 신부의 교리·표현 확인, 원문 판본 대조, 아침·저녁 기도 구성, 출시 본문을 이 글로 할지 CBCK 승인본을 기다릴지. 펼친 화면·다크·TalkBack·iOS 화면
- [ ] F5 알림 기기 확인(docs/11 §6): iPhone 실기기(권한 창·알림 수신·반복 알림 시각·앱을 오래 열지 않았을 때·부활 시기 경계 앞뒤 이름·대기 알림이 64개를 넘을 때 어느 요청이 버려지는지), Galaxy S25(알림·알람 도착 시각, 삼성 절전, "알람 및 리마인더" 문구, 알림 아이콘), TalkBack·VoiceOver(알림 설정 화면과 시각 입력), 54일·9일기도 알림을 켜는 화면, 시간대 변경·앱 업데이트 뒤 알람 재등록
- [ ] F5 임시 규칙 P1–P15 확인(docs/02 §8-6). 특히 P3(iOS 한계: 부활 시기 경계 7일 전보다 일찍 마지막으로 앱을 열고 계속 열지 않으면 경계 뒤에 이전 이름이 나갈 수 있고, 경계 7일 안에 마지막으로 열었으면 12일치 뒤 알림이 멈출 수 있음), P5(정확한 알람이 없으면 정한 시각에서 몇 분, 길게는 한 시간쯤 지나서 울릴 수 있음), P6(묵주기도 문구는 날마다 같은 정적 문구), P7(알림을 누르면 앱만 연다), P10(기본 시각 20:00). 알림 문구 검수, 지도 신부: 부활 삼종기도 시기 경계(P15)
- [ ] 결정: 정확한 알람 권한을 거두면 알림이 멈추는 문제(docs/11 §5-2)를 정확한 알람 + 안전망 비정확 알람 둘로 보강할지
- [ ] 출시 전: Google Play 정확한 알람(`SCHEDULE_EXACT_ALARM`) 선언 정책 확인
- [ ] 디자인 개편(Serene Tech) 확인
  - 시안과 다르게 정한 점: 블루 #1B64DA, 회색 글자 #7E8894, 민트 미사용, 굵은 제목 대신 SemiBold(Pretendard Bold 미포함).
  - 시안에서 뺀 기능: 낭독·알림 벨·북마크·부제·아이콘.
  - 실기기 다크·큰 글자, iOS의 기도 상세 아래 고정 막대.
- [ ] 기도 상세 개편 기기 확인: 실제 기도문으로 기호·라벨 매핑(특히 `leader` = 십자 표시 부분), 150% 이상에서 라벨이 위로 올라가는지, 글자 작게·크게, 기도 중 화면 꺼짐 없음. iOS 시뮬레이터 화면과 VoiceOver("…, 주송")
- [ ] S25에서 늘기도 아이콘·이름 확인(삼성 런처 모양 마스크, 테마 아이콘 켰을 때), iOS 다크·틴트 아이콘 확인
- [ ] "오늘의 한 말씀" 53줄의 번역·출처(인물·책·장절) 검수 — 지도 신부 확인 권장(`feature/today/DailyWords.kt`)
- [ ] iOS 시뮬레이터에서 나 탭 오른쪽 위 설정 버튼 → 설정 화면·뒤로, VoiceOver가 "설정" 버튼으로 읽는지
- [ ] MVI 리팩터링 기기 확인: 오늘 '기도 고르기'·나 라이선스·카탈로그 이동, 묵주기도 시작·이어서 바치기(기도 탭 카드 포함)·기도 중 뒤로, 54일기도 만들기·지향 메모 저장·삭제 뒤 나가기
- [ ] 기도 탭 기기 확인: 기도 목록 분류·줄 누르기·상세(본문 없음 안내, 로컬 파일로 본문 채운 뒤 응답 굵기·기도문 배율·큰 글자), 묵주기도·54일기도 카드가 그대로 열리는지, VoiceOver·TalkBack에서 목록 줄(제목+부제)과 응답 낭독
- [ ] 스크린샷 확인: docs/08(F1), docs/09(F2), docs/10(F3)
- [ ] 한국어 축일·성인 이름 약 120개를 매일미사와 대조(docs/07). 끝나야 출시 게이트(`-Poratio.releaseGate=true`)를 통과한다.
- [ ] 지도 신부 확인
  - docs/07 §F 임시 규칙
  - 묵주기도 순서·기도 이름 8개, 단마다 신비 제목을 보일지(docs/02 §8-3 P1–P4·P7)
  - 4일 주기 순서와 27/28일째 경계(§8-4 P1–P3)
  - 직접 쓴 안내 문구(§8-4 P6·P14)
- [ ] 임시 규칙 기본값 확인: docs/02 §8-3 P5–P17, §8-4 P4–P17
- [ ] 기기 백업에 기도 기록·지향 메모를 넣을지 결정(docs/04 §6-3, docs/02 §8-4 P18). 지금은 넣는다(플랫폼 기본값).
- [ ] 실기기 확인
  - iPhone: VoiceOver(F1 헤더, F2 위치 낭독), 햅틱 4종 구분, 기도 중 자동 잠금
  - 한국어 키보드 조합(F3, Android·iOS)
  - Samsung 진동 세기(F2 P14)
  - Android 13 이하에서 CBCK 웹사이트 인증서 경고(F1)
- [ ] 병행 트랙: CBCK 이용 신청(docs/05 초안), 스토어 계정, P0 컷 리스트

# P0 2단계 — F2 묵주기도 · F3 54일·9일기도 (완료 2026-10-05, 사용자 확인 대기)

- 요청(2026-10-05): JDK 21 상향을 먼저 하고, 다음 기능을 워크트리마다 병렬로 개발해 기능별로 `main`에 PR.
- 범위: F2 묵주기도(docs/02 §8-3), F3 54일·9일기도 트래커(docs/02 §8-4). F5 알림은 다음 단계라 알림 예약은 F5에서 한다.
- 커밋 해시는 적지 않는다. PR은 모두 `main` 대상이다. 사용자가 squash로 병합할 때마다 뒤 브랜치를 `main` 위로 다시 쌓았다.
- 병렬 개발 규칙: F2·F3는 자기 패키지(`feature/rosary`·`feature/novena`, `core/data/rosary`·`core/data/novena`)만 만들고,
  공용 파일은 정해 둔 자리에만 덧붙인다. 이 체크리스트도 자기 구역만 고친다.

## PR 구성
| 브랜치 | PR | 선행 | 내용 |
|---|---|---|---|
| `feat/p0-stage1` | #12 | — | P0 1단계(#8~#11)를 main에 반영(병합 base가 `build/p0-catalog`로 남았던 것 정리) |
| `build/jdk21` | #13 | #12 | JDK 21 — Gradle 데몬 JDK, JVM·Android 바이트코드 대상 |
| `feat/pray-home` | #14 | #13 | 기도 탭 홈, 기능별 진입점, 공용 `RosaryMystery` |
| `feat/f2-rosary` | #15 | #14 | F2 묵주기도 |
| `feat/f3-novena` | #16 | #14, #15 | F3 54일·9일기도. F2와 합칠 때 충돌 4곳(AppGraph·AppGraphTest·README·테스트 수)을 정리했고, 중복 헬퍼 2개를 하나로 합치고 공용 문서를 고쳤다. 합계 941개 |

#12–#16 모두 squash 병합(2026-10-05).

## 준비
- [x] P0 1단계 main 반영 PR — 파일 내용이 `build/p0-catalog` 끝과 같음
- [x] JDK 21 — 585개 통과, 클래스 파일 major 65, API 36 에뮬레이터 실행 확인
- [x] 기도 탭 홈 + 진입점(`RosaryKey(mystery)`·`NovenaKey`) + `RosaryMystery`(요일 규칙) — 591개 통과, 에뮬레이터 흐름 확인

## F2 묵주기도 (`feat/f2-rosary`)
- [x] 설계(상태 모델·햅틱·화면 꺼짐 방지·순서 콘텐츠·저장)
  - 설계 리뷰 blocker 0, S1–S7·N1–N9 반영, '단 고르기'는 P1 후보로 뺌 — 결정·임시 규칙 P1–P16은 docs/02 §8-3, 구조는 docs/04 §5-4·§9-1
- [x] 구현 + 단위 테스트
  - 결과 삭제 후 `allTests --no-build-cache` 701개 실패 0(liturgy 117·111, designsystem 64·84, data 50·50, shared 114·111); 변이 2건(쓰기 큐 NonCancellable 제거 → `RosaryPrayingViewModelTest`, 탭 영역 스크롤 항상 켬 → `BeadCounterSemanticsTest`) 모두 잡힘
- [x] 독립 검증(새 클론·변이 검사)
  - blocker 0. 독립 오라클이 61단계 × 신비 4개(위치·낭독·진동·되돌리기·완료·400ms·02:59/03:00·기록일)에서 일치, 변이 42건 중 32건 잡힘(1건은 동등)
  - 지적 반영: 쓰기 큐 순서(앞 쓰기가 더 느린 경우), 기도 탭 카드 이어서 바치기(`RosaryHomeViewModelTest`), 기도 탭 확인·하단 탭 숨김(`RosaryNavigationTest`, `showsTabBar`), AC7에서 지도 신부 감수를 따로 뺌(미체크), 화면 꺼짐 연결(`KeepAwakeHolders.hold`), 읽을 수 없는 파일, 더 이른 기도일로 옮기기.
    살아남았던 변이 8건을 다시 넣어 모두 잡힘(M21·M29는 뽑아낸 함수에). 결과 삭제 후 `allTests --no-build-cache` 717개 실패 0(liturgy 117·111, designsystem 64·84, data 51·51, shared 121·118)
- [x] 기기 검증(Android·iOS, docs/09)
  - [docs/09](../docs/09-f2-verification.md)(API 33·29 에뮬레이터, iOS 18.5 시뮬레이터, 스크린샷 12장 `docs/assets/f2/`, 717개 실패 0): AC2·AC5·AC6 체크, 빠른 재진입 화면 꺼짐 방지 12/12 유지. 고칠 것 — TalkBack이 진행 안내를 16번 중 8번만 읽음(AC9 미충족), '이어서 바치기'·'…로 시작하기' 두 번 탭이면 첫 알이 넘어감(Android 9/9), 뒤로 직후 ~220ms 탭이 나가는 화면에 닿음
- [x] 기기 검증 지적 수정 + 다시 확인(docs/09 §8)
  - TalkBack: Android에서 진행·완료 안내를 알림 이벤트로(`BeadCounter(announce)`, `platform/ProgressAnnouncer`, iOS는 라이브 영역 그대로) → 15초 간격 12/12·짧은 간격 8/8·되돌리기 2/2, 완료 안내도 끝까지(수정 전에는 0.43초 만에 끊겼음). AC4·AC9 체크
  - 두 번 탭·뒤로 직후 탭: 기도 화면은 resumed일 때만 탭을 세고 앞에 온 뒤 400ms는 받지 않음 → 9/9 위치 그대로, 8/8 넘어가지 않음(iOS 회귀 없음). 결과 삭제 후 `allTests --no-build-cache` 724개 실패 0, 수정 변이 6건 모두 잡힘
- [x] PR

### 리뷰 (F2)
- **한 일**: 묵주기도 순서 콘텐츠 JSON(이름·순서만, 본문 0자)과 61탭 상태 기계(알 light·단 끝 medium·마침 success·되돌리기 따로, 400ms 두 번 탭 방지),
  진행 저장소(별도 DataStore 파일, 탭마다 순서대로 저장), 기도일 규칙(03:00 경계, 이어서 바치기·다시 열 때 날짜 옮김)과 완료 기록,
  시작·이어하기 화면·기도 화면(화면 전체 '다음 알' 영역, 하단 탭 숨김)·기도 탭 카드, 햅틱(Android VibrationEffect·iOS UIFeedbackGenerator), 화면 꺼짐 방지(보유 수),
  기기 검증 뒤 TalkBack 안내·두 번 탭·뒤로 직후 탭 수정.
- **검증**: 724개 실패 0(liturgy 117·111, designsystem 64·85, data 51·51, shared 124·121), 독립 오라클·변이 검사(위), 기기 검증 [docs/09](../docs/09-f2-verification.md)(§8 수정 후 재확인).
  수용 기준은 AC1·2·4·5·6·7(본문 0자)·8·9 체크, AC3(햅틱 손 구분·iOS 진동)과 AC7 둘째(지도 신부 감수)는 미체크.
- **확인이 필요한 것**: 지도 신부의 순서·기도 이름(P1–P4)과 단마다 신비 제목(P7), 임시 규칙 P1–P17 기본값.
  실기기 — iPhone 햅틱 구분·자동 잠금·VoiceOver, Android 33+ TICK·HEAVY_CLICK 세기(P14, docs/09 §5-4), 26–32 터치 진동 끔(S6), TalkBack(알마다 읽힘, TalkBack 자기 진동 P17), 손가락 두 번 탭.

## F3 54일·9일기도 (`feat/f3-novena`)
- [x] 설계(일차 계산·신비 주기·빠진 날·가져오기·저장)
  - 리뷰 반영: 시작한 날로 가져오기(B1), 오늘 체크 뒤 이어 가기(S1), 예산 3 + 7 + 4·12일(S2), 달력 여러 달(S4), 안내 줄 없음(S5), 보관 단방향(N2) — 임시 규칙 P1–P17은 docs/02 §8-4
- [x] 구현 + 단위 테스트
  - 804개 통과(liturgy 117 · 111, designsystem 69 · 90, data 103 · 98, shared 108 · 108) — `NovenaScheduleTest`·오라클·`NovenaInvariantsTest`·`OratioDatabaseMigrationTest`·`NovenaCopyToneTest` 등, 핵심 규칙 변이 14건 모두 검출
- [x] 독립 검증(새 클론·독립 오라클·변이 검사)
  - 통과(BLOCKER 없음). 변이 52건 중 50건 검출, 남은 2건(02:59 테스트가 03:00을 넘지 않음, 시작한 날 → 일차의 아래 경계)은 테스트 보강으로 검출
  - 반영: 범위 밖 일차 숫자 안내, 쓰기 NonCancellable, '·' 줄 낭독문, 달력 보기 사용자 지정 동작, 기기 단계 확인 목록(docs/02 §8-4)
  - **사용자 결정 대기**: 지향 메모의 기기 백업(docs/02 §8-4 P18) — 정하기 전에는 '지향 메모는 기기에만'을 체크하지 않음
- [x] 기기 검증(Android·iOS, docs/10)
  - [docs/10](../docs/10-f3-verification.md)(API 36 에뮬레이터, iOS 18.5 시뮬레이터, 스크린샷 18장 `docs/assets/f3/`, 804개 실패 0): Room 1 → 2 제자리 업그레이드·docs/02 예시·빠진 날(S1)·03:00·상한·표시·큰 글자 통과. 고칠 것 — **iOS에서 양식 자판을 닫을 수 없어 시작한 날로 가져오기·메모를 적은 시작을 끝낼 수 없음(BLOCKER, 가져오기 기준 체크 해제)**, 9일기도로 바꿔도 신비 주기가 3일로 남음(P4), Android 한글 조합은 실기기 확인
- [x] 기기 검증 지적 수정 + 다시 확인(docs/10 §8)
  - 자판: `ScrollingScreen` 스크롤 영역이 자판 위에서 끝나고(IME 룰러, 탭 막대를 두 번 빼지 않음) 빈 곳을 누르면 자판이 닫힘, 숫자 칸 완료 키, Android `adjustResize`·iOS `OnFocusBehavior.DoNothing` → iOS에서 시작한 날을 적어 가져오기(23일째)·메모를 적은 9일기도 시작까지, Android 회귀 없음. AC10 체크
  - 신비 주기: 고르기 전에는 종류의 기본값(9일기도 = 신비 안내 없음, P4) — `NovenaFormStateTest.theCycleFollowsTheKindUntilTheUserPicksOne`
  - NIT 둘: 가져온 날은 오늘 탭 행 없음(`TodayUiStateTest.anImportedDayHasNoRow`), 보관한 기도에 메모 안내 없음. 나머지 NIT 넷(오늘 탭 카드 쌓임·범례 점선·iOS 500자 조합·Android 붙여넣기)은 남김
  - 결과 삭제 후 `allTests --no-build-cache` 808개 실패 0(shared 110 · 110), 수정 변이 2건 모두 잡힘. 스크린샷 2장 추가(20장)
- [x] PR

### 리뷰 (F3)
- **한 일**: 54일·9일기도 트래커 — 일차·청원/감사 구간·신비 주기(3일 기본, 4일 선택, 9일기도는 신비 안내 없음)·빠진 날(보충하기·이어 가기, 오늘 체크 뒤 이어 가기 S1)·가져오기(시작한 날 또는 오늘 일차, B1)·동시 4개 상한·보관(단방향),
  Room 2(`novena`·`novena_day`·`novena_shift`, 1 → 2 이전), 목록·시작/가져오기·지향 메모·상세(오늘 카드, 54칸/달력 여러 달, 날짜 패널)·오늘 탭 '진행 중인 기도'(묵주기도는 체크하지 않음),
  기기 검증 뒤 iOS 자판 수정과 신비 주기 기본값·NIT 둘.
- **검증**: 808개 실패 0(liturgy 117 · 111, designsystem 69 · 90, data 103 · 98, shared 110 · 110). 독립 검증(새 클론): java.time 오라클(2020–2035 모든 시작일·일차), 무작위 이력을 순수 규칙·Room 양쪽에서 모델과 대조, 가져오기 양식 오라클, 변이 52건(살아남은 2건은 테스트 보강으로 잡음).
  기기 검증 [docs/10](../docs/10-f3-verification.md)(§8 수정 후 재확인). 수용 기준은 AC1–4·AC6–11(AC10 포함) 체크, AC5(4일 주기 감수)·AC12(지향 메모는 기기에만, P18 결정 대기)·AC13(일차별 알림, F5)은 미체크.
- **확인이 필요한 것**: 지도 신부 — 4일 주기 순서·경계(P1–P3), 자체 작성 안내 문구(P6·P14, docs/10 §3-14). 사용자 — 지향 메모 기기 백업(P18), 임시 규칙 P1–P18 기본값.
  실기기 — iPhone 자판 닫기·한국어 조합(500자에서 마지막 글자가 바뀜), Android 한국어 조합·붙여넣기, TalkBack·VoiceOver의 '·' 낭독과 칸 사용자 지정 동작, F2 병합 뒤 화면 꺼짐 방지 재확인(D-9).

# P0 1단계 — 앱 기반 + F1 오늘 (구현·검증 완료, 사용자 확인 대기)

- 기준 계획: `~/.claude/plans/spicy-wishing-rainbow.md` (2026-10-03 승인). 설계 근거는 계획의 §1 결정 사항.
- 커밋 해시는 적지 않는다(PR을 squash 병합하면 바뀐다). 근거는 브랜치·PR과 docs/07·08로 찾는다.
- 범위: 앱 기반(core:data, 내비게이션 4탭, 설정·테마 상태, 시스템 바, 공식 앱 연결) + **F1 오늘**(docs/02 §8-2).
  성인력은 대축일·축일·의무 기념일까지(선택 기념일은 P1).

## 브랜치·PR 구성 (경로를 나눠 병렬 개발 → 스택 PR)
| 브랜치 | PR 대상 | 내용 |
|---|---|---|
| `build/p0-catalog` (B0) | `main` | 버전 카탈로그(Nav3·Lifecycle·Room 3·KSP·DataStore·serialization·coroutines·ui-test), 루트 플러그인, 이 체크리스트 |
| `feat/liturgy-p0` (A) | B0 | 전례력 엔진 P0: 등급·이동, 시간 전례·성인력(대축일·축일·의무 기념일)·한국 고유, 음력 명절, 한국어 포매터, docs/07 검수 문서 |
| `feat/ds-components` (C) | A | 디자인 시스템 컴포넌트(헤더·체크리스트 항목·하단 탭·상단 바·버튼·토글·칩·카드·빈 화면·아이콘) |
| `feat/app-foundation` (B) | C | core:data(설정·기록·기도일·TodayProvider), AppGraph, Nav3 4탭 쉘, 나 v0, 시스템 바, 공식 앱 연결 |
| `feat/today-f1` (D) | B | 오늘 화면, 테마 규칙(rank), docs/08 F1 검증 기록 |

병합 순서: B0 → A → C → B → D (squash 병합 시 다음 브랜치를 main 위로 다시 쌓는다)

## 체크리스트
### B0. 빌드 카탈로그
- [x] 라이브러리·플러그인 추가, 좌표 실재 확인(Maven Central·Google Maven), `./gradlew help` 통과

### A. 전례력 엔진 P0
- [x] 등급(UNLY 59)·시간 전례 위치(TemporalDay)·주간·독서 주기·성월 — `LiturgicalRankTest`·`TemporalDayTest`·`LectionaryCycleTest`·`DevotionMonthTest`
- [x] 시간 전례 19 + 보편 전례력 P0(약 97) + 한국 고유(9/20 대축일, 5/29 기념일, 12/8, 7/5 신심 미사) — `CatalogIntegrityTest`·`CbckFixturesTest`(CBCK 사람 대조 전)
- [x] 우선순위·이동(UNLY 60) + 경계 사례 테스트, sweep, 충돌 골든 목록 — `PrecedenceTest`·`CalendarSweepTest`·`CollisionGoldenTest`
- [x] 음력 명절 표 2020–2050(생성기 + 표) — `tools/lunar/`, `LunarHolidayTest`
- [x] 한국어 포매터 + docs/07 검수 문서(자동 생성) + 출시 게이트 테스트 — `-Poratio.releaseGate=true`로 돌리면 `ReleaseGateTest` 2개(미검수 한국어 문자열·미대조 2026/2027 CBCK 픽스처)가 실패 — 사용자 검수 전에는 정상(2026-10-03 확인)

### C. 디자인 시스템 컴포넌트
- [x] 아이콘, LiturgicalDayHeader, TodayChecklistItem, OratioBottomBar, OratioTopBar, OratioButton, OratioToggle, OratioChip, OratioCard, OratioSectionHeader, EmptyState
- [x] 카탈로그 '컴포넌트' 섹션, iOS UI 시맨틱스 테스트 (`ComponentSemanticsTest`, designsystem iOS 79개)

### B. 앱 기반
- [x] Room 3 + KSP 스파이크(실패 시 Room 2.8.5) — 통과, Room 3.0.3 채택(docs/04 §4)
- [x] core:data: 설정(DataStore), 체크 기록(Room), PrayerDay, TodayProvider — core:data 38 · 38
- [x] AppGraph, resolveTheme, SystemBarsEffect, OfficialLinkLauncher
- [x] Nav3 4탭 쉘, 기도·함께 빈 화면, 나 v0(체크리스트 항목·테마 모드·색 고정·개발자 메뉴)
- [x] scripts/test-counts.sh — 이번 단계 끝 585개, 실패 0(docs/08 §3-1)

### D. F1 오늘
- [x] TodayViewModel·buildTodayUiState, 오늘 화면(헤더·성월·체크리스트·바로가기) — shared 69 · 69, 변이 검사 4건 + 링크 실패 카드 1건
- [x] 테마 규칙(rank) 반영, 날짜별 테마 테스트 — `ThemeAccentTest` 9개(05-29 Green, 09-20 Red, 05-31·06-07·12-08 Gold, 11-02 Violet …)
- [x] 양 플랫폼 기기 확인 → [docs/08](../docs/08-f1-verification.md)(스크린샷 10장 `docs/assets/f1/`)
- [ ] 사용자 스크린샷 확인(계획 §4 완료 기준)
- [ ] iOS 실기기 VoiceOver — 헤더 한 덩어리·체크 상태(사람 확인)

## 리뷰

### 한 일
- **A 전례력 엔진 P0**(`feat/liturgy-p0`): 등급·시간 전례·보편 전례력 P0·한국 고유 전례일, 우선순위·이동, 음력 명절 표, 한국어 포매터, docs/07 검수 문서와 출시 게이트.
- **C 디자인 시스템 컴포넌트**(`feat/ds-components`): 헤더·체크리스트 항목·하단 탭·상단 바·버튼·토글·칩·카드·섹션 제목·빈 상태·아이콘 7종, 카탈로그 컴포넌트 섹션, iOS 시맨틱스 테스트.
- **B 앱 기반**(`feat/app-foundation`): core:data(DataStore 설정·Room 3 기록·기도일·TodayProvider), AppGraph, 테마 결정·시스템 바, 공식 앱/웹 실행기, Navigation 3 4탭 쉘, 나 v0, 개발자 시계 프리셋, 테스트 수 집계 스크립트.
- **D F1 오늘**(`feat/today-f1`):
  - `themeAccent`를 등급 규칙으로(`pinned ?: (rank.isFeastOrHigher ? color : seasonColor)`) — 기념일은 시기 색 유지.
  - `buildTodayUiState`(순수) + `TodayViewModel`(TodayProvider × 설정 × 그 기도일 기록 × 링크 실패) + 오늘 화면(날짜 줄 → 헤더 → 기념·기원 미사·독서 주기 줄 → 성월 카드 → 체크리스트/빈 상태 → 바로가기·실패 카드).
  - 00:00–02:59 규칙 구현과 docs/02 §8-2 열린 질문 해소, 오늘 자리 화면 삭제, 테스트 수 기대값(shared 69 · 69, 합계 585), docs/08 검증 기록, docs/06 §6 해소 항목 표시.

### 검증
- `./gradlew allTests --no-build-cache`(결과 삭제 후) → `scripts/test-counts.sh` OK: liturgy 117 · 111, designsystem 64 · 79, data 38 · 38, shared 69 · 69 = 585, 실패 0(최종본, 2026-10-03).
  오늘 화면 핵심 규칙 4개를 일부러 틀리게 바꾸면 각각 테스트가 실패(docs/08 §3-1).
- 기기(전용 Android API 33 AVD·iOS 18.5 시뮬레이터, 이 브랜치 빌드를 새로 설치): 오늘 화면 라이트·다크, 03:00 경계(어제의 기도 → 오늘의 기도, 날마다 따로 기록),
  2026-04-05 03:00 부활 삼종기도, 2026-05-24 자정(헤더만 연중으로, 체크리스트는 5/24 부활 삼종기도, 테마 Red → Green), 체크 → 종료 → 재실행 유지,
  기기 시계를 다음 날로 → 45초 안에 빈 목록, 비행기 모드, 매일미사 날짜 주소(Chrome·Safari), 실패 카드와 웹에서 열기, 빈 체크리스트, font_scale 2.0·AX5, TalkBack 로그·iOS 접근성 스냅샷.
- 크기(최종본): debug APK 24,676,220 B(골격 18,591,992 B, 증가분 대부분은 내장 SQLite와 Room), iOS debug .app 71,236 KB(골격 60,616 KB).

- 독립 검증(작성자가 아닌 에이전트, 새 클론): A·C·B·D 각각 blocker 없이 통과. A는 규칙으로만 만든 별도 계산기와 1583–4099년 919,316일 대조 불일치 0, D는 별도 시험 16개와 변이 6건을 모두 잡음.
- 마무리 수정(독립 검증 지적 반영): 독서 주기 표시 규칙(A), 헤더 제목 중복·라이선스 읽기 분리(C), 설정 저장 실패 시 앱 종료 방지(B), 날짜가 바뀌면 링크 실패 카드 정리·개발자 메뉴에 "이름은 검수 전 초안" 안내(D).

### 계획과 다른 점
- 기기: 같은 시각에 다른 검증 에이전트가 기존 `emulator-5554`·iPhone 16을 쓰고 있어, 같은 기기 프로필·시스템 이미지로 전용 AVD(`Oratio_D_Pixel_3a_API_33`)와 시뮬레이터(`Oratio-D iPhone 16`)를 새로 만들어 검증했다. API 36 에뮬레이터 화면 검증은 하지 않았다(인증서 저장소만 확인).
- 헤더: 전례일 이름은 등급 없이(`celebrationName(withGrade = false)`) 쓰고 등급은 꼬리표로 보인다. 등급이 없는 전례일(재의 수요일·성금요일·위령의 날)도 `Celebration` 강조로 둔다(위령의 날이 주간 아래로 밀리지 않게).
  낭독 문장은 컴포넌트 규칙("시기, 색, 주간, 이름, 등급")이라 엔진의 `accessibilitySummary`와 전례일이 있는 날 순서가 다르다(docs/08 §5-4).
- 설·한가위·7/5는 기원·신심 미사 이름 줄만 보이고 그 미사의 색은 쓰지 않는다(헤더 색은 그날 전례). 독서 주기는 그날 적용되는 주기만 캡션으로 보인다(주일·대축일 '가해', 연중 평일 '2해', 다른 시기 평일은 없음 — 임시 규칙, docs/07 F-16).
- 성월 카드는 문구만 있다(추천 기도 목록은 기도 콘텐츠가 들어온 뒤).
- 커밋 이 미리 스테이징된 자리 화면 삭제까지 담아 단독으로는 컴파일되지 않는다(다음 커밋 에서 맞춰짐, squash 병합이면 영향 없음).

### 남은 일
- **사용자**: docs/08 스크린샷 확인 · iOS 실기기 VoiceOver(또는 Accessibility Inspector) 확인 · **docs/07 한국어 이름·제목 형식 검수**와 **CBCK 2026 매일미사 대조**(끝나야 출시 게이트 통과) ·
  **기기 백업 개인정보 결정**(Android 자동 백업·iCloud에 기도 기록 포함, docs/04 §6-3) · 임시 규칙 확인(설·한가위 표시, 7/5가 주일일 때, 성토요일 색, 위령의 날 테마 등 — 계획 §5).
- Android 13 이하 기기에서 CBCK 웹 인증서 경고(Sectigo R46 루트 없음, docs/08 §5-1) — 실기기 재확인, 필요하면 CBCK에 알림.
- 공식 앱이 설치된 기기에서 앱 우선 열기 확인(Android), iOS 유니버설 링크 여부.
- iOS UI 테스트 타깃 정식 추가, Dynamic Type 실시간 반영 실기기 확인, API 36 에뮬레이터 화면 확인.
- 디자인 카탈로그가 앱의 테마 모드가 아니라 시스템 다크 설정을 따른다(디버그 전용, 디자인 시스템에 매개변수 추가 필요).

---

# (완료) 골격 단계 — 문서 + 빌드되는 KMP 골격 (2026-10-03, PR #1~#6)

- 기준 계획: `~/.claude/plans/spicy-wishing-rainbow.md` 6장(실행 단계)·7장(검증)
- 이번 범위: **문서 + 빌드되는 KMP 골격**(디자인 토큰·테마·검증용 카탈로그). 제품 화면(P0 F1~F8)은 다음 단계.
- 패키지·번들 ID: `com.soo.oratio` (첫 스토어 업로드 전까지 변경 가능)

### 브랜치·PR 구성 (리뷰 편의를 위해 스택 구조)
| 브랜치 | PR 대상 | 내용 |
|---|---|---|
| `docs/poc-plan` | `main` | docs/01~05 (리서치, 제품, 디자인 시스템, 아키텍처, CBCK 신청서 초안) — **PR #1 병합(squash, 2026-10-02)** |
| `feat/kmp-scaffold` | `main` | 이 체크리스트, Gradle·모듈 골격, androidApp/iosApp 진입점 — **PR #2 병합(squash, 2026-10-02)** |
| `docs/sync-skeleton` | `main` | 골격 구현에 맞춘 docs/03·04 정정(전례력 API 확정, 디자인 시스템 구현 현황) |
| `feat/core-liturgy` | `main` | 전례 시기·전례색 엔진 + 테스트 |
| `feat/core-designsystem` | `feat/core-liturgy` | 토큰, OratioTheme, 폰트, 대비·줄바꿈 테스트, 카탈로그 화면 |
| `feat/skeleton-integration` | `feat/core-designsystem` | App() 연결, 양 플랫폼 실행 검증 기록 |

병합 순서: docs/sync-skeleton(아무 때나) / liturgy → designsystem → integration (#1·#2 squash 병합 후 스택을 main 위로 다시 쌓음)

### 체크리스트
### 1. 준비
- [x] 브랜치·워크트리 생성
- [x] 이 체크리스트 작성

### 2. 문서 (`docs/poc-plan` → PR #1 병합)
- [x] `docs/01-research.md` — 국내·해외 앱 비교, 리뷰 인용, 불만·기회, 라이선스, 통계, 출처
- [x] `docs/02-product.md` — 포지셔닝, 페르소나, 차별화, 정보 구조, 기능 리스트(P0 수용 기준), 검증 설계, 로드맵, 리스크
- [x] `docs/03-design-system.md` — 원칙, 토큰, 전례 테마 규칙, 타이포, 컴포넌트 명세, 접근성 기준
- [x] `docs/04-architecture.md` — 툴체인, 모듈, 라이브러리, 플랫폼 연동, 전례력 엔진 명세, 데이터·프라이버시
  - [x] 골격과 맞춤(PR #1 squash 커밋 d7e54d8에 포함): compileSdk **37**(CMP 1.12 AAR 요구) · targetSdk 36, KMP 모듈 DSL은 `kotlin { android { … } }`,
    iOS 검증 명령의 destination은 `platform=iOS Simulator,name=iPhone 16,OS=18.5` 또는 `generic/platform=iOS Simulator`
    (OS를 빼면 `OS:latest`로 해석되어 이 머신에서 exit 70)
- [x] `docs/05-cbck-license-request.md` — CBCK 저작권 사용 승인 신청서 초안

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
  - `shared`의 `LiturgicalColor.toOratioAccent()`·`themeAccent(day, pinned)`, 시계는 `App()`에서만 읽음(`297d5f2`)
  - 2026-10-03 → Green. 에뮬레이터 날짜를 바꿔 12-25 → Gold, 04-03 → Red 확인(날짜는 자동으로 되돌림)
- [x] `:shared` 테스트 — `ThemeAccentTest` 5개 × (androidHost, iosSimulatorArm64), 실패 0(`89cec6f`)
- [x] Android 시스템 바 아이콘 대비 — 시스템 설정 기준 명시적 `SystemBarStyle` + 카탈로그를 시스템 다크에 key로 묶음(`5bda520`).
  카탈로그 안 다크 토글은 Android 바에 전달되지 않음(한계, docs/06 §3-9. iOS 상태 표시줄은 따라 바뀜)
- [x] Android·iOS 실행, 스크린샷, 한글 줄바꿈·폰트·테마·배율 확인 — `docs/06-skeleton-verification.md`, `docs/assets/skeleton/`
  - Android: 라이트·다크, 고대비 + 배율 200%, 줄바꿈 100%·200%, font_scale 2.0(× 배율 200%), 굵기 카드
  - iOS: 라이트·다크(실행 중 전환), Dynamic Type 최대(재실행 후 반영)
  - [x] iOS 이번 빌드로 줄바꿈 비교(100%·200%, 긴 어절)·굵기 카드 캡처 — 커밋하지 않은 임시 XCUITest 프로젝트가
    설치된 앱을 bundle id로 구동(docs/06 §3-3, §3-5, §3-6)
  - [x] 테마 5색 × 라이트/다크 10개 조합을 양 플랫폼에서 캡처, 스위치 트랙·종이 픽셀이 토큰 hex와 20건 일치(docs/06 §3-7)
  - [x] Android TalkBack 14.2 실행 — 76개 항목 낭독 문장을 TalkBack 로그로 확인(라벨·상태·순서). iOS는 XCUITest 접근성 스냅샷으로 대신(docs/06 §3-10)
  - [ ] iOS 실기기 VoiceOver 또는 Accessibility Inspector 확인 — 사람이 해야 함(계획 §7 완료 조건, 사용자 확인 대기)
- [x] 앱 크기 기록, README 빌드 방법
  - debug APK 18,591,992 B, iOS debug .app 60,616 KB(통합 직전 54,276 KB, 차이는 카탈로그·엔진 코드 링크)
- [x] 리뷰 섹션 작성
- [ ] 두 플랫폼 스크린샷을 사용자에게 보여 확인받기(계획 §7 완료 기준)
- [ ] iOS 스크린 리더 사람 확인(위 항목) 또는 사용자의 명시적 면제(계획 §7 완료 기준)

### 리뷰
### 한 일 (`feat/skeleton-integration`)
- `App()`이 오늘 날짜(`kotlin.time.Clock` → 시스템 시간대 → `LocalDate`)로 전례일을 구하고, 그 전례색의 accent로 `DesignCatalog`를 연다.
  매핑(`toOratioAccent`, 백색 → Gold)과 `themeAccent(day, pinned)`는 `shared`에만 있고 core 모듈은 서로 모른다.
- `:shared`에 `withHostTest {}` + `commonTest`(kotlin-test)를 연결하고 매핑 테스트 5개를 추가했다.
- Android 시스템 바: 원인(시스템 설정을 따르는 바 vs 저장된 상태를 따르는 카탈로그)을 재현한 뒤, 명시적 `SystemBarStyle`(투명 바)과
  `key(isSystemInDarkTheme())`로 고쳤다. `MainActivity`는 `App()` 호스팅만 한다.
- 검증 기록 `docs/06-skeleton-verification.md`, 스크린샷 14장, README 갱신.
- 보완 검증(검증자 지적 반영): iOS 줄바꿈 100%·200%·굵기 카드, 테마 10개 조합 × 2플랫폼, Android TalkBack 낭독, Android 글꼴 2.0 × 200% 긴 어절.
- 2차 보완: 시스템 다크 설정을 바꿀 때 남는 카탈로그 상태 기록 정정(Android는 설정별로 따로 남아 돌아오면 되살아남, iOS는 매번 처음 값 — 두 플랫폼 재현),
  Android 200% 줄바꿈 전/후·굵기 카드 그림 추가, 200% 어절 중간 끊김 목록 보충. 앱 코드는 `App()` 주석만 고침.

### 검증 근거
- `./gradlew :core:liturgy:allTests :core:designsystem:allTests :shared:allTests --no-build-cache`(결과 삭제 후): 37·59·5개 × 2타깃 = 202회, 실패 0.
- 매핑을 일부러 틀리게 바꾸면 `ThemeAccentTest` 5개 중 4개 실패 → 테스트가 실제로 검사함을 확인하고 되돌림.
- `:androidApp:clean :androidApp:assembleDebug` 2회 모두 18,591,992 B. xcodebuild `** BUILD SUCCEEDED **`, .app 60,616 KB.
- 에뮬레이터(API 33)·시뮬레이터(iOS 18.5)에 새로 설치해 스크린샷을 찍고 한 장씩 눈으로 확인했다(관찰 내용은 docs/06 §3).
- 보완 검증: iOS는 임시 XCUITest 4개 `** TEST SUCCEEDED **`(앱 코드 변경 없음), 테마 픽셀 대조 20/20 일치, TalkBack 낭독 76건·U+2060 0개.
- 2차 보완: Android는 `uiautomator dump`로 라이트→다크→라이트→다크 각 단계의 헤더·선택 칩을 읽음, iOS는 임시 XCUITest 2개 `** TEST SUCCEEDED **`
  (`XCUIDevice.appearance`로 실행 중 외관 전환). 원인은 runtime-saveable `SaveableStateRegistryImpl.performSave` 소스로 확인.

### 계획과 다른 점
- 계획 §6-1의 단일 브랜치 대신 스택 브랜치 5개로 나눴다(위 표).
- iOS 화면 조작은 저장소에 없는 임시 XCUITest 프로젝트로 했다(커밋하지 않음). 정식 UI 테스트 타깃은 후속.
- 접근성 행: Android는 TalkBack을 실제로 켜고 키보드 이벤트로 이동하며 로그로 낭독 문장을 확인했다(음성은 듣지 않음).
  iOS는 시뮬레이터에 VoiceOver가 없어 XCUITest 접근성 스냅샷으로 대신했고, 실기기 VoiceOver·Accessibility Inspector는 사용자 확인 대기.
- 고대비는 Green만 화면으로 봤다. 고대비 포함 모든 조합의 대비는 단위 테스트가 강제한다.
- Android 시스템 바는 시스템 다크 설정만 따른다(카탈로그 안 토글은 core API를 늘리지 않고는 호스트에 닿지 않음). 그 대신 시스템 설정이 바뀌면 카탈로그는 그 테마로 시작한다.
  Android는 처음 바꾸는 설정이면 처음 값, 앞서 쓰던 설정으로 돌아오면 그 설정의 이전 상태(카탈로그 안 다크 토글 포함)가 되살아난다. iOS는 매번 처음 값.
  iOS 상태 표시줄은 카탈로그 안 토글에도 따라 바뀌었다(원인은 확인하지 않음).
- docs 스크린샷 14장 중 8장은 여러 화면을 붙인 합성 이미지다: 2화면 `android-light-dark`·`android-today-accent`·`ios-light-dark`,
  3화면 `android-fontscale-max`·`ios-linebreak-200`, 10화면 대조표 `android-theme-matrix`·`ios-theme-matrix`,
  `android-linebreak-200`(스크롤하며 겹쳐 찍은 화면 5장을 이어 붙여 보정 전/후 두 칸으로 나눔). 나머지 6장은 한 화면(또는 그 일부)이다.

### 남은 문제 · 후속
- 테마 설정을 `shared`로 올려(설정 저장소) 카탈로그·제품 화면의 다크 상태로 Android `SystemBarStyle`·iOS 상태 표시줄을 정한다.
- 날짜는 실행할 때 한 번 읽는다 → F1에서 날짜·시간대 변경 구독.
- 기념일은 시기 색 유지, 대축일·축일은 자기 색(엔진에 celebration·`seasonColor`가 생긴 뒤 `themeAccent` 확장).
- iOS 실기기 VoiceOver(완료 조건), 한국어 기기에서 TalkBack 음성 확인, iOS UI 테스트 타깃 정식 추가, 시뮬레이터 Dynamic Type 실시간 미반영의 실기기 확인.
- 카탈로그 −/+ 버튼·선택 칩이 기호(−, +, ✓)까지 읽힘 → `feat/core-designsystem`의 `StepButton`·`AccentChip`에서 기호를 semantics에서 제외.
- Xcode ld 경고(ICU 객체 18.5 vs 배포 대상 16.0), release 빌드·IPA 크기 측정은 출시 준비 단계에서.
- CBCK 2026 픽스처 사람 대조, 성토요일 색 감수(엔진 이월 항목).
