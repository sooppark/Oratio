# 09. F2 묵주기도 검증 기록

> 목적: P0 2단계 브랜치 `feat/f2-rosary`의 묵주기도가 [02-product.md](02-product.md) §8-3 수용 기준과 설계 리뷰(S1–S7)대로
> 기기에서 동작하는지, **실행한 명령과 실제로 본 결과**를 남긴다. 형식은 [08-f1-verification.md](08-f1-verification.md)를 따른다.
>
> - 검증일: 2026-10-05 · 브랜치 `feat/f2-rosary`(독립 검증 지적을 반영한 최종본). 커밋 해시는 적지 않는다(병합 때 바뀐다).
> - 기기 검증은 구현·수정한 에이전트가 아닌 검증 에이전트가 이 브랜치 빌드를 새로 설치해서 했다. 앱 코드는 바꾸지 않았다.
> - §8은 그 뒤 §5-1–§5-3을 고친 에이전트가 같은 에뮬레이터와 새로 만든 시뮬레이터에서 다시 확인한 기록이다. §1–§7의 수정 전 기록은 그대로 두고 바뀐 판정만 표시했다.
> - 스크린샷은 `assets/f2/`에 여러 화면을 이어 붙인 뒤 긴 변 1200px로 줄여 담았다(ffmpeg `hstack`). 원본은 커밋하지 않았다.
> - 상태 표시줄 시각은 실제 시각이다. 나 › 개발자 시계 프리셋은 앱의 시계만 옮긴다(docs/04 §2-4).

## 1. 요약

| 항목 | 판정 | 한 줄 결과 |
|---|---|---|
| 단위 테스트 | 통과 | 결과 폴더를 지우고 `allTests --no-build-cache` → 717개, 실패 0, `scripts/test-counts.sh` OK(§3-0). 수정 후 724개, 실패 0(§8-7) |
| 빌드·크기 | 기록 | debug APK 24,947,859 B(F1 대비 +271,639 B, 그중 `kotlinx.serialization.json` dex 119,094 B), iOS debug .app 73,200 KB |
| 기본 신비·03:00 경계 | 통과 | 월요일 "오늘의 신비 · 환희의 신비", 02:59:30 프리셋 "어제의 신비 · 영광(일요일)" + 경계 안내 → 03:00에 재시작 없이 환희로(양 플랫폼) |
| 신비 바꾸기·이어하기 카드·새로 시작 확인 | 통과 | 칩을 바꾸면 버튼 문구가 따라 바뀜, "새로 시작하면 이어 바치던 자리(…)는 지워져요" + 네/아니요 |
| 화면 어디든 한 알 · 미끄러진 탭 · 400ms | 통과 | 위·가운데·아래·5dp 미끄러짐 모두 정확히 한 알. 10–25ms 간격 두 탭 → 한 알, 270ms → 한 알, 600ms → 두 알(S1) |
| 기도 화면 구성 | 통과 | 하단 탭 없음, 위 띠 = 상단 바 + "한 알 되돌리기" 한 줄, 탭 영역은 창 높이의 76–83%(글자 2.0×·AX5 포함, S2) |
| 햅틱(Android) | 통과 · 실기기 대기 | dumpsys: 알마다 TICK, 단 끝 HEAVY_CLICK 5번(사이에 TICK 정확히 10번), 마침 세 번 커지는 파형, 되돌리기 DOUBLE_CLICK, 모두 `Usage=MEDIA` `finished`(S3). 손으로 구분되는지는 실기기 |
| 진동이 없을 때 | 통과 | 절전 `ignored_for_power` + 안내 문구, 앱 진동 끔 → 진동 기록 0, 진동기 없는 API 29 → 안내 + 스위치 비활성. 위치는 늘 화면에 보임 |
| S6(API 26–32, 터치 진동 끔) | 측정 못 함 | API 29 에뮬레이터에 진동기 HAL이 없다. API 33은 터치 진동을 꺼도 `finished`(P11). 31–32·26–30 실기기 대기 |
| 화면 꺼짐 방지 | 통과 | Android `FLAG_KEEP_SCREEN_ON`·WindowManager 화면 잠금 유지, 뒤로·홈·완료에 해제, 복귀에 다시 켬, 15초 타임아웃 실험, 빠른 재진입 12/12 유지(S7). iOS `idleTimerDisabled` 로그 8줄이 동작과 일치 |
| 저장·이어하기 | 통과 | Android `am kill` 후 최근 앱에서 복원 → 같은 알 + 기도일 10/4 → 10/5로 옮김(S4), 강제 종료·통화·재부팅 후 같은 알. iOS 종료·시뮬레이터 재부팅 후 같은 알 |
| 완료 기록 | 통과 | 02:59:3x 시작·03:00 넘어 완료 → "10월 4일 (일) 기도에 기록했어요", 오늘 탭 10/5는 빈 칸, "어제의 기도 · 10월 4일 (일)"에 완료됨(양 플랫폼). 보통 완료 → 오늘 10/5 완료됨 |
| TalkBack | 문제 있음 → **고침** | 탭 영역은 "…위치…. 다음 알. Button"으로 읽힘. 수정 전에는 **진행 안내가 16번 중 8번만 나옴**(§5-1). 수정 후 15초 간격 12/12·짧은 간격 8/8·되돌리기 2/2가 한 번씩 읽히고 완료 안내도 끝까지 읽힘(§8-5) |
| iOS 접근성 스냅샷 | 통과 | 탭 영역은 Button 하나, 라벨 "다음 알", 값 = 위치·안내. 안쪽 글은 따로 없음 |
| 큰 글자·다크 | 통과 | Android font_scale 2.0, iOS AX5에서 잘림 없음. 다크 모드 시작·기도·마침·완료 |
| 시작·이어서 바치기 두 번 탭 | 문제 있음 → **고침** | 수정 전 Android에서 둘째 탭이 새로 열린 기도 화면에 닿아 한 알 넘어감(9/9, §5-2). 수정 후 9/9 위치 그대로, 진동 없음(§8-2) |
| 뒤로 직후 탭 | 문제 있음 → **고침** | 수정 전 뒤로 뒤 0.05–0.22초의 탭이 나가는 기도 화면에서 한 알(8/8, §5-3). 수정 후 8/8 넘어가지 않음(§8-3) |

수용 기준 반영은 §4, 발견한 문제는 §5, 사람이 해야 할 확인은 §6, 수정 후 다시 확인한 것은 §8이다.

## 2. 환경

| 항목 | 값 |
|---|---|
| macOS | 26.5.1 (25F80) |
| Xcode | 26.6 (17F113) |
| JDK | Gradle 데몬 JDK 21(`gradle/gradle-daemon-jvm.properties`), 실행기 Corretto 17.0.13 |
| Gradle / Kotlin / CMP / AGP | 9.5.1 / 2.4.20 / 1.12.1 / 9.3.1 |
| Android 에뮬레이터(주) | `Pixel_3a_API_33_arm64-v8a` — API 33 google_apis arm64, 1080×2220, 440dpi, **3버튼 내비게이션**, 기기 언어 en-US, `emulator-5560`, 콜드 부팅(`-no-snapshot`), Emulator 37.2.12.0 |
| 진동기(API 33 에뮬레이터) | `mSupportedEffects=[CLICK, TICK]` — HEAVY_CLICK·DOUBLE_CLICK은 기기 효과가 없어 프레임워크 대체(`fallback=true`)로 재생됨 |
| Android 에뮬레이터(S6 전용) | `Pixel_2_XL_API_29` — API 29, 1440×2880, `emulator-5564`, 이 단계에만 부팅. **진동기 HAL 없음** |
| TalkBack | 14.2.0.618048417(API 33 이미지에 들어 있음) |
| iOS 시뮬레이터 | 새로 만든 `Oratio-F2` — iPhone 16 · iOS 18.5 (22F77), 지역 ko_KR. 검증 뒤 삭제 |
| 시간대 | Asia/Seoul (에뮬레이터·시뮬레이터·호스트 동일) |

