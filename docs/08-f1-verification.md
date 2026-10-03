# 08. F1 오늘 검증 기록

> 목적: P0 1단계(앱 기반 + F1 오늘)의 마지막 브랜치 `feat/today-f1`에서 오늘 화면이 [02-product.md](02-product.md) §8-2 수용 기준대로 동작하는지,
> 계획 §4(검증)의 항목별로 **실행한 명령과 실제로 본 결과**를 남긴다. 형식은 [06-skeleton-verification.md](06-skeleton-verification.md)를 따른다.
>
> - 검증일: 2026-10-03 · 브랜치 `feat/today-f1`(`feat/app-foundation` 위). 커밋 해시는 적지 않는다(squash 병합으로 바뀐다).
>   기기 확인은 작성자가 리베이스 전 빌드로 했고, 독립 검증이 리베이스 후 빌드로 핵심 흐름(헤더·기록 유지·부활 삼종기도·자정 전환·매일미사 주소·큰 글자)을 다시 확인했다.
>   그 뒤의 마무리 수정(독서 주기 표시 규칙, 날짜가 바뀌면 링크 실패 카드 정리, 개발자 메뉴 안내 문구)은 단위 테스트와 최종본 Android 화면으로 확인했다(§6).
> - 스크린샷은 `assets/f1/`에 여러 화면을 이어 붙인 뒤 긴 변 1200px로 줄여(`sips -Z 1200`) 담았다. 원본은 커밋하지 않았다.
> - 매일미사·성경 웹 페이지는 열리는지만 확인했다. 본문은 읽거나 저장하지 않았고, 스크린샷에도 넣지 않았다(주소 표시줄만 확인).

## 1. 요약

| 항목 | 판정 | 한 줄 결과 |
|---|---|---|
| 단위 테스트 | 통과 | 4개 모듈 × 2타깃 585개, 실패 0(`scripts/test-counts.sh` OK, 최종본). shared 69 · 69(오늘 화면 24 + 테마 규칙 4 추가, 자리 화면 3 삭제). 변이 검사 5건 모두 잡힘 |
| 빌드·크기 | 기록 | 최종본 debug APK 24,676,220 B, iOS debug .app 71,236 KB, `** BUILD SUCCEEDED **` |
| 오늘 화면 (2026-10-03) | 통과 | 양 플랫폼 라이트·다크: 날짜 줄, "연중 시기 · 녹색 / 연중 제26주간 토요일", 독서 주기, 성월 카드 "10월 묵주 기도 성월", 체크리스트 기본값(삼종기도·묵주기도), 바로가기 2개 |
| 기도일 경계 03:00 | 통과 | "어제의 기도 · 10월 2일 (금)" + 안내 → 03:00이 지나면 재시작 없이 "오늘의 기도", 날마다 따로 기록(양 플랫폼) |
| 부활 삼종기도 | 통과 | 2026-04-05 02:59:30 → 부활 헤더 + 4/4 목록 "삼종기도" → 03:00 후 "부활 삼종기도"(양 플랫폼) |
| 자정 전환 | 통과 | 2026-05-24 23:59:30 → 자정에 헤더가 연중(교회의 어머니 기념일)으로, 체크리스트는 5/24 "부활 삼종기도" 유지. 테마는 Red → Green, 헤더 견본은 백색(기념일 테마 규칙) |
| 기록 유지·다음 기도일 | 통과 | 체크 → 앱 종료 → 재실행 후 유지(양 플랫폼). Android 기기 시계를 10/4로 → 45초 안에 재시작 없이 10/4, 목록 비어 있음. 시계 복귀 + 앱 복귀 → 10/3 기록 그대로 |
| 비행기 모드 | 통과 | Android 비행기 모드에서 재실행해도 같은 헤더·성월·체크리스트 |
| 바로가기 | 통과(Android 13 웹 인증서 경고 — §5-1) | 매일미사 → `https://missa.cbck.or.kr/DailyMissa/20261003`(Android Chrome, iOS Safari), 성경 → `https://bible.cbck.or.kr`. 브라우저·스토어를 끄면 "매일미사를 열지 못했어요" 카드 → "웹에서 열기"로 열림 |
| 빈 체크리스트 | 통과 | 나에서 모두 끄면 EmptyState "매일 바칠 기도를 골라 볼까요?" + "기도 고르기" → 나 탭 |
| 큰 글자 | 통과 | Android font_scale 2.0, iOS AX5(가장 큰 접근성 크기)에서 잘림 없음. 긴 기념일 이름은 어절 단위로 줄바꿈 |
| 접근성 | Android 통과 · iOS 사람 확인 대기 | TalkBack 14.2 로그: 헤더 "연중 시기, 녹색, 연중 제26주간 토요일. Heading" 한 덩어리, 체크리스트 "완료됨. 삼종기도. Check box". iOS는 XCUITest 접근성 스냅샷(라벨·값)으로 대신 |