- 기기는 이 검증만 썼다(다른 에이전트 없음). 처음에 AVD에 남아 있던 예전 빌드를 지우고 이 브랜치 APK를 새로 설치했다.
- iOS 화면 조작은 docs/06 §3-3과 같은 방식의 **커밋하지 않는 임시 XCUITest**(`XCUIApplication(bundleIdentifier:)`)로 했다.
  기도 화면의 화면 꺼짐 방지 로그를 받으려고 앱을 `xcrun simctl launch --console-pty`로 띄운 뒤, 첫 시나리오는 `app.activate()`로 그 프로세스를 그대로 조작했다.

## 3. 절차와 결과

### 3-0. 단위 테스트 · 빌드

```bash
find . -path ./.git -prune -o -type d -path '*/build/test-results' -prune -exec rm -rf {} +
./gradlew allTests --no-build-cache --max-workers=4 --init-script <scratch>/sim-device.init.gradle   # BUILD SUCCESSFUL
scripts/test-counts.sh                                                                            # test-counts: OK
```

init 스크립트는 iOS 시뮬레이터 테스트를 검증용 시뮬레이터(`Oratio-F2`)에서 돌리려고 `KotlinNativeSimulatorTest`의 `device`만 바꾼다(빌드 파일은 그대로).
테스트 태스크 8개가 모두 실행됐다(결과 XML이 새로 생김).

| 모듈 | 타깃 | 테스트 | 실패·건너뜀 |
|---|---|---|---|
| `core/liturgy` | jvmTest · iosSimulatorArm64Test | 117 · 111 | 0 |
| `core/designsystem` | testAndroidHostTest · iosSimulatorArm64Test | 64 · 84 | 0 |
| `core/data` | jvmTest · iosSimulatorArm64Test | 51 · 51 | 0 |
| `shared` | testAndroidHostTest · iosSimulatorArm64Test | 121 · 118 | 0 |
| 합계 | | 717 | 0 |

```bash
./gradlew :androidApp:assembleDebug                          # 24,947,859 B (F1 최종본 24,676,220 B)
apkanalyzer dex packages --defined-only <apk>                # kotlinx.serialization.json 119,094 B (그중 internal 84,982 B)
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -destination 'platform=iOS Simulator,id=<Oratio-F2 UDID>' -derivedDataPath <scratch>/DD build   # ** BUILD SUCCEEDED **
du -sk <scratch>/DD/Build/Products/Debug-iphonesimulator/Oratio.app                              # 73200 (F1 71,236 KB)
```

APK 증가분(+271,639 B) 중 JSON 라이브러리는 dex 기준 약 119 KB(압축 전)이고, 나머지는 F2 코드·화면이다. 모듈별로 나눠 재지는 않았다.

### 3-1. 표: 항목 · 방법 · 결과 · 근거

| 항목 | 방법 | 결과 | 근거 |
|---|---|---|---|
| 기본 신비 | 2026-10-05(월) 기도 탭 카드와 시작 화면 | 카드 "오늘의 신비 · 환희의 신비", 시작 화면 "월요일에는 환희의 신비를 바쳐요", 칩 "환희의 신비 · 월요일" 선택 | §3-2 그림, uiautomator |
| 03:00 경계(시작 화면) | 나 › 개발자 "오늘 02:59:30" → 기도 탭 → 그대로 둠 | "어제의 신비 / 일요일에는 영광의 신비를 바쳐요 / 새벽 3시까지는 어제 기도로 기록돼요", 영광 칩 선택 → 03:00(실제 16:29:04)에 재시작 없이 "오늘의 신비 · 환희" | §3-2, iOS §3-8 |
| 신비 바꾸기 | 칩 "고통의 신비" → 다시 기본 칩 | 버튼이 "고통의 신비로 (새로) 시작하기" → "환희의 신비로 …"로 따라 바뀜(양 플랫폼) | uiautomator, XCUITest 로그 |
| `RosaryKey(mystery)` 미리 선택 | — | 이 브랜치에는 mystery를 넘기는 화면이 없다(F3가 연결). 기기에서는 못 봤다 | `RosaryStartViewModelTest.aRequestedSetIsChosenAndTheOtherSetInProgressIsOffered` |
| 이어하기 카드 | 진행 중에 시작 화면 | "이어서 바칠 묵주기도 / 환희의 신비 · 3단 4번째 알 차례예요 / [이어서 바치기]". 다른 기도일이면 "10월 5일 (월)에 시작한 기도예요. 이어서 바치면 10월 4일 (일) 기도로 기록돼요." | §3-2 |
| 새로 시작 확인 | 진행 중에 "고통의 신비로 새로 시작하기" | 화면 안 문구 "새로 시작하면 이어 바치던 자리(환희의 신비 · 3단 4번째 알)는 지워져요." + 네, 새로 시작해요 / 아니요. 아니요 → 진행 그대로, 네 → 새 신비로 바뀜(진행 파일 확인) | §3-2, 진행 파일 |
| 하단 탭 숨김 | 기도 화면 uiautomator·XCUITest | 오늘·기도·함께·나 노드가 없음(iOS `buttons['오늘']` 0개). 시작 화면에는 보임(P15) | §3-3 |
| 화면 어디든 한 알 | `input tap 540 450`·`540 1200`·`540 1950`·`100 2050` | 각각 정확히 한 알(진행 파일 bead 1→2→3→4). iOS 좌표 0.3·0.55·0.95도 각각 한 알 | 진행 파일, XCUITest |
| 미끄러진 탭(S1) | `input swipe 540 1200 545 1225 120`, `… 540 1260 150` | 각각 한 알. 400px 끌기도 한 알(1.0×에서는 스크롤할 내용이 없음). 2.0×에서도 같음. iOS 짧게 끌며 탭 → 한 알 | 진행 파일 |
| 400ms 두 번 탭 방지 | 셸 두 개로 동시에 `input tap`(끝난 시각 10–25ms 차이) 3회, 270ms·600ms 간격 | 동시 → 매번 한 알, 270ms → 한 알, 600ms → 두 알. iOS `doubleTap()` → 한 알 | 진행 파일 |
| 한 알 되돌리기 | 버튼 | 1단 8번째 → 7번째, 진동 DOUBLE_CLICK. 십자가에서는 비활성(회색). iOS 값 "한 알 되돌렸어요. 시작 3번째 작은 알, 성모송, 영광송" | §3-3, dumpsys |
| 탭 영역 ≥ 60%(S2) | 탭 영역 노드 높이 ÷ 창 높이 | Android 1.0× 1832/2220 = 82.5%, 2.0× 1827/2220 = 82.3%(시작·10번째 알·마침 같음), API 29 2204/2880 = 76.5%, iOS 기본 676/852 = 79.3%, AX5 668.7/852 = 78.5%(세 상태 같음) | uiautomator bounds, XCUITest frame |
| 햅틱 패턴(S3) | `dumpsys vibrator_manager`의 "Previous vibrations for usage MEDIA" | §3-4 | dumpsys |
| 진동이 없을 때 | 절전, 앱 진동 끔, 진동기 없는 API 29 | §3-5 | dumpsys, 그림 |
| 화면 꺼짐 방지(S7) | `dumpsys window`, `dumpsys power`, 타임아웃 실험, iOS 콘솔 | §3-6 | dumpsys, 콘솔 로그 |
| 저장·이어하기(S4) | `am kill`·최근 앱, `force-stop`, 통화, `adb reboot`, iOS 종료·재부팅 | §3-7 | 진행 파일, 그림 |
| 완료 기록 | 보통 완료, 02:59:3x 시작 → 03:00 이후 완료 | §3-8 | 오늘 탭, 그림 |
| TalkBack | TalkBack 14.2 + 키보드 단축키, logcat | §3-9 | TalkBack 로그 |
| iOS 접근성 | XCUITest `debugDescription` | §3-9 | 스냅샷 |
| 큰 글자·다크 | `font_scale 2.0`, `content_size accessibility-extra-extra-extra-large`, `uimode night yes`, `appearance dark` | §3-10 | 그림 |