완료 기준(계획 §4) 중 사람이 해야 하는 것이 남아 있다.

1. 두 플랫폼 스크린샷을 사용자에게 보여 확인받는다(이 문서의 그림).
2. iOS 실기기 VoiceOver(또는 Mac Accessibility Inspector)로 헤더 한 덩어리 낭독·체크 상태를 확인받는다(§3-11, docs/06 §6-5와 같은 항목).
3. 한국어 전례일 이름·제목 형식 검수(docs/07)와 CBCK 2026 매일미사 대조 — 출시 게이트가 막고 있다(§4).

## 2. 환경

| 항목 | 값 |
|---|---|
| macOS | 26.5.1 (25F80) |
| Xcode | 26.6 (17F113) |
| JDK | Corretto 17.0.13 |
| Gradle / Kotlin / CMP / AGP | 9.5.1 / 2.4.20 / 1.12.1 / 9.3.1 |
| Android 에뮬레이터 | **`Oratio_D_Pixel_3a_API_33`** — `Pixel_3a_API_33_arm64-v8a`와 같은 기기 프로필(pixel_3a, 1080×2220, 440dpi)·같은 시스템 이미지(android-33 google_apis arm64)로 새로 만든 AVD, 제스처 내비게이션, 기기 언어 en-US. `emulator-5556` |
| iOS 시뮬레이터 | **`Oratio-D iPhone 16`** — iPhone 16 · iOS 18.5 (22F77)로 새로 만든 시뮬레이터 |
| 시간대 | Asia/Seoul (에뮬레이터·시뮬레이터·호스트 동일) |

- 전용 기기를 따로 만든 이유: 같은 시각에 다른 검증 에이전트가 기존 `emulator-5554`와 iPhone 16(C4D26A34…)에 자기 빌드를 다시 설치하며 쓰고 있었다(11:07에 이 브랜치 빌드가 덮어써진 것을 확인).
  두 기기에서 찍은 결과는 쓰지 않았고, 모든 기기 결과는 위 전용 기기에 이 브랜치 빌드를 새로 설치해서 얻었다.
- 새 AVD에서 시스템 "Viewing full screen" 첫 실행 안내가 앱 설치 전(11:09:36)부터 떴다. 기존 AVD와 같게 `settings put secure immersive_mode_confirmations confirmed`로 끈 뒤 찍었다(앱과 무관).

## 3. 검증 표 (계획 §4)

### 3-1. 단위 테스트

```bash
bash -c 'shopt -s nullglob; rm -rf */build/test-results core/*/build/test-results'   # zsh는 일치 없는 glob에서 rm 전체를 건너뛴다
./gradlew allTests --no-build-cache --max-workers=4      # BUILD SUCCESSFUL, 테스트 태스크 8개 모두 실행(UP-TO-DATE 없음)
scripts/test-counts.sh                                    # test-counts: OK
```

| 모듈 | 타깃 | XML 파일 | 테스트 | 실패·건너뜀 |
|---|---|---|---|---|
| `core/liturgy` | jvmTest · iosSimulatorArm64Test | 19 · 17 | 117 · 111 | 0 |
| `core/designsystem` | testAndroidHostTest · iosSimulatorArm64Test | 8 · 10 | 64 · 79 | 0 |
| `core/data` | jvmTest · iosSimulatorArm64Test | 4 · 4 | 38 · 38 | 0 |
| `shared` | testAndroidHostTest · iosSimulatorArm64Test | 10 · 10 | **69 · 69** | 0 |
| 합계 | | | 585 | 0 |

이번 브랜치에서 바뀐 `shared` 테스트(44 → 68):

- `ThemeAccentTest` 5 → 9: 등급 13단계 전부(홍색 전례일 · 녹색 시기 — 1–8단계 Red, 9–13단계 Green), 날짜 사례
  (05-29·05-25·10-01 기념일 Green, 2025-05-29 부활 시기 Gold, 09-20 Red, 05-31·06-07·12-08·11-01·11-22·2027-02-22 Gold, 11-02 Violet, 02-17 설 Green),
  기념일에 헤더 색(홍)과 테마(Green)가 갈리는 것, 전례일 날에도 고정 색이 이기는 것. 기존 5개는 그대로 통과.