진행 파일은 `adb exec-out run-as io.github.sooppark.oratio cat files/datastore/oratio_rosary.preferences_pb`를 풀어 읽었다
(예: `rosary_bead=7 rosary_mystery=glorious rosary_prayer_day=2026-10-04 rosary_section=2`). 완료하면 진행 키가 지워져 `rosary_haptics`만 남는다.

### 3-2. 기본 신비 · 03:00 경계 · 새로 시작 확인 (Android)

![기도 카드 · 02:59:30 · 03:00 · 새로 시작 확인](assets/f2/android-start-boundary.png)

- 왼쪽: 기도 탭 카드 "오늘의 신비 · 환희의 신비" + "묵주기도 시작".
- 둘째: 프리셋 "오늘 02:59:30" 직후. 이어하기 카드(환희 3단 4번째 알)에 기도일이 다르다는 안내, "어제의 신비", 일요일 영광 칩 선택, 버튼 "영광의 신비로 새로 시작하기"(진행 중이라 Secondary).
- 셋째: 03:00이 지나자 그대로 "오늘의 신비 · 환희의 신비"로, 이어하기 카드의 날짜 안내도 사라짐.
- 오른쪽: 고통 칩을 고르고 "고통의 신비로 새로 시작하기" → 화면 안 확인. "아니요"를 누르면 진행이 그대로 남았다.

### 3-3. 기도 화면 · 탭

```bash
adb -s emulator-5560 shell input tap 540 1200                                  # 한 알
adb -s emulator-5560 shell input swipe 540 1200 545 1225 120                   # 5dp쯤 미끄러진 탭
adb -s emulator-5560 shell 'input tap 540 1200 & input tap 540 1300 & wait'    # 거의 동시에 두 번
```

![기도 화면 라이트: 시작 · 1단 8번째 알 · 2단 10번째 알(03:00 넘김) · 마침 · 완료](assets/f2/android-praying-light.png)

- 위에서부터 신비 이름 → "시작/1단/마침"(큰 글자) → 위치 → 알 줄(큰 알·작은 알, 지금 알은 크고 고리) → "지금 바칠 기도" + 기도 이름(본문 0자) → 안내.
- 가운데(2단 10번째 알)는 02:59:3x에 시작해 03:00을 넘긴 뒤다. 위 줄이 **"영광의 신비 · 10월 4일 (일) 기도"**로 기록될 날을 보인다(D-6, S4).
- 마침은 "마침 기도 / 성모 찬송 · 묵주기도를 마치는 기도 · 성호경", 안내 "마침 기도를 바친 뒤 누르면 묵주기도를 마쳐요". 영역 라벨은 "묵주기도 마치기".
- 완료: 체크 아이콘, "묵주기도를 마쳤어요", 신비, "10월 4일 (일) 기도에 기록했어요.", 확인.
- 3버튼 내비게이션 막대 바로 위(`input tap 100 2050`)까지 탭 영역이다. 막대 안 탭은 시스템 버튼이 받는다(R7).

### 3-4. 햅틱 (Android, S3·P6·P11)

```bash
adb -s emulator-5560 shell dumpsys vibrator_manager | sed -n '/Previous vibrations for usage MEDIA/,/Previous external/p'
```

| 동작 | dumpsys에 남은 효과 | 재생 시간(에뮬레이터) |
|---|---|---|
| 알 하나(LIGHT) | `Prebaked{effect=TICK, strength=MEDIUM, fallback=true}` | 100–133ms |
| 단 마지막 알(MEDIUM) | `Prebaked{effect=HEAVY_CLICK, …, fallback=true}` | 31–37ms |
| 마침 탭(SUCCESS) | `Step` 6개: 진폭 0.43 → 0 → 0.71 → 0 → 1.0, 40/90/40/90/120ms | 383ms |
| 한 알 되돌리기(UNDO) | `Prebaked{effect=DOUBLE_CLICK, …, fallback=true}` | 160ms |

- 모든 항목이 `attrs: VibrationAttributes: Usage=MEDIA`, `status: finished`, `opPkg: io.github.sooppark.oratio`.
- 한 번 끝까지 바친 뒤의 기록(버퍼는 최근 50개): HEAVY_CLICK 5개, 그 사이마다 TICK 정확히 10개, 5번째 HEAVY_CLICK 바로 뒤에 세 번 커지는 파형. 시작 부분 끝(5번째 탭)은 TICK(P6).
- 400ms 안에 들어와 무시된 탭은 진동 기록이 없다(13번 받아들인 탭 = TICK 13개).
- 시스템 터치 진동을 끄고(`settings put system haptic_feedback_enabled 0`) 탭 → TICK `finished`. **API 33에서는 MEDIA 용도가 터치 진동 스위치와 무관**하다는 P11이 맞다. 끝난 뒤 1로 되돌림.
- 에뮬레이터 진동기는 TICK·CLICK만 기기 효과로 갖고 있어, HEAVY_CLICK·DOUBLE_CLICK은 프레임워크 대체 파형이다. 그래서 여기서는 **MEDIUM(31–37ms)이 LIGHT(약 100ms)보다 짧게** 끝났다 → §5-4, 실기기에서 확인(§6).

### 3-5. 진동이 없을 때 (AC4)

![절전 안내(API 33) · 진동기 없는 API 29 시작 화면 · API 29 기도 화면](assets/f2/android-no-vibration.png)

- **절전**(`settings put global low_power 1` → 앱을 홈에서 다시 열기): 진동 스위치 설명 뒤에 "지금은 절전 모드라 진동이 울리지 않을 수 있어요. 위치는 화면과 스크린 리더로 알려 드려요."가 붙고,
  탭하면 위치는 넘어가는데 dumpsys는 `status: ignored_for_power`. Android 13은 절전 중에 시스템 다크 테마도 켜서 왼쪽 그림이 어둡다. 끝난 뒤 0.
- **앱 진동 끔**(시작 화면 "진동으로 알려 주기" 끔): 진행 파일 `rosary_haptics=0`, 두 번 탭 + 되돌리기 → 진동 기록이 늘지 않음, 위치는 정상. 다시 켬.
- **진동기 없는 기기**(API 29 에뮬레이터): `hwservicemanager: … android.hardware.vibrator@1.0::IVibrator/default` 없음, `VibratorService: vibratorOn command failed`.
  앱은 "이 기기는 진동을 낼 수 없어요. 화면과 스크린 리더로 위치를 알려 드려요."와 비활성 스위치(꺼짐)를 보이고, 기도 화면은 그대로 동작한다.
- **S6**: 같은 이유로 API 29에서 `haptic_feedback_enabled 0`의 효과는 잴 수 없었다(설정을 바꿔도 진동 기록 없음). 26–32 실기기 확인이 남는다(§6).

### 3-6. 화면 꺼짐 방지 (AC6, S7)

```bash
adb -s emulator-5560 shell dumpsys window windows | grep -A3 'oratio' | grep fl=      # fl=KEEP_SCREEN_ON …
adb -s emulator-5560 shell dumpsys window | grep mHoldScreenWindow
adb -s emulator-5560 shell dumpsys power | grep -E 'mWakefulness=|SCREEN_BRIGHT_WAKE_LOCK'
```

| 상황 | `mHoldScreenWindow` / 창 플래그 | 비고 |
|---|---|---|
| 기도 화면 | `Window{… io.github.sooppark.oratio/…MainActivity}`, `fl=KEEP_SCREEN_ON …` | `SCREEN_BRIGHT_WAKE_LOCK 'WindowManager/displayId:0' … ws=WorkSource{10190}`(앱 uid) |
| 뒤로 → 시작 화면 | `null` | |
| 이어서 바치기로 다시 | 앱 창 | |
| 홈 버튼(배경) | `null` | |
| 앱으로 돌아옴 | 앱 창 | |
| 완료 화면 | `null` | 완료하면 바로 해제 |
| 통화(`adb emu gsm call` → `accept` → `cancel`) | 앱 창 그대로 | 앱이 앞에 있는 채 통화 칩만 뜸, 같은 알 |

- **타임아웃 실험**: `stay_on_while_plugged_in 0`, `screen_off_timeout 15000`으로 바꾼 뒤 기도 화면에서 40초 → `mWakefulness=Awake`, WindowManager 잠금 44초째 유지.
  뒤로 → 시작 화면 → 12초 뒤 `Dozing`. 원래 값(`2147483647`, `1`)으로 되돌렸다.
- **빠른 재진입(S7)**: `input keyevent 4 & (sleep d; input tap 540 510)`(510 = 시작 화면 "이어서 바치기")를 d = 0.05–0.5초로 20번(매번 기도 화면에서 시작).
  - d ≥ 0.23초(12번): 탭이 시작 화면에 닿아 기도 화면이 다시 열렸고, **12번 모두 `fl=KEEP_SCREEN_ON`·`mHoldScreenWindow`가 앱 창**이었다.
  - d ≤ 0.22초(8번): 탭이 아직 나가는 기도 화면에 닿아 한 알이 넘어간 뒤 시작 화면에 남았다(재진입 아님) → §5-3.
  - 즉 이 기기에서 200ms 안의 재진입은 손으로 만들 수 없고, 만들 수 있는 가장 빠른 재진입(약 230ms)에서 보유 수가 맞게 동작했다.
- **iOS**: `xcrun simctl launch --console-pty`로 띄운 앱의 콘솔(디버그 빌드의 `Oratio keepScreenOn=` 줄)과 XCUITest 단계가 순서대로 맞았다.

| XCUITest 단계 | 콘솔 |
|---|---|
| 시작 → 기도 화면 | `Oratio keepScreenOn=true` |
| 뒤로 | `false` |
| 이어서 바치기 | `true` |
| 홈(`XCUIDevice.shared.press(.home)`) | `false` |
| 앱으로 돌아옴(`activate`) | `true` |
| 뒤로 + 곧바로 이어서 바치기 | `false` → `true`(끝 상태 켜짐) |
| 마침 탭 → 완료 화면 | `false` |

  시뮬레이터는 실제 자동 잠금을 보여 주지 않는다. 실기기 iPhone의 자동 잠금 30초는 사람 확인(§6).

### 3-7. 저장 · 이어하기 (AC5, S4)

![am kill 전(10/4 기도) · 최근 앱에서 복원(10/5로 옮김) · 강제 종료 후 기도 카드 · 재부팅 후 기도 카드](assets/f2/android-restore.png)

```bash
adb -s emulator-5560 shell input keyevent 3; adb -s emulator-5560 shell am kill io.github.sooppark.oratio   # pidof → 없음, ActivityRecord는 남음
adb -s emulator-5560 shell input keyevent KEYCODE_APP_SWITCH                                              # 최근 앱 → 앱 카드 탭
adb -s emulator-5560 shell am force-stop io.github.sooppark.oratio; adb -s emulator-5560 shell am start -W -n io.github.sooppark.oratio/.MainActivity
adb -s emulator-5560 reboot
```

- **복원 + 날짜 옮김(S4)**: 프리셋 02:59:30에 영광의 신비를 시작(기도일 10/4)하고 2단 7번째 알까지 → 홈 → `am kill` → 최근 앱.
  기도 화면이 바로 복원되어 같은 2단 7번째 알이었고, 진행 파일 `rosary_prayer_day`가 `2026-10-04` → **`2026-10-05`**로 바뀌었다(프로세스가 새로 떠 앱 시계가 실제 시각으로 돌아왔으므로 새 기도일).
  위 줄의 "· 10월 4일 (일) 기도"가 사라지고, 화면 꺼짐 방지도 다시 켜졌다.
- **강제 종료**: 콜드 시작은 오늘 탭. 기도 탭 카드 "영광의 신비 · 2단 7번째 알 차례예요" + 이어서 바치기 → 같은 알.
- **통화**: §3-6 표. 같은 알.
- **재부팅**: 부팅 뒤 진행 파일 그대로, 기도 카드도 같은 문구.
- **iOS**: 프리셋에서 시작해 2단 7번째 알 → `xcrun simctl terminate` → 다시 실행. 기도 카드 "영광의 신비 · 2단 7번째 알 차례예요 / 10월 4일 (일)에 시작했어요" → 이어서 바치기 → 같은 알,
  시작 화면의 날짜 안내가 사라짐(기도일을 옮김). `xcrun simctl shutdown` → `boot` 뒤에도 같은 문구·같은 알.
  iOS는 프로세스가 끝나면 화면 위치를 복원하지 않으므로(오늘 탭에서 시작) 날짜 옮김은 "이어서 바치기"에서 일어난다.

### 3-8. 완료 기록 (AC8)

![10/5 오늘(빈 칸) · 프리셋 "어제의 기도 · 10월 4일 (일)" 완료됨 · 보통 완료 뒤 10/5 완료됨 · 기도 카드 "오늘 묵주기도를 바쳤어요"](assets/f2/android-record-today.png)

- **03:00을 넘긴 묵주기도**: 프리셋 "오늘 02:59:30" → 영광의 신비 "새로 시작" 확인 → 시작(앱 시각 02:59:4x, 진행 파일 기도일 10/4) → 61탭(03:00을 넘김) →
  완료 "10월 4일 (일) 기도에 기록했어요." → 오늘 탭은 "오늘의 기도"(10/5)이고 **묵주기도는 빈 칸** → 프리셋을 다시 누르면 "어제의 기도 · 10월 4일 (일)"에 **묵주기도 완료됨**.
- **보통 완료**: 10/5 낮에 완료 → "10월 5일 (월) 기도에 기록했어요." → 오늘 탭 묵주기도 완료됨(체크 상자 `checked=true`), 기도 카드 "오늘 묵주기도를 바쳤어요" + "묵주기도 열기",
  시작 화면 맨 위 "오늘 묵주기도를 바쳤어요 / 한 번 더 바치고 싶다면 아래에서 신비를 골라 시작해요."
- 완료 뒤 진행 키는 지워지고 진동 선택만 남았다.

**iOS 같은 흐름**

![iOS 기도 카드 · 시작 화면 · 시작 · 1단 7번째 알 · 1단 10번째 알](assets/f2/ios-start-praying.png)

![iOS 마침 · 완료 · 시작 화면(오늘 바침) · 오늘 탭 완료됨](assets/f2/ios-closing-record.png)

![iOS 02:59:30 시작 화면 · 10/4 기록 완료 · 어제의 기도 10/4 완료됨 · 종료 뒤 기도 카드](assets/f2/ios-boundary-restore.png)