- `TodayUiStateTest` 15(새로): 2026-10-03 전체 상태, 헤더 낭독 문장, 02:30/03:00 기도일, 04-05 01:00·03:00, 05-25 00:30·03:00, 05-29 기념일 헤더,
  09-20·12-08 대축일, 02-17 설·07-05 신심 미사 줄, 성월 문구, 켠 항목만·순서·기록, 빈 목록, **2026년 365일 전부에서 "부활 삼종기도"는 4/5–5/24 기도일에만**,
  달력 날짜·기도일을 각각 다른 날로 묻는지(가짜 달력), 경계 설정 안내, 날짜 라벨.
- `TodayViewModelTest` 8(새로, 가상 시간 시계): 03:00에 재시작 없이 전환, **03:00을 넘는 순간의 체크도 화면에 보이던 기도일(10/2)로 기록**되고 새 기도일은 비어 있음,
  체크 해제, 부활·성령 강림 프리셋 시각의 전환, 나에서 켠 항목 반영, 링크 실패 → 웹 → 해제·닫기, 매일미사는 기도일이 아니라 달력 날짜로 연다.
- `TodayPlaceholderTest` 3 삭제(자리 화면 삭제). 날짜 라벨 검사는 `TodayUiStateTest.dateLabels`로 옮겼다.

변이 검사(테스트가 실제로 잡는지, 각각 되돌림 — `git diff`로 확인):

| 바꾼 것 | 실패한 테스트 |
|---|---|
| 삼종기도 이름을 기도일이 아니라 달력 날짜의 시기로 | TodayUiStateTest 3, TodayViewModelTest 2 |
| 매일미사를 달력 날짜 대신 기도일로 열기 | TodayViewModelTest 1 |
| 테마를 등급 없이 `day.color`로 | ThemeAccentTest 3 |
| 나에서 끈 항목도 체크리스트에 보이기 | TodayUiStateTest 5, TodayViewModelTest 1 |

### 3-2. 빌드·크기

```bash
./gradlew :androidApp:clean :androidApp:assembleDebug --max-workers=4          # 리베이스 전 2회 24,622,708 B, 최종본 24,676,220 B
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'platform=iOS Simulator,name=iPhone 16,OS=18.5' -derivedDataPath <scratch>/DD build   # ** BUILD SUCCEEDED **
du -sk <scratch>/DD/Build/Products/Debug-iphonesimulator/Oratio.app                                   # 71236
```

| | 골격(docs/06 §4) | 이번(최종본) |
|---|---|---|
| Android debug APK | 18,591,992 B | 24,676,220 B |
| iOS debug .app (시뮬레이터) | 60,616 KB | 71,236 KB |

늘어난 몫은 앱 기반(B: Room·DataStore·Navigation 3·Lifecycle) + 엔진 P0 데이터(A) + 컴포넌트·아이콘(C) + 오늘 화면이다. 모듈별로 나눠 재지는 않았다. release 빌드 크기는 출시 준비 단계에서 잰다.

### 3-3. 오늘 화면 (2026-10-03, 기본 설정)

```bash
adb -s emulator-5556 install <apk>; adb -s emulator-5556 shell am start -W -n io.github.sooppark.oratio/.MainActivity
adb -s emulator-5556 shell cmd uimode night yes|no                               # 시스템 다크
xcrun simctl install <UDID> Oratio.app; xcrun simctl launch <UDID> io.github.sooppark.oratio
xcrun simctl ui <UDID> appearance dark|light
```

![Android 라이트·다크](assets/f1/android-today-light-dark.png)

![iOS 라이트·다크](assets/f1/ios-today-light-dark.png)

- 위에서부터: "10월 3일 토요일" → 녹색 견본 + "연중 시기 · 녹색" → 제목 "연중 제26주간 토요일" → "독서 주기 2해"(최종본; 리베이스 전 빌드는 "가해 · 2해") →
  성월 카드("이달의 성월 / 10월 묵주 기도 성월") → "오늘의 기도" 카드(삼종기도·묵주기도, 둘 다 미완료) →
  "바로가기 / 공식 앱이 있으면 앱으로, 없으면 웹으로 열립니다" + 매일미사·성경 버튼(바깥 열기 아이콘).