- 02:59:30 프리셋 시작 화면 "어제의 신비 / 일요일에는 영광의 신비를 바쳐요 / 새벽 3시까지는 어제 기도로 기록돼요", 영광 칩 선택.
- 02:59:3x에 시작해 60탭 + 마침(약 56초) → "10월 4일 일요일 기도에 기록했어요."(낭독 값) → 프리셋 오늘 탭 "어제의 기도 · 10월 4일 (일)" 묵주기도 `완료됨`.
- 처음 한 번은 XCUITest가 화면 밖의 프리셋 버튼을 누르지 못해 프리셋 없이 돌았다(10/5 기록). 그 실행은 근거로 쓰지 않았고, 프리셋이 걸린 것을 확인한 실행만 적었다.

### 3-9. 스크린 리더

**Android TalkBack 14.2** — docs/06 §3-10과 같은 방법: TalkBack 설정 파일(`/data/user_de/0/com.google.android.marvin.talkback/shared_prefs/…_preferences.xml`)에
`pref_log_level=2`를 넣고, `enabled_accessibility_services`·`accessibility_enabled 1`로 켠 뒤, 키보드 장치(`qwerty2` = `/dev/input/event12`)에 Alt+→(다음), Alt+←(이전), Alt+Enter(누르기)를
커널 이벤트로 넣었다(`adb root`). 낭독은 logcat `Actors: act() … action=SPEAK text="…"`. 음성은 듣지 않았다(기기 언어 en-US).
TalkBack을 처음 켜면 "Allow Android Accessibility Suite to send you notifications?" 창이 떠, 알림 권한을 잠시 허용해 닫았다(끝난 뒤 되돌림, §7).
`uiautomator dump`는 실행 중 TalkBack을 잠깐 껐다 켜므로("TalkBack off/on"), 낭독을 세는 구간에서는 쓰지 않았다.

| 순서 | 동작 | TalkBack이 읽은 문장 |
|---|---|---|
| 1 | 다음 | 묵주기도. Heading |
| 2 | 다음 | 한 알 되돌리기. Button |
| 3 | 다음(탭 영역) | **영광의 신비를 이어서 바쳐요. 2단 10번째 알, 성모송, 영광송, 구원을 비는 기도. 다음 알. Button** |
| 4 | 누르기(→ 3단 큰 알) | 2단을 마쳤어요. 3단 큰 알, 주님의 기도. 다음 알. Button |
| 5–6 | 누르기 3초 간격 2번 | (없음) |
| 7–9 | 누르기 6초·12초·20초 뒤 | 3단 3번째 알, 성모송 … / (없음) / 3단 5번째 알, 성모송 … |
| 10–14 | 누르기 15초 간격 5번(성모송 한 번쯤) | 3단 6번째 알 … / (없음) / 3단 8번째 알 … / (없음) / 3단 10번째 알, 성모송, 영광송, 구원을 비는 기도 … |
| 15 | 화면 탭(`input tap`, 앱이 바로 받음) | 3단을 마쳤어요. 4단 큰 알, 주님의 기도 … |
| 16–19 | 두 번 탭 8초 간격 4번(각 한 알) | (없음) / (없음) / (없음) / 4단 4번째 알, 성모송 … |
| 20–21 | 한 알 되돌리기 2번 | (없음) / 한 알 되돌렸어요. 4단 2번째 알, 성모송 … |
| 22 | 마침에서 누르기 | 10월 5일 월요일 기도에 기록했어요. → 포커스가 "뒤로. Button"으로 (정정: 실제 음성은 0.43초 만에 끊김, §8-5) |

- 탭 영역은 한 노드다: 상태(위치·안내) → 라벨 "다음 알" → "Button" 순서(TalkBack의 기본 순서로, 오늘 탭 체크 상자와 같다). 안쪽 글은 따로 읽히지 않는다.
- 낭독된 것은 한 번씩만 나왔다(R3 중복 없음). 단 끝("N단을 마쳤어요")과 완료 안내(R4)는 나왔다(완료 안내는 정정 — 0.43초 만에 끊김, §8-5).
- **진행 안내 16번 중 8번, 되돌리기 2번 중 1번만 읽었다.** 읽지 않은 경우에도 앱은 매번 `TYPE_WINDOW_CONTENT_CHANGED`(`CONTENT_CHANGE_TYPE_STATE_DESCRIPTION`)를 보냈고,
  TalkBack 로그는 `EventTypeWindowContentChangedFeedbackRule: windowContentChanged: (노드) , ttsOutput= {}, … nodeLiveRegion=1, nodeNotFrequentAnnounced=false`였다.
  읽은 경우는 같은 규칙이 `nodeNotFrequentAnnounced=true`로 문장을 냈다. 간격(3–20초)과 상관없이 대체로 번갈아 나온다 → §5-1.
- 끝난 뒤 TalkBack 끔(`enabled_accessibility_services` 삭제, `accessibility_enabled 0`), 설정 파일 원래대로, `adb unroot`.

**iOS (대체 수단)**: 시뮬레이터에는 VoiceOver가 없어 XCUITest `app.debugDescription`으로 봤다.

- 기도 화면: `Button '뒤로'`, `Other '묵주기도'`, `Button '한 알 되돌리기'`(십자가에서 `Disabled`), **`Button, {{0, 176}, {393, 676}}, label: '다음 알', value: 환희의 신비를 시작해요. 시작 십자가, 성호경, 사도신경`** — 안쪽 글(시작·십자가·기도 이름)은 따로 없다.
- 값은 탭마다 바뀐다: "시작 큰 알, 주님의 기도" → … → "1단 10번째 알, 성모송, 영광송, 구원을 비는 기도" → 마침에서 라벨 "묵주기도 마치기", 값 "5단을 마쳤어요. 마침 기도, 성모 찬송, 묵주기도를 마치는 기도, 성호경".
- 완료 화면: `Other '10월 5일 월요일 기도에 기록했어요.'`(읽는 형태의 날짜, N5).
- CMP는 라이브 영역 변경을 "라벨, 값"으로 알린다(N6, 예상한 동작). 실기기 VoiceOver 낭독은 사람 확인(§6).

### 3-10. 큰 글자 · 다크

![Android font_scale 2.0: 시작 화면 · 시작 · 1단 10번째 알 · 마침 · 완료](assets/f2/android-font-2x.png)

![iOS AX5: 시작 화면(새로 시작 확인) · 시작 · 1단 10번째 알 · 마침 · 완료](assets/f2/ios-ax5.png)

- Android `settings put system font_scale 2.0`: 시작 화면은 스크롤되고 칩·버튼 글자가 줄 안에 들어간다. 기도 화면은 1단 10번째 알(기도 이름 3줄)과 마침에서도 스크롤 없이 들어가고,
  위 띠(상단 바 + 되돌리기)는 393px(18%)이다. 2.0×에서도 미끄러진 탭·되돌리기가 정상. 맨 위 시계 글자가 잘리는 것은 시스템 UI다(docs/06 §6-9).
- iOS `xcrun simctl ui <UDID> content_size accessibility-extra-extra-extra-large` 후 새로 실행: 잘림 없음, "묵주기도를 마치는 / 기도", "10월 5일 (월) 기도에 / 기록했어요."처럼 어절 단위로 줄바꿈.
  확인 버튼("네, 새로 시작해요")은 스크롤해야 보인다(그 전에는 접근성 트리에도 없음).
- 끝난 뒤 `font_scale 1.0`, `content_size large`.

![Android 다크: 시작 화면 · 시작 · 1단 10번째 알 · 마침 · 완료](assets/f2/android-praying-dark.png)

![iOS 다크: 기도 카드(10/4에 시작) · 이어서 바친 기도 화면 · 2단 7번째 알](assets/f2/ios-dark.png)

- Android `cmd uimode night yes`, iOS `xcrun simctl ui <UDID> appearance dark`. 알 줄의 지난 알·지금 알·남은 알이 어두운 배경에서도 구분되고, 상태 표시줄 아이콘이 읽힌다. 끝난 뒤 라이트로.

## 4. F2 수용 기준 ([02-product.md](02-product.md) §8-3)

| 수용 기준 | 상태 | 근거 |
|---|---|---|
| 요일별 신비 자동 선택, 바꿀 수 있음 | 완료(단위 테스트로 이미 체크) | §3-1·3-2, iOS §3-8. `RosaryKey(mystery)` 미리 선택은 화면 경로가 없어 단위 테스트만 |
| 화면 어디를 탭해도 한 알, 한 알 되돌리기 | **완료(이번에 체크)** | §3-1·3-3(위·가운데·아래·미끄러짐·400ms·되돌리기, 양 플랫폼). 시작 버튼 두 번 탭(§5-2)·뒤로 직후 탭(§5-3)은 고침(§8-2·§8-3) |
| 햅틱 light/medium/success, 단마다 다르게 | 부분 — 실기기 대기 | Android 패턴 순서는 §3-4로 확인. 손으로 구분되는지, iOS 진동, HAL에 효과가 없는 기기의 세기(§5-4)는 실기기 |
| 진동을 쓸 수 없어도 화면·스크린 리더로 위치 | **완료(수정 후 체크)** | 화면 표시는 절전·진동 끔·진동기 없음에서 확인(§3-5). 스크린 리더는 수정 후 알마다 위치를 읽음(§8-5). 실기기 VoiceOver는 §6 |
| 탭마다 저장, 종료·전화·재부팅 후 이어하기 | **완료(이번에 체크)** | §3-7(`am kill` 복원·강제 종료·통화·재부팅, iOS 종료·재부팅) |
| 기도 화면에서 화면이 꺼지지 않고, 벗어나면 해제 | **완료(이번에 체크)** | §3-6(Android 플래그·타임아웃 실험·빠른 재진입, iOS 플래그 로그). 실기기 iPhone 자동 잠금은 §6 |
| 이름·순서만, 본문 0자 | 완료(단위 테스트로 이미 체크) | 화면에도 기도 이름과 순서만 보임(§3-3 그림) |
| 순서는 지도 신부 감수 후 콘텐츠 JSON으로 고정 | 대기 | 감수 전 |
| 완료하면 기도일 기준으로 오늘 체크리스트에 기록 | 완료(단위 테스트로 이미 체크) | §3-8에서 기기로도 확인(03:00을 넘긴 경우 포함, 양 플랫폼) |
| 스크린 리더: 탭 영역이 "다음 알" 버튼, 진행 때마다 위치 안내 | **완료(수정 후 체크)** | 버튼·라벨은 맞음(§3-9). 수정 후 TalkBack이 진행·되돌리기·단 끝·완료를 한 번씩 읽음(§8-5). iOS는 스냅샷과 라이브 영역(§3-9, §8-6), 실기기 VoiceOver는 §6 |
| §8-1 큰 글자 잘림 없음 | 완료 | §3-10 |
| §8-1 TalkBack/VoiceOver | 부분 | §3-9, §8-5(TalkBack 수정 후), 실기기 VoiceOver·TalkBack은 §6 |

## 5. 발견한 문제

1. **(고침, §8-5) TalkBack이 진행 안내를 절반쯤 읽지 않음 (Android, AC9)** — §3-9. 탭 영역 노드의 `stateDescription`이 바뀔 때마다 앱은 접근성 이벤트를 보내지만,
   TalkBack 14.2의 `EventTypeWindowContentChangedFeedbackRule`이 같은 노드의 변경을 번갈아 "자주 바뀌는 노드"로 보고 문장을 만들지 않는다(`nodeNotFrequentAnnounced=false`, `ttsOutput= {}`).
   간격을 15초(성모송 한 번)로 벌려도 같았다. 진동을 끈 TalkBack 사용자는 두 알에 한 번만 위치를 듣는다.
   - 고칠 방향(설계 R3·R4의 대안 자리): Android에서만 위치 안내를 포커스된 버튼의 상태 변경이 아닌 별도의 안내로 내보내기(예: 탭 영역 밖의 보이지 않는 Polite 라이브 영역 글, 또는 플랫폼 announce),
     iOS는 지금처럼 둔다. 고친 뒤 같은 방법으로 15초 간격 10번 이상을 다시 센다.
   - 실기기 TalkBack에서도 같은지 확인한다(§6).
2. **(고침, §8-2) 시작·이어서 바치기를 두 번 누르면 첫 알이 넘어감 (Android)** — 시작 화면 "이어서 바치기"를 50–150ms 간격으로 두 번(5/5), 기도 탭 카드 "이어서 바치기"(2/2),
   "환희의 신비로 시작하기"(1/1), "네, 새로 시작해요"(1/1): 둘째 탭이 막 열린 기도 화면의 탭 영역에 닿아 한 알(진동 포함)이 넘어갔다. 새로 시작하면 십자가가 아니라 "시작 큰 알"에서 시작한다.
   iOS는 XCUITest `doubleTap()`으로 2/2 넘어가지 않았다. 독립 검증이 짐작한 대로, 기도 화면을 연 뒤 약 400ms는 탭을 받지 않게(예: 열 때 두 번 탭 방지 시각을 지금으로) 하면 된다.
3. **(고침, §8-3) 뒤로 직후 약 220ms 동안 나가는 기도 화면이 탭을 받음 (Android, NIT)** — 뒤로 키 뒤 0.05–0.22초에 누른 탭이 사라지는 중인 기도 화면에서 한 알을 넘겼다(8/8). 화면을 떠나려던 사람이
   한 알을 더 세게 된다(위치는 저장되고 시작 화면에 보임). 2와 같은 자리에서 "화면이 떠나는 중에는 넘기지 않기"를 함께 다루면 된다.
4. **효과가 없는 기기에서 MEDIUM이 LIGHT보다 짧음 (확인 필요, NIT)** — 에뮬레이터 진동기는 HEAVY_CLICK이 없어 대체 파형(31–37ms)으로, TICK(약 100ms)보다 짧게 울렸다.
   진동기마다 다르므로 앱 결함으로 단정하지 않는다. 실기기(특히 HEAVY_CLICK을 지원하지 않는 기기)에서 단 끝이 더 강하게 느껴지는지 확인하고, 아니면 MEDIUM을 원샷·파형으로 바꾸는 것을 검토한다(P14).
5. (참고, 문제 아님) TalkBack은 상태를 라벨보다 먼저 읽는다("…, 성모송. 다음 알. Button"). 오늘 탭 체크 상자("완료됨. 삼종기도. Check box")와 같은 TalkBack 기본 순서다.
6. (참고) 완료 화면이 나타나면 TalkBack 포커스가 "뒤로"로 옮겨 간다(탭 영역 노드가 사라지므로). 완료 안내는 그 전에 읽혔다.
   — 정정(§8-5): TalkBack 동작 로그로는 읽혔지만 음성(TTS) 로그로는 0.43초 만에 "뒤로. Button"에 끊겼다. 완료 안내도 알림으로 바꿔 고쳤다.

## 6. 사람이 실기기에서 확인해야 할 것

1. **iPhone**: 눈을 감고 알(light)·단 끝(medium)·마침(success)·되돌리기(warning)를 구분할 수 있는지. 자동 잠금 30초에서 기도 중에는 꺼지지 않고, 나가면 잠기는지.
   VoiceOver로 두 번 탭할 때마다 위치가 읽히는지(Android §5-1과 같은 누락이 없는지), 완료 안내가 나오는지.