- 테마 Green(버튼 글자·선택 탭 막대). 다크에서도 같은 구성이고, 상태 표시줄·내비게이션 아이콘이 배경 위에서 읽힌다(Android 흰 아이콘, iOS 흰 글자).
- 두 플랫폼의 문구·순서가 같다. 10/3은 기념일이 없는 평일이라 등급 꼬리표가 없다.

### 3-4. 기도일 경계 03:00 (나 › 개발자 › "오늘 02:59:30")

![Android 03:00 전환](assets/f1/android-boundary-0300.png)

![iOS 03:00 전환](assets/f1/ios-boundary-0300.png)

- 왼쪽: 프리셋 직후. 헤더는 그대로 10/3인데 체크리스트 제목이 "어제의 기도 · 10월 2일 (금)", 안내 "새벽 3시까지는 어제 기도로 기록돼요". 10/2에는 기록이 없어 둘 다 빈 칸.
- 가운데: 02:59:4x에 묵주기도 체크 → 10/2에 기록.
- 오른쪽: 약 35초 뒤(03:00 경과) 앱을 그대로 둔 채 "오늘의 기도"로 바뀌었다. 10/3 목록에는 앞서(§3-7) 체크한 삼종기도만 완료이고, 묵주기도(10/2 기록)는 비어 있다 → 기도일마다 따로 저장된다.
- 상태 표시줄 시각(11:15 등)은 실제 시각이다. 프리셋은 앱의 시계만 옮긴다(docs/04 §2-4).

### 3-5. 부활 삼종기도 (프리셋 "2026-04-05 02:59:30") · 3-6. 자정 전환 (프리셋 "2026-05-24 23:59:30")

![Android 부활·성령 강림 프리셋](assets/f1/android-easter-pentecost.png)

![iOS 부활·성령 강림 프리셋](assets/f1/ios-easter-pentecost.png)

왼쪽 두 장(부활):
- 02:59:30: 헤더는 달력 날짜 4/5 — 금색 견본 + "부활 시기 · 백색" + 꼬리표 "대축일", 제목 "주님 부활"(대축일 강조: 명조 28). 테마 Gold. 4월이라 성월 카드 없음.
  체크리스트는 기도일 4/4(성토요일, 파스카 성삼일): "어제의 기도 · 4월 4일 (토)", **"삼종기도"**.
- 33초 뒤: "오늘의 기도", **"부활 삼종기도"**. 재시작 없음.

오른쪽 두 장(성령 강림 → 월요일):
- 23:59:30: "부활 시기 · 홍색 [대축일] / 성령 강림", 테마 Red, 성월 카드 "5월 성모 성월", "오늘의 기도"에 "부활 삼종기도".
- 자정 후: 헤더 "5월 25일 월요일 / 연중 시기 · 백색 [기념일] / 교회의 어머니 복되신 동정 마리아 / 연중 제8주간 월요일".
  **견본은 백색(금색)인데 테마는 Green**(버튼·탭 막대) — 기념일은 시기 색을 유지한다는 테마 규칙(docs/03 §3-3)이 기기에서도 보인다.
  체크리스트는 아직 5/24: "어제의 기도 · 5월 24일 (일)", **"부활 삼종기도"**. 03:00의 "삼종기도" 전환은 3시간을 기다리지 않고 `TodayViewModelTest.pentecostMidnightTurnsTheHeaderButNotTheChecklist`(가상 시간)로 확인했다.

### 3-7. 기록 유지 · 다음 기도일 · 비행기 모드

![체크 → 종료 → 재실행 (Android 2장, iOS 2장)](assets/f1/persist-android-ios.png)

```bash
adb -s emulator-5556 shell am force-stop io.github.sooppark.oratio && adb -s emulator-5556 shell am start -W …   # Android
app.terminate(); app.launch()                                                                                    # iOS (임시 XCUITest)
```

- 삼종기도를 체크하면 체크 상자 + "완료됨" 글자. 앱을 강제 종료하고 다시 켜도 유지(양 플랫폼). uiautomator: 삼종기도 행 `checkable=true checked=true`. iOS 스냅샷: `Button '삼종기도', value: 완료됨, Selected`.
- 다음 기도일(Android, 실제 기기 시계): `adb root` → `settings put global auto_time 0` → `date 100409002026.00`(10/4 09:00)을 앱을 켠 채 실행 →
  **45초 안에**(TodayProvider의 60초 재확인) 재시작 없이 "10월 4일 일요일 / 연중 제27주일", "오늘의 기도"의 두 항목 모두 빈 칸(아래 §3-8 그림 오른쪽).
  `auto_time 1`로 되돌리고 홈 → 앱 복귀하자 즉시 10/3으로 돌아왔고 삼종기도 완료가 그대로였다(복귀 시 `refresh()`).