2. **Android 실기기(API 33 이상, 삼성 One UI 권장)**: TICK이 느껴지는지(P14), 단 끝 HEAVY_CLICK이 TICK보다 강한지(§5-4), 터치 진동을 꺼도 울리는지(P11).
3. **Android API 26–32 실기기**: 시스템 터치 진동을 끄면 알 진동이 꺼지는지(S6, P11의 33 미만 범위). 에뮬레이터 API 29에는 진동기가 없어 못 쟀다.
4. **TalkBack 실기기**: §5-1이 실기기에서도 나는지, 고친 뒤 15초 간격으로 모든 알이 읽히는지(에뮬레이터는 12/12, §8-5).
   알림을 읽을 때마다 TalkBack이 자기 진동(TICK+CLICK)을 내는데, 앱의 알 진동과 섞여 헷갈리지 않는지(docs/02 §8-3 P17).
5. **두 번 탭(§5-2)**: 실제 손가락으로 "이어서 바치기"를 빠르게 두 번 눌러 보기(양 플랫폼).
6. 이 문서의 스크린샷 확인, 지도 신부의 순서·기도 이름 감수(AC7 둘째 항목, P1–P4).

## 7. 정리 상태

- Android `emulator-5560`: `font_scale 1.0`, `Night mode: no`, `low_power 0`, `haptic_feedback_enabled 1`, `screen_off_timeout 2147483647`, `stay_on_while_plugged_in 1`(처음 값),
  TalkBack 끔(`enabled_accessibility_services` 없음, `accessibility_enabled 0`), TalkBack 설정 파일 원래대로(크기 9,684 B, `pref_log_level` 없음),
  TalkBack 알림 권한은 다시 거두고 user-set 표시를 지움(허용 안 됨), adb 비루트. 이 브랜치 debug 빌드가 설치된 채로 두고 에뮬레이터를 껐다(`adb emu kill`).
- Android `emulator-5564`(API 29): `haptic_feedback_enabled 1`로 되돌리고 껐다. 이 브랜치 빌드가 설치되어 있다.
- iOS `Oratio-F2`: `content_size large`, `appearance light`로 되돌린 뒤 종료하고 삭제했다(`xcrun simctl shutdown` · `delete`).
- 임시 XCUITest 프로젝트·init 스크립트·원본 스크린샷·로그는 검증 폴더(scratch)에만 있고 커밋하지 않았다.

## 8. 수정 후 다시 확인

§5-1–§5-3을 고친 뒤, 고친 에이전트가 같은 Android 에뮬레이터와 새로 만든 iOS 시뮬레이터에서 다시 확인했다(독립 검증이 아님). 2026-10-05.

### 8-0. 고친 것

| 문제 | 원인 | 고친 내용 | 단위 테스트 |
|---|---|---|---|
| §5-1 TalkBack이 진행 안내를 절반만 읽음 | TalkBack은 같은 노드의 잦은 내용 변경을 거른다(공개 소스의 `WindowContentChangeAnnouncementFilter`). 알마다 상태가 바뀌는 탭 영역 라이브 영역이 그 대상이었다 | Android에서는 탭 영역을 라이브 영역으로 두지 않고, 상태가 바뀔 때마다 알림 이벤트(`View.announceForAccessibility`, `TYPE_ANNOUNCEMENT`)로 알린다 — `BeadCounter(announce = …)`, `platform/ProgressAnnouncer`(iOS는 `null`이라 지금처럼 라이브 영역). 완료 문구도 같은 알림으로(§8-5 정정) | `BeadCounterSemanticsTest.withAnAnnouncerEachNewStateIsSpokenOnceInsteadOfALiveRegion` |
| §5-2 시작·이어서 바치기 두 번 탭 | 둘째 탭이 막 열린 기도 화면에 닿았다 | 기도 화면은 resumed일 때만 탭을 세고, resumed가 된 뒤 400ms는 받지 않는다(`RosaryTapGate.hold`). Navigation 3은 화면 전환(200ms 페이드) 동안 화면을 STARTED로 두므로 열리는 화면은 전환이 끝난 뒤 400ms까지 탭을 세지 않는다 | `RosaryPrayingViewModelTest.theSecondTapOfTheDoubleTapThatOpenedTheScreenMovesNoBead`, `RosaryTapGateTest.holdStartsTheGapWithoutATap` |
| §5-3 뒤로 직후 탭 | 나가는 화면이 사라지는 동안 탭을 받았다 | 같은 규칙. 뒤로를 누르면 뒤 스택에서 빠진 화면은 곧바로 resumed가 아니게 된다(`onPause`) | `RosaryPrayingViewModelTest.aScreenThatIsLeavingOrInTheBackgroundTakesNoBeads` |

변이 검사: 넘기기의 resumed 확인 제거, `hold()` 제거, 되돌리기의 resumed 확인 제거 → `RosaryPrayingViewModelTest`가 각각 실패.
알림이 있어도 라이브 영역 유지, 알림을 부르지 않음, 첫 상태도 알림 → `BeadCounterSemanticsTest`가 각각 실패. 6건 모두 잡혔다.

### 8-1. 환경

- Android `Pixel_3a_API_33_arm64-v8a`(`emulator-5560`, 콜드 부팅), §2와 같은 TalkBack 14.2. 이 브랜치 debug APK를 덮어 설치했다(앱 데이터 유지).
- iOS 새 `Oratio-F2`(iPhone 16 · iOS 18.5). 확인 뒤 삭제했다.
- API 29 에뮬레이터(S6)는 띄우지 않았다: 햅틱 코드는 바뀌지 않았고 그 에뮬레이터에는 진동기가 없어 결과가 같다(§3-5). 실기기 확인이 남는다(§6).

### 8-2. 두 번 탭 (§5-2)

```bash
adb -s emulator-5560 shell "input tap X Y & (sleep G; input tap X Y) & wait"   # 둘째 탭이 G초 뒤에 시작
```

| 버튼 | 간격 G | 결과 |
|---|---|---|
| 기도 탭 카드 '이어서 바치기' | 0.1 · 0.05초 | 2/2 기도 화면이 열리고 위치 그대로(시작 큰 알), 진동 기록 없음 |
| (대조) 같은 카드 | 1.0초 | 기도 화면에서 한 알(시작 1번째 작은 알, TICK 1) — 둘째 탭이 기도 화면에 닿는다는 대조 |
| 시작 화면 '이어서 바치기' | 0.05 · 0.08 · 0.1 · 0.12 · 0.15초 | 5/5 위치 그대로, 진동 없음 |
| '네, 새로 시작해요' | 0.1초 | 고른 신비(고통)의 십자가에서 시작, 진동 없음 |
| '고통의 신비로 시작하기'(진행 없음) | 0.1초 | 십자가에서 시작, 진동 없음 |

### 8-3. 뒤로 직후 탭 (§5-3) · 빠른 재진입 (S7)

`input keyevent 4 & (sleep d; input tap 540 510)`(§3-6과 같은 방법, 매번 기도 화면에서 시작):

- d = 0.05 · 0.08 · 0.1 · 0.12 · 0.15 · 0.18 · 0.2 · 0.22초: **8/8 한 알도 넘어가지 않고 진동도 없이** 시작 화면에 남았다. d = 0.23초도 넘어가지 않았다.
- d = 0.25 · 0.3 · 0.35 · 0.4 · 0.5초: 탭이 시작 화면 '이어서 바치기'에 닿아 기도 화면에 다시 들어갔고, 5/5 `fl=KEEP_SCREEN_ON`·`mHoldScreenWindow`가 앱 창, 위치 그대로였다.

### 8-4. 회귀 확인 (탭·햅틱)

- 위(`input tap 540 450`)·아래(`540 1950`)·5dp 미끄러짐(`swipe 540 1200 545 1225 120`)이 각각 한 알, 되돌리기 한 알 + DOUBLE_CLICK, 0.6초 간격 두 탭 = 두 알.
- 0.6초 간격으로 30번 탭 → 정확히 30번째에 완료(진행 키 지워짐). 진동 기록은 HEAVY_CLICK 사이마다 TICK 10개, 마침에 세 번 커지는 파형(진폭 0.43·0.71·1.0).
- 0.3초 쉬며 `input tap` 61번은 32알만 셌다. `input` 실행 시간이 들쭉날쭉해 400ms보다 가까운 탭이 생긴 것으로, P13대로다.