- 비행기 모드: `cmd connectivity airplane-mode enable` → 앱 종료·재실행 → 같은 헤더("연중 시기, 녹색, 연중 제26주간 토요일")·성월·체크리스트. 끝난 뒤 해제.

### 3-8. 바로가기 · 실패 안내 · 빈 체크리스트

![실패 카드 · 빈 체크리스트 · 다음 기도일 (Android)](assets/f1/android-failure-empty-nextday.png)

- **매일미사(Android)**: 버튼 → `ActivityTaskManager: START u0 {act=android.intent.action.VIEW dat=https://missa.cbck.or.kr/... cmp=com.android.chrome/…}`
  (공식 앱 `pk.catholic.missa`가 없어 웹 단계). Chrome 첫 실행 화면을 넘긴 뒤 주소 표시줄(`url_bar`) = **`https://missa.cbck.or.kr/DailyMissa/20261003`**.
  다만 이 에뮬레이터의 Chrome 109는 **`NET::ERR_CERT_AUTHORITY_INVALID`** 경고 페이지를 띄웠다 → §5-1.
- **성경(Android)**: 주소 표시줄 `https://bible.cbck.or.kr`.
- **매일미사(iOS)**: 버튼 → Safari가 앞으로 와서 주소 칸 값 **`https://missa.cbck.or.kr/DailyMissa/20261003`**(XCUITest로 주소 칸을 눌러 읽음). 인증서 경고 없음.
- **실패 안내(왼쪽)**: Chrome과 Play 스토어를 잠시 끄고(`pm disable-user --user 0 com.android.chrome`, `com.android.vending`, 웹 VIEW를 받을 앱 없음 확인) 매일미사 →
  오류 화면 대신 카드 "매일미사를 열지 못했어요 / 웹에서 열거나, 스토어에서 공식 앱을 받아 볼 수 있어요." + 웹에서 열기 · 스토어에서 받기 · 닫기.
  Chrome을 다시 켜고 "웹에서 열기" → 같은 날짜 주소가 열렸고, 앱으로 돌아오니 카드가 사라졌다. 끝난 뒤 Play 스토어도 다시 켰다.
- **빈 체크리스트(가운데)**: 나에서 삼종기도·묵주기도를 끄면 "매일 바칠 기도를 골라 볼까요? / 나 탭에서 삼종기도나 묵주기도를 켜면 이곳에서 하루하루 체크할 수 있어요." + "기도 고르기" →
  누르면 나 탭. 다시 켜서 기본값으로 돌렸다.
- 오른쪽은 §3-7의 다음 기도일(10/4) 화면이다.

### 3-9. 큰 글자

![Android font_scale 2.0](assets/f1/android-font-2x.png)

![iOS AX5](assets/f1/ios-ax5.png)

- Android `settings put system font_scale 2.0`: 위 → 스크롤 중간 → 긴 기념일 제목(5/25, "교회의 어머니 복되신 / 동정 마리아"). 모든 글자가 카드·버튼 안에 들어가고 어절 사이에서만 줄이 바뀐다.
  바로가기 두 버튼은 한 줄에 나란히 남는다. 맨 위 시계 글자가 상태 표시줄 높이를 넘는 것은 시스템 UI 동작이다(docs/06 §6-9와 같음).
- iOS `xcrun simctl ui <UDID> content_size accessibility-extra-extra-extra-large` 후 재실행: 같은 세 화면. 잘림 없음. "어제의 기도 · 5월 24일 / (일)"처럼 괄호 묶음이 다음 줄로 넘어간다(어절 단위 규칙).
- 끝난 뒤 `font_scale 1.0`, `content_size large`.

### 3-10. 테마 (이번 브랜치의 규칙 변경)

- 단위 테스트: §3-1의 `ThemeAccentTest`. 규칙은 `pinned ?: (if (day.rank.isFeastOrHigher) day.color else day.seasonColor)`.
- 기기: 프리셋만으로 Green(10/3) → Gold(부활 대축일) → Red(성령 강림) → Green(교회의 어머니 기념일, 견본은 백색)이 앱을 다시 켜지 않고 바뀌었다(§3-4~3-6 그림의 버튼·탭 막대 색).
  2026-09-20(Red)·05-29(Green, 헤더 홍색)·12-08(Gold)은 프리셋이 없어 단위 테스트로만 확인했다.

### 3-11. 접근성

**Android TalkBack 14.2** — docs/06 §3-10과 같은 방법: TalkBack 로그 단계를 verbose로(TalkBack은 설정을 기기 보호 저장소
`/data/user_de/0/com.google.android.marvin.talkback/shared_prefs/`에 두므로 그 파일에 `pref_log_level=2`), 오늘 화면을 새로 띄운 뒤
키보드 장치(`qwerty2` = `/dev/input/event12`)에 Alt+→ 커널 이벤트 20번. 낭독 문장은 logcat의 `Actors: act() … action=SPEAK text="…"`.

| 순서 | TalkBack이 읽은 문장 | 힌트 |
|---|---|---|
| 1 | 10월 3일 토요일 | |
| 2 | **연중 시기, 녹색, 연중 제26주간 토요일. Heading** | |
| 3 | 독서 주기 2해 (연중 평일은 평일 주기만 — docs/07 F-16) | |
| 4 | 이달의 성월. 10월 묵주 기도 성월 | |
| 5 | 오늘의 기도. Heading | |
| 6 | **완료됨. 삼종기도. Check box** | Press Alt + ENTER to toggle |
| 7 | **완료 안 됨. 묵주기도. Check box** | Press Alt + ENTER to toggle |
| 8–9 | 바로가기. Heading / 공식 앱이 있으면 앱으로, 없으면 웹으로 열립니다 | |
| 10–11 | 매일미사. Button / 성경. Button | Press Alt + ENTER to **공식 앱이나 웹에서 열기** |
| 12–15 | selected. 오늘. Tab. 1 of 4. In list. 4 items / 기도. Tab. 2 of 4 / 함께. Tab. 3 of 4 / 나. Tab. 4 of 4 | |

- 헤더는 색 견본·꼬리표를 포함해 heading 한 덩어리다. 체크 상자의 ✓와 보이는 "완료됨" 글자는 따로 읽히지 않고 상태 설명으로 한 번만 나온다.
- 성월 카드는 두 줄이 한 문장으로 묶인다. 순서는 화면 위 → 아래 → 하단 탭.
- 끝난 뒤 TalkBack을 끄고(`enabled_accessibility_services` 삭제, `accessibility_enabled 0`) 설정 파일을 원래대로 돌리고 `adb unroot`.

**iOS (대체 수단)**: 커밋하지 않은 임시 XCUITest 프로젝트(docs/06 §3-3과 같은 방식, 설치된 앱을 bundle id로 구동)의 `app.debugDescription`:

- `Other '연중 시기, 녹색, 연중 제26주간 토요일'` 한 요소, `Other '이달의 성월, 10월 묵주 기도 성월'`,
  `Button '삼종기도', value: 완료 안 됨` / 체크 후 `value: 완료됨, Selected`, `Button '매일미사'`, 탭 `Button '오늘', Selected`.
- 전례일 헤더 라벨은 프리셋마다 바뀐다: "부활 시기, 백색, 주님 부활, 대축일", "부활 시기, 홍색, 성령 강림, 대축일",
  "연중 시기, 백색, 연중 제8주간 월요일, 교회의 어머니 복되신 동정 마리아, 기념일".
- 실기기 VoiceOver 낭독은 사람 확인 대기(§1).

참고: 낭독 순서는 컴포넌트 규칙대로 "시기, 색, 주간, 전례일 이름, 등급"이다. 엔진의 `accessibilitySummary`("시기, 색, 전례일 이름 등급, 주간")와는 전례일이 있는 날 순서가 다르다.
전례일이 없는 날은 두 문장이 같다(`TodayUiStateTest.headerIsReadAsOnePhrase`). → §5-4.

## 4. F1 수용 기준 ([02-product.md](02-product.md) §8-2)