### 8-5. TalkBack (§5-1, AC4·AC9)

§3-9와 같은 방법(로그 단계 verbose, `qwerty2` 키 이벤트). 이번에는 실제로 소리 낸 문장을 TTS 로그 `SpeechControllerImpl: Speaking fragment text "…"`로 셌다(동작 로그 `Actors … SPEAK`만으로는 끊긴 낭독을 알 수 없다).

| 구간 | 방법 | 결과 |
|---|---|---|
| 15초 간격 12번(1단 1번째 → 1단 10번째 → "1단을 마쳤어요. 2단 큰 알" → 2단 1번째) | Alt+Enter | **12/12** 한 번씩 읽음 |
| 3초 간격 5번 + 1초 간격 3번(2단 5번째 → "2단을 마쳤어요. 3단 큰 알" → 3단 1번째) | 화면 탭(`input tap`, TalkBack 포커스는 탭 영역 그대로) | **8/8** 읽음. 1초 간격은 에뮬레이터 음성이 느려 밀렸지만 빠짐없이 차례로 나왔다 |
| 한 알 되돌리기 2번(6초 간격) | Alt+Enter | **2/2** "한 알 되돌렸어요. 3단 큰 알, 주님의 기도", "한 알 되돌렸어요. 2단 10번째 알, …" |
| 마침에서 누르기 | Alt+Enter | "10월 5일 월요일 기도에 기록했어요."를 끝까지 읽은 뒤(19:47:56) "뒤로. Button"(19:48:04) |

- 중복 없음: 포커스된 탭 영역의 상태 설명 변경도 두 알에 한 번꼴로 TalkBack 규칙을 통과하지만(`EventTypeWindowContentChangedFeedbackRule … nodeLiveRegion=0, nodeNotFrequentAnnounced=true`), 같은 문장을 아직 읽는 중이라 TalkBack이 중복으로 버렸다(그 문장의 `Speaking fragment` 줄이 없다).
- **정정(§3-9 22번)**: 수정 전 로그를 TTS 줄로 다시 보니 완료 문장은 시작한 지 0.43초 만에 "뒤로. Button"에 끊겼다. 라이브 영역 낭독은 끊길 수 있는 순서(QUEUE)로 들어가고, 탭 영역이 사라지며 옮겨 간 포커스 낭독이 끊었다. 알림 이벤트는 끊기지 않는 순서(`QUEUE/UNINTERRUPTIBLE`)로 쌓이므로 완료 문구도 알림으로 바꿨다.
- **TalkBack 자체 진동**: 알림을 읽기 시작할 때마다 TalkBack(opPkg `com.google.android.marvin.talkback`)이 `PRIMITIVE_TICK` + 50ms 뒤 `PRIMITIVE_CLICK`(usage TOUCH)을 냈다(27건). TalkBack '진동 피드백' 설정을 따르고, 앱의 알 진동(MEDIA)과는 따로다. 라이브 영역 때는 없었다 → docs/02 §8-3 P17, §6.
- 시험 도구 문제(앱 결함 아님): 처음 3초 간격 키 입력에서 TalkBack이 늦어 Alt 키 놓기가 앱으로 전달되었고(`InputDispatcher: Dispatching key to … MainActivity`, `KeyEvent … keyCode=ALT_LEFT … action=UP`),
  창이 키보드 모드가 되며 첫 포커스 대상인 '뒤로'로 포커스가 옮겨 갔다. 이어진 키 입력이 '뒤로'와 시작 화면을 눌러 진동 스위치가 꺼졌다(다시 켬). 그 앞 3번은 모두 읽혔다. 손가락으로 쓰는 TalkBack에는 키 이벤트가 없으므로 이 구간은 화면 탭으로 다시 쟀다.

### 8-6. iOS (Oratio-F2)

§2와 같은 커밋하지 않는 임시 XCUITest로 확인했다.

| 단계 | 결과(탭 영역 라벨 · 값) |
|---|---|
| 새 시뮬레이터, '환희의 신비로 시작하기' `doubleTap()` | 다음 알 · "환희의 신비를 시작해요. 시작 십자가, 성호경, 사도신경"(넘어가지 않음) |
| 1.5초 뒤 탭 | "시작 큰 알, 주님의 기도" — 열린 뒤에는 탭을 센다(iOS에서도 resumed가 온다) |
| 시작 화면 '이어서 바치기' `doubleTap()`, 기도 탭 카드 '이어서 바치기' `doubleTap()` | 각각 위치 그대로(시작 2번째 작은 알) |
| 그 뒤 탭 1번 + 56번 | 56번째에 정확히 마침(모든 탭을 셈), 마침 탭 → "10월 5일 월요일 기도에 기록했어요." |

iOS 탭 영역은 그대로 Polite 라이브 영역이다(`BeadCounterSemanticsTest.tapAreaIsAPoliteLiveRegion`). VoiceOver 낭독은 실기기 확인(§6).

### 8-7. 단위 테스트 · 빌드

```bash
find . -path ./.git -prune -o -type d -path '*/build/test-results' -prune -exec rm -rf {} +
./gradlew allTests --no-build-cache --init-script <scratch>/sim-device.init.gradle   # BUILD SUCCESSFUL (iOS 테스트는 Oratio-F2에서)
scripts/test-counts.sh                                                              # test-counts: OK
./gradlew :androidApp:assembleDebug :shared:linkDebugFrameworkIosSimulatorArm64      # BUILD SUCCESSFUL
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'platform=iOS Simulator,id=<Oratio-F2>' build   # ** BUILD SUCCEEDED **
```

| 모듈 | 타깃 | 테스트 | 실패·건너뜀 |
|---|---|---|---|
| `core/liturgy` | jvmTest · iosSimulatorArm64Test | 117 · 111 | 0 |
| `core/designsystem` | testAndroidHostTest · iosSimulatorArm64Test | 64 · 85 | 0 |
| `core/data` | jvmTest · iosSimulatorArm64Test | 51 · 51 | 0 |
| `shared` | testAndroidHostTest · iosSimulatorArm64Test | 124 · 121 | 0 |
| 합계 | | 724 | 0 |

### 8-8. 다시 하지 않은 것

- S6(API 26–32에서 터치 진동 끔): 햅틱 코드가 바뀌지 않았고 API 29 에뮬레이터에는 진동기가 없다. 실기기 대기(§6).
- 화면 꺼짐 타임아웃 실험·iOS `idleTimerDisabled` 로그, 저장·이어하기, 큰 글자·다크: 해당 코드와 화면 배치가 바뀌지 않았다. 빠른 재진입에서 화면 꺼짐 방지가 유지되는 것은 §8-3에서 다시 봤다.

### 8-9. 정리 상태

- Android `emulator-5560`: TalkBack 끔(`enabled_accessibility_services` 없음, `accessibility_enabled 0`), TalkBack 설정 파일은 원래 파일과 같음(9,684 B), 알림 권한은 다시 거두고 user-set·user-fixed 표시를 지움, adb 비루트,
  `font_scale 1.0`·`low_power 0`·`haptic_feedback_enabled 1`·`screen_off_timeout 2147483647`·`stay_on_while_plugged_in 1`·라이트 모드(바꾸지 않음). 앱 진동 켬, 진행 중인 묵주기도 없음. `adb emu kill`로 껐다.
- iOS `Oratio-F2`: 종료하고 삭제했다. 임시 XCUITest·init 스크립트·로그는 검증 폴더(scratch)에만 있다.