| 수용 기준 | 상태 | 근거 |
|---|---|---|
| 헤더에 시기·주간·전례일 이름과 등급·색 이름을 텍스트로 | 완료 | §3-3~3-6 그림, `TodayUiStateTest`(10/3·05-29·09-20·12-08·04-05·05-25) |
| 기기 안 계산, 비행기 모드에서도 같은 결과 | 완료 | `core:liturgy`는 시계·네트워크 없는 순수 함수. §3-7 비행기 모드 |
| 2026 CBCK 발표값 일치 (9/20 대축일, 7/5 신심 미사, 5/29 기념일, 12/8, 설·한가위 [백]) | **부분 — 사람 대조 대기** | 엔진 테스트(`CbckFixturesTest` 등) 통과, 화면 표시는 `TodayUiStateTest`. CBCK 매일미사와의 사람 대조·docs/07 이름 검수 전이라 출시 게이트가 막는다(`./gradlew :core:liturgy:jvmTest -Poratio.releaseGate=true` → `ReleaseGateTest` 2개 실패: 미검수 문자열·미대조 픽스처, 2026-10-03 확인). 설·한가위는 "설 기원 미사" 줄만 보이고 기원 미사의 색([백])은 화면에 쓰지 않는다(§5-3) |
| 성월은 문구와 추천 기도로만, 테마 색 불변 | 부분 | 문구 카드 완료·테마 불변(§3-10). **추천 기도 목록은 아직 없음**(기도 콘텐츠가 들어오는 F2·F3 이후) |
| 테마 우선순위(고정 > 대축일·축일 > 시기), 날짜가 바뀌면 재시작 없이 갱신 | 완료 | `ThemeAccentTest`, §3-4~3-7 |
| └ 기념일은 헤더에 그날 색, 테마는 시기 색 (05-29 홍색·Green) | 완료 | `ThemeAccentTest.headerColourAndThemeDifferOnAMemorial`, `TodayUiStateTest.memorialHeaderNamesItsOwnColour`, 기기는 5/25(백색 견본·Green) |
| 장미색 기본 미사용 | 완료 | 엔진이 장미색을 내지 않음, `ThemeAccentTest.datedCases2026`(12-13 Violet) |
| 켠 항목 체크/해제, 기도일(03:00) 기준 저장 | 완료(54일·9일기도 항목은 F3) | §3-4·3-7, `TodayViewModelTest` |
| 부활 시기에만 "부활 삼종기도" | 완료(체크리스트. 알림은 F5) | §3-5·3-6, `TodayUiStateTest.easterAngelusOnlyOnPrayerDaysOfEasterTime`(2026년 전체) |
| 매일미사·성경: 공식 앱 → 웹, 본문 미표시, 실패 시 대안 안내 | 완료(공식 앱 경로는 단위 테스트만) | §3-8. 공식 앱이 설치된 기기는 없어 앱 우선 순서는 `LaunchPlanTest`로만 확인. Android 13 웹 인증서 경고는 §5-1 |
| 스크린 리더가 헤더를 한 덩어리로 | Android 완료 · iOS 사람 확인 대기 | §3-11 |
| 열린 질문: 00:00–02:59 표시 | 해소 | 헤더·테마·매일미사 = 달력 날짜, 체크리스트 = 기도일 + "어제의 기도 · 날짜" 제목과 안내, 삼종기도 이름은 기도일의 시기, 체크는 화면의 기도일로 기록(docs/02 §8-2에 반영) |

## 5. 알려진 문제와 후속

1. **Android 13의 CBCK 웹 인증서 경고**: `missa.cbck.or.kr`·`bible.cbck.or.kr` 인증서는 `Sectigo Public Server Authentication Root R46`(2021년 루트)으로 이어지고,
   서버가 교차 서명 체인을 보내지 않는다. API 33 이미지의 시스템 인증서 저장소에는 이 루트가 없어(`/system/etc/security/cacerts/e071171e.0` 없음) Chrome 109가
   `NET::ERR_CERT_AUTHORITY_INVALID`를 띄웠다. API 36 이미지(`Small_Phone` AVD를 읽기 전용으로 잠시 부팅)에는 같은 파일이 있다. iOS 18.5 Safari는 경고 없음.
   → 앱은 올바른 주소를 열었고 고칠 수 있는 것은 없다. 루트 갱신이 없는 오래된 Android 기기 사용자는 공식 앱이 있어야 매끄럽다. 실기기(Android 13 이하)에서 다시 확인하고,
   필요하면 CBCK 웹 담당에 체인 문제를 알린다(05 신청서와 별개).
2. **공식 앱으로 열기**: 에뮬레이터에 매일미사·가톨릭성경 앱이 없어 Android 앱 우선 경로는 기기에서 못 봤다(`LaunchPlanTest`만). 실기기에서 앱을 설치하고 확인한다.
   iOS는 URL 스킴을 몰라 웹을 연다(유니버설 링크면 앱으로 열림 — 미확인).
3. **설·한가위 [백] 표시**: 헤더 색은 그날 전례(녹색)이고 "설 기원 미사"는 이름 줄만 있다. 기원 미사 색을 화면에 쓸지는 docs/07 임시 규칙 검수 때 정한다(7/5 신심 미사 [홍]과 함께).
4. **헤더 낭독 순서**: 컴포넌트는 "시기, 색, 주간, 이름, 등급", 엔진 요약은 "시기, 색, 이름 등급, 주간"이다. 한 덩어리로 읽히는 조건은 만족하지만, 전례일 이름을 주간보다 먼저 읽는 쪽이
   자연스러우면 `core:designsystem`의 `liturgicalDayHeaderSpokenLabel` 순서를 바꾼다(이 브랜치 범위 밖).
5. **성월 추천 기도**: 카드에 문구만 있다. 기도 콘텐츠(F2·F3)가 들어오면 성월별 추천 기도 이름을 더한다.
6. **iOS 사람 확인**: 실기기 VoiceOver(§1), 시뮬레이터 Dynamic Type 실시간 반영(docs/06 §6-8)은 이번에도 재실행으로만 봤다.
7. **iOS UI 자동화**: 이번에도 커밋하지 않은 임시 XCUITest로 했다(docs/06 §6-6). 저장소에 UI 테스트 타깃을 두는 일은 남아 있다.
8. **커밋 하나가 단독으로 컴파일되지 않음**: '오늘 화면 상태 — buildTodayUiState와 TodayViewModel' 커밋이 미리 스테이징돼 있던 자리 화면 삭제까지 담아, 그 커밋만 보면 `AppShell`이 지워진 함수를 참조한다.
   다음 커밋 '오늘 화면을 오늘 탭에 연결'에서 맞춰진다. 스택 PR을 squash 병합하면 영향 없음.
9. (해결) docs/04 §2-5의 오늘 자리 화면 문장은 이 브랜치에서 F1 화면 기준으로 고쳤다.

## 6. 정리 상태

- Android 전용 AVD(`emulator-5556`): `font_scale 1.0`, `Night mode: no`, `auto_time 1`(시계 = 호스트), 비행기 모드 해제, TalkBack 끔(`accessibility_enabled 0`),
  TalkBack 설정 파일 원래대로, adb 비루트, Chrome·Play 스토어 다시 켬, 앱 체크리스트 설정은 기본값(삼종기도·묵주기도), 리베이스 전 빌드 설치.
- iOS 전용 시뮬레이터: `appearance light`, `content_size large`, 리베이스 전 빌드 설치.
- 기존 `emulator-5554`·iPhone 16(C4D26A34…)은 다른 검증자가 쓰고 있어 건드리지 않았다(설정 조회만). 기기는 끄지 않았다.

## 6. 독립 검증과 마무리 수정 (2026-10-03)

- **독립 검증**(작성자가 아닌 에이전트, `feat/today-f1` 새 클론): blocker 없음.
  - 전체 583개(당시) 통과, 스택 47커밋 순서·trailer 확인.
  - 별도로 쓴 시험 16개: 성탄 00:10(헤더 성탄·체크리스트 12/24 대림 삼종기도), 2027-01-01 02:00 연도 넘김, 경계 00:00·05:00, 03:00 전후 기록 귀속, 링크 실패 재시도, 테마 14개 날짜.
  - 변이 6건(기록을 달력 날짜로, 탭 순간 시계로 날짜 재계산, 축일 테마, '어제의 기도' 날짜, 고정 색 무시, 성삼일을 부활 시기로) 모두 기존 테스트가 잡음.
  - 기기(리베이스 후 빌드): Android 헤더·기록 유지·부활 프리셋·자정 프리셋(글자 2.0)·매일미사 주소·빈 상태, iOS 헤더·기록 유지·부활 프리셋·Safari 주소·AX5.
- **지적을 반영한 마무리 수정**
  - 독서 주기는 그날 적용되는 주기만 보인다: 주일·대축일 '가해', 연중 평일 '2해', 다른 시기 평일 없음(임시 규칙, [07](07-liturgical-calendar-review.md) F-16). 최종본 Android 오늘 화면에서 "독서 주기 2해" 확인.
  - 링크 실패 카드는 실패한 날짜에만 보인다(자정이 지나면 사라짐). 새 테스트 1개, 수정을 되돌리면 그 테스트가 실패함을 확인.
  - 나 › 개발자에 "전례일·성인 이름은 아직 검수 전 초안" 안내.
  - 기록의 커밋 해시를 지우고(병합 때 바뀜) 수치를 최종본 기준으로 고침.
- **최종본 수치**: 585개(liturgy 117 · 111, designsystem 64 · 79, data 38 · 38, shared 69 · 69), 실패 0. debug APK 24,676,220 B, iOS debug .app 71,236 KB.
