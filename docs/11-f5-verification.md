# 11. F5 알림 검증 기록

> 목적: 브랜치 `feat/f5-reminders`의 알림(삼종기도·묵주기도·54일·9일기도 리마인더)이 [02-product.md](02-product.md) §8-6 수용 기준과 임시 규칙 P1–P15대로
> 기기에서 동작하는지, **실행한 명령과 실제로 본 결과**를 남긴다. 형식은 [10-f3-verification.md](10-f3-verification.md)를 따른다.
>
> - 검증일: 2026-11-21 · 브랜치 `feat/f5-reminders`. 커밋 해시는 적지 않는다(병합 때 바뀐다).
> - 구현한 세션이 직접 검증했다(F3처럼 따로 맡긴 독립 검증이 아니다). Android·iOS 실행기 코드는 에이전트가 짰고 병합하면서 직접 읽어 검토했다.
> - 스크린샷은 `assets/f5/`에 긴 변 1200px 이하로 줄여 담았다(`sips -Z 1200`). 상태 표시줄 시각은 실제 시각이다.
> - 개발자 컨트롤의 시계 프리셋은 알림에 영향을 주지 않는다(알림은 실제 시계로 계획한다, P10). 에뮬레이터·시뮬레이터의 시계를 옮기지 않았다.

## 1. 요약

| 항목 | 판정 | 한 줄 결과 |
|---|---|---|
| 단위 테스트 | 통과 | 결과 폴더를 지우고 `allTests --no-build-cache` → 1232개, 실패 0, `scripts/test-counts.sh` OK(1049 → 1232)(§3-0) |
| 빌드 | 통과 | debug APK 25,512,541 B, release APK(unsigned) 21,674,686 B(경고·오류 0), iOS 앱 `xcodebuild` 성공, `compileKotlinIosArm64` 성공 |
| 첫 실행에 권한을 묻지 않음 | 통과 | Android API 36: `POST_NOTIFICATIONS granted=false`, 앱 알람 0개, 권한 창 없음. iOS: 실행 로그 `pending=0` |
| 켤 때 권한 요청 | 통과 | 두 플랫폼 모두 스위치를 켠 순간에 처음 뜬다(§3-1, §3-3) |
| 거부 | 통과 | 스위치는 켜진 채 안내 카드("기기에서 알림이 꺼져 있어요")와 "기기 설정 열기". 알람·요청 0개. Android는 이 앱의 알림 설정 화면(`AppNotificationSettingsActivity`), iOS는 설정 앱이 앞에 뜬다 |
| 허용 후 복귀 | 통과(Android) | 시스템 설정에서 허용하고 돌아오면 카드가 사라지고 알람이 걸린다 |
| 알람은 하나 | 통과 | API 36·29 모두 `dumpsys alarm`에 이 앱의 알람이 정확히 하나 |
| 알림 게시 | 통과 | 앱 프로세스를 죽인 상태(콜드 스타트)에서 알람이 울려 게시. tag·채널 `rosary`, category `reminder`, 알림 시각 표시, `AUTO_CANCEL`, 누르면 앱이 열림 |
| 그날 묵주기도를 마치면 그날 알림만 취소 | 통과 | 체크 → 알람이 오늘 18:30 → 내일 18:30, 체크 해제 → 오늘로 돌아옴 |
| 기도일 경계 전 시각(P13) | 통과 | 00:05 알림 → 알람이 달력 11-22 00:05, id는 기도일 `rosary-2026-11-21` |
| 정확한 알람 | 통과 | API 36 기본(거부): `INEXACT_IDLE` + 안내 카드. 허용하면 시스템 방송을 받아 스스로 `EXACT`(`window=0`)로. API 29: 늘 `EXACT`, 카드 없음 |
| 재부팅 | 통과 | 앱을 열지 않았는데 `BOOT_COMPLETED`가 프로세스를 깨워 알람을 다시 걸었다 |
| 깊은 Doze | 통과 | 화면 끔 + `force-idle`(깊은 Doze `IDLE`)에서 비정확 알람이 허용 창 안에 울렸다 |
| 시각 변경 방송 | 통과 | 에뮬레이터 시계 동기화(`TIME_SET`)를 리시버가 받아 다시 계획했다 |
| iOS 요청 등록 | 통과 | 허용 뒤 `pending=3 ids=[angelus-06, angelus-18, rosary]`(반복 요청 셋), 두 번 동기화해도 3개 |
| Android 정확한 알람 권한을 거두면 | **한계** | 시스템이 앱을 종료하고 정확한 알람을 지운다 → 앱을 다시 열 때까지 알림이 멈춘다(§5-2) |
| 실기기·TalkBack·VoiceOver·54일기도 화면 | **미확인** | §6 |

수용 기준 반영은 §4, 발견한 문제는 §5, 사람이 해야 할 확인은 §6이다.

## 2. 환경

| 항목 | 값 |
|---|---|
| macOS / Xcode | 26.5.1 / 26.6 (17F113) |
| 툴체인 | Kotlin 2.4.20 · CMP 1.12.1 · AGP 9.3.1 · JDK 21 (README) |
| Android 에뮬레이터 | Emulator 37.2.12.0. `Small_Phone` — Android 16(API 36) google_apis_playstore arm64 720×1280(주 검증), `Pixel_2_XL_API_29` — Android 10(API 29, 런타임 알림 권한·정확한 알람 권한이 없는 경로). 둘 다 `-no-window`. API 36 이미지는 user 빌드라 `adb root`가 안 된다 |
| iOS 시뮬레이터 | iPhone 16 · iOS 18.5, 언어 ko-KR |
| 화면 조작 | Android: `uiautomator dump`로 글자·설명을 찾아 `input tap`(검증용 스크립트, 커밋 안 함). iOS: docs/06 §3-3과 같은 방식의 **커밋하지 않는 임시 XCUITest**(`XCUIApplication(bundleIdentifier:)`, CocoaPods의 `xcodeproj` gem으로 만든 UI 테스트 전용 프로젝트) |

## 3. 절차와 결과

### 3-0. 단위 테스트 · 빌드

```bash
find . -path ./.git -prune -o -type d -path '*/build/test-results' -prune -exec rm -rf {} + ; ./gradlew allTests --no-build-cache ; scripts/test-counts.sh
```
`BUILD SUCCESSFUL`, `test-counts: OK`, 합계 1232개·실패 0·건너뜀 0.

| 모듈 | 타깃 | 테스트 |
|---|---|---|
| core/liturgy | jvmTest · iosSimulatorArm64Test | 117 · 111 |
| core/designsystem | testAndroidHostTest · iosSimulatorArm64Test | 77 · 119 |
| core/data | jvmTest · iosSimulatorArm64Test | 121 · 116 |
| shared | testAndroidHostTest · iosSimulatorArm64Test | 292 · 279 |

이번 기능의 새 테스트 183개: 계획 `ReminderPlanTest` 18(부활 이름은 **2026–2040 전 기간**에서 부활 시기에만), iOS 묶기 `IosReminderPackingTest` 11(켤 수 있는 모든 조합 × 여러 날짜에서 ≤ 64), Android 알람 사슬 `AndroidAlarmChainTest` 5, 문구 `ReminderCopyToneTest`·`ReminderSettingsCopyToneTest`, 동기화 `ReminderSyncTest` 10, 화면 상태·ViewModel, 설정 키·`setReminderTime`, Android 순수 함수(`AlarmModeTest` 등 11), iOS 요청 변환 `IosReminderRequestsTest` 3, 시각 입력 10.

빌드: `:androidApp:assembleDebug`, `:androidApp:assembleRelease`, `:shared:compileKotlinIosArm64`, `xcodebuild … -scheme iosApp`(docs/06 §3-3의 명령) 모두 성공. iOS 정적 프레임워크의 객체 파일에 `-framework UserNotifications` 자동 링크 항목이 있어(`otool -l`) Xcode 프로젝트는 바꾸지 않았다.

### 3-1. Android API 36 (`Small_Phone`)

설치 직후:
```
POST_NOTIFICATIONS: granted=false        # 첫 실행에 묻지 않았다
dumpsys alarm | grep com.soo.oratio      # 0줄
mCurrentFocus = com.soo.oratio/.MainActivity   # 권한 창 없음
```
나 › 설정 › 알림 설정(스크린샷 `android-reminders-off.png`).

- **켜면 처음 묻는다**: "묵주기도 알림"을 누르자 "Allow 늘기도 to send you notifications?"가 떴다(`android-permission-dialog.png`).
- **거부**: "Don’t allow" → 스위치는 켜진 채 안내 카드와 "기기 설정 열기"(`android-reminders-blocked.png`). logcat `reminders next=none`, 앱 알람 0개.
- **기기 설정 열기** → 포커스 `com.android.settings/…Settings$AppNotificationSettingsActivity`("All 늘기도 notifications"). 거기서 켜고 뒤로 가자 `POST_NOTIFICATIONS granted=true`, 카드가 사라지고 logcat `reminders next=rosary-2026-11-21 at=…(20:00) mode=INEXACT_IDLE`.
- **정확한 알람 안내 카드**: 정확한 알람이 기본 거부라 화면 아래에 "정확한 시각에 알려 드리려면 '알람 및 리마인더'를 허용해 주세요…"와 "알람 설정 열기"(`android-reminders-exact-card.png`, 같은 화면에 시각 입력 "오후 8시"와 시·분 버튼, `android-reminders-on.png`).
- **알람은 하나**:
  ```
  RTC_WAKEUP … com.soo.oratio   tag=*walarm*:com.soo.oratio.reminder.ALARM
  origWhen=2026-11-21 20:00:00.000 window=+1h0m0s0ms        # 3시간 뒤 알람: 시스템이 미룰 수 있는 상한 1시간
  origWhen=2026-11-21 17:30:00.000 window=+5m56s985ms       # 8분 뒤 알람: 남은 시간의 0.75배
  ```
- **기도일 경계(P13)**: 시각 입력으로 "오전 12시 5분"까지 가자 알람이 `2026-11-22 00:05`, id는 `rosary-2026-11-21`.
- **울림(콜드 스타트)**: 시각을 17:30으로 맞추고 홈으로 나간 뒤 `am kill`(프로세스만 종료, 알람은 유지)로 프로세스를 없앴다(`pidof` 비어 있음). 17:32:50에 새 프로세스(pid 3497 → 7507)에서 `reminders next=rosary-2026-11-22 at=…(내일 17:30)` — 허용 창(+5m56s) 안이다.
  ```
  NotificationRecord … id=0 tag=rosary importance=3 channel=rosary flags=AUTO_CANCEL category=reminder
  android.title=묵주기도   android.text=묵주기도 시간이에요. 잠시 시간을 내 볼까요?   when=17:30(알림 시각)
  ```
  알림창에는 "늘기도 · 3m"과 아치 + 십자가 단색 아이콘(`android-notification-shade.png`). 알림을 누르자 `MainActivity`가 앞에 뜨고 알림은 사라졌다(`AUTO_CANCEL`).
- **그날 완료 → 취소**: 시각을 18:30으로 올린 뒤 오늘 탭에서 "묵주기도"를 체크("1/2 완료", `android-today-rosary-checked.png`) → 알람이 `2026-11-21 18:30` → `2026-11-22 18:30`(logcat `next=rosary-2026-11-22`). 체크를 풀자 다시 `2026-11-21 18:30`.
- **정확한 알람 허용**: `appops set com.soo.oratio SCHEDULE_EXACT_ALARM allow` → 시스템이 `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`를 보냈고 리시버가 스스로 `mode=EXACT`로 다시 걸었다: `window=0 exactAllowReason=permission`.
- **재부팅**: `adb reboot` 뒤 앱을 열지 않았는데 앱 프로세스(pid 3053)가 떠 있고 logcat `mode=EXACT`, 알람 `2026-11-21 18:30 window=0`이 되살아났다(`BOOT_COMPLETED`).
- **시각 변경 방송**: 17:43:31에 에뮬레이터 시계 동기화로 `TIME_SET`이 왔고(여러 앱의 WorkManager 리시버가 같은 방송을 받았다) 리시버가 다시 계획했다(같은 17:45 알람).
- **깊은 Doze**: 시각을 17:45로 맞춘 비정확 알람 + `dumpsys battery unplug` + 화면 끔(`KEYCODE_SLEEP`) + `dumpsys deviceidle force-idle` → 깊은 Doze `IDLE`. 17:48:32(허용 창 17:45–17:50:35 안)에 알람이 울려 알림이 게시되고 `next=rosary-2026-11-22`가 걸렸다. `setAndAllowWhileIdle` 선택(P5)의 근거다. 확인 뒤 `unforce`·`battery reset`·`appops … default`로 되돌렸다.
- **정확한 알람 권한을 거둠**: `appops set … SCHEDULE_EXACT_ALARM deny` → 앱 프로세스가 사라지고 `dumpsys alarm`에 앱 알람이 없다(§5-2). 앱을 다시 열자 복귀 때 동기화가 `INEXACT_IDLE` 알람(17:45)을 다시 걸었다.

### 3-2. Android API 29 (`Pixel_2_XL_API_29`)

앱을 열고 나 › 설정 › 알림 설정 › "묵주기도 알림": **권한 창이 뜨지 않았고**(`mCurrentFocus`가 `MainActivity`), logcat `reminders next=rosary-2026-11-21 at=…(20:00) mode=EXACT`, 막힘·정확한 알람 카드 모두 없음. `dumpsys alarm`: `RTC_WAKEUP … com.soo.oratio`(태그 `…reminder.ALARM`) 하나.

### 3-3. iOS 시뮬레이터 (iPhone 16, iOS 18.5)

앱 실행 콘솔(`simctl launch --console`): 설정이 모두 꺼진 첫 실행에서 `Oratio reminders pending=0 ids=[]` — 알림 실행기가 `UNUserNotificationCenter`를 읽는 경로가 앱에서 충돌 없이 돈다.

임시 XCUITest 두 개(앱을 새로 설치해 알림 권한 상태를 초기화한 뒤 각각 실행):
- `testDenyShowsTheBlockedCardAndOpensSettings`(13.7초, 통과): 나 › 설정 › 알림 설정 → "묵주기도 알림"을 켜면 권한 창(`ios-permission-alert.png`) → "허용 안 함" → 스위치는 켜진 채 안내 카드(`ios-reminders-blocked.png`) → "기기 설정 열기" → 설정 앱이 앞에 떴다.
- `testAllowThenTurnOnReminders`(15.3초, 통과): 아침 6시를 켜면 권한 창 → "허용" → 저녁 6시·묵주기도도 켬(`ios-reminders-on.png`). 이어서 앱을 다시 띄운 콘솔:
  ```
  Oratio reminders pending=3 ids=[angelus-06, angelus-18, rosary]
  Oratio reminders pending=3 ids=[angelus-06, angelus-18, rosary]
  ```
  켠 흐름마다 **반복 요청 하나씩**(평소의 `packForIos` 결과)이고, 시작·복귀로 두 번 동기화해도 3개 그대로다(같은 id는 교체되어 중복이 없다).

## 4. F5 수용 기준 ([02-product.md](02-product.md) §8-6)

| 기준 | 근거 |
|---|---|
| 삼종기도 6·12·18시를 각각 켜고 끌 수 있다 | `ReminderPlanTest.angelusMakesTwelveRemindersPerEnabledSlot`, `ReminderSettingsViewModelTest.togglingAnAngelusSlot…`, iOS 임시 UI 테스트(§3-3) |
| 부활 시기에는 "부활 삼종기도" | `ReminderPlanTest.easterNameAppearsOnlyInTheEasterSeasonFrom2026To2040`(전 기간), 경계 두 곳 테스트. iOS 한계는 P3 |
| 묵주기도 리마인더(시각 선택)·54일·9일기도 리마인더(일차 포함), 그날 완료 시 취소 | `ReminderPlanTest`, `ReminderSyncTest`, §3-1(체크 → 내일로). 54일·9일기도 화면은 §6 |
| 같은 알림이 두 번 이상 울리지 않는다 | 결정적 id(`idsAreUniqueAndKindsNeverMix`), 알람 하나(§3-1·§3-2), iOS 두 번 동기화에도 `pending=3`(§3-3) |
| 다른 종류의 알림이 섞이지 않는다 | `idsAreUniqueAndKindsNeverMix`, `ReminderChannelTest`, 묶기 테스트(한 흐름에 반복과 날짜 지정 없음) |
| Android 정확한 알람 폴백과 안내 | §3-1(`INEXACT_IDLE` + 카드, 허용하면 `EXACT`). "10분 창"은 P5의 비정확 알람으로 구현 |
| iOS 대기 알림 ≤ 64 | `IosReminderPackingTest.neverMoreThanSixtyFourAndNoStreamMixesRepeatingAndDated`. 한도를 넘길 때의 실제 iOS 동작은 §6 |
| 문구는 초대, 빨간 배지 없음 | `ReminderCopyToneTest`·`ReminderSettingsCopyToneTest`, iOS 요청 변환 테스트(배지 없음), Android 채널 `setShowBadge(false)` |
| 권한은 켤 때 요청 | §3-1·§3-3(첫 실행에는 묻지 않고 켠 순간 처음 뜸) |

## 5. 발견한 문제

1. **비정확 알람의 지연 상한이 한 시간이다.**(고침) 처음 안내 문구는 "10분쯤 뒤에"였는데, `dumpsys alarm`에서 정확한 알람이 없는 알람의 `window`가 먼 알람은 `+1h`였다(남은 시간의 0.75배, 최대 1시간). 문구를 "정한 시각에서 몇 분(길게는 한 시간쯤) 지나서"로, P5·docs/02·docs/04를 실측에 맞게 고쳤다.
2. **정확한 알람 권한을 거두면 알림이 멈춘다.**(한계, 보강안은 아래) 시스템이 앱 프로세스를 종료하고 정확한 알람을 모두 지우며, 그 시점에 우리 코드는 실행되지 않는다. 앱을 다시 열면 복귀 때 동기화가 비정확 알람으로 복구한다. Android 14+는 기본이 거부라 대부분은 정확한 알람을 허용하지 않아 이 경로가 아니고, 허용했다가 거두는 경우에만 해당한다. 보강안: 정확한 알람과 함께 정해진 시각 + 10분에 비정확 알람 하나를 안전망으로 건다(정확한 알람이 정상이면 다음 계획이 같은 PendingIntent를 교체해 울리지 않고, 사라졌을 때만 울려 `dueOnAlarm`의 60분 안에서 게시하고 사슬을 잇는다). 구조가 알람 둘로 바뀌어 이번 PR에서는 넣지 않았다.
3. **개발 중 단위 테스트가 잡은 것**: `packForIos`가 오늘 묵주기도를 이미 마친 경우에도 앞 7일이 연속이라는 이유로 반복 트리거로 묶어 오늘 저녁에 울릴 뻔했다(첫 알림이 지금 이후 그 시각의 가장 가까운 순간인지도 확인하도록 고침). 카탈로그 시맨틱스 테스트가 단계 버튼의 기호("−", "+")가 병합 전 트리에서도 낭독 대상이면 실패하는 것을 알려 줘서 기호 글자 노드에서 직접 지웠다.
4. **권한 창 뒤에 막힘 카드가 먼저 보였다.**(고침) iOS 권한 창 스크린샷에서 발견했다. 아직 묻는 중인데 "알림이 꺼져 있어요" 카드가 창 뒤에 비쳤다. 창이 떠 있는 동안은 허용 여부를 "알 수 없음"으로 두고 답이 오면 정하도록 고쳤다(`ReminderSettingsViewModelTest`).
5. **문서가 틀리거나 모순이던 곳**: docs/04의 "재부팅 뒤 재등록은 미확인"(실제로는 필수), "재예약 전에 먼저 지운다"(같은 id 교체로 충분), "정적 프레임워크라 Xcode가 `-framework`를 링크해야 한다"(틀림, 자동 링크 항목이 있다), docs/02 §8-2와 방안 A의 모순. 모두 고쳤다.

## 6. 사람이 실기기에서 확인해야 할 것

- **iPhone 실기기**: 권한 창과 알림 수신(잠금 화면 포함), 반복 알림이 정한 시각에 오는지, 앱을 오래 열지 않았을 때 삼종기도가 계속 오는지, 부활 시기 경계(2027-03-28 부활 대축일, 성령 강림 대축일 다음 날) 앞뒤의 이름. 시뮬레이터는 시계를 옮길 수 없어 이름은 단위 테스트가 근거다.
- **iOS 대기 알림 64개를 넘길 때** 어느 요청이 버려지는지(우리는 넘기기 전에 먼저 지우도록 했으나 실제 동작은 보지 못했다), `getPending…`이 직전 `removePending…` 결과를 항상 반영하는지(디버그 로그의 정확성).
- **Galaxy S25 등 실기기**: 알림·알람이 도착하는 시각, 삼성 "깊은 절전 앱"·절전 모드에서 알람이 늦거나 막히는지, "알람 및 리마인더" 허용 화면의 문구, 알림 아이콘이 실제 크기에서 제대로 보이는지.
- **TalkBack·VoiceOver**: 알림 설정 화면의 스위치 상태 낭독, 시각 입력(값이 "라벨 + 오후 8시 30분"으로 읽히는지, 단계 버튼이 "묵주기도 알림 시각 시 늘리기"처럼 읽히는지), 안내 카드. 시각 입력이 시니어에게 느리지 않은지(시 ±1, 분 ±5).
- **54일·9일기도 알림 화면**: 기도를 만들어 켜는 흐름과 시각 저장은 단위 테스트(`ReminderSettingsViewModelTest`·`NovenaRepositoryTest`·`ReminderPlanTest`)만 있고 화면에서는 보지 않았다.
- **시간대 변경**(`TIMEZONE_CHANGED`)과 **앱 업데이트 뒤**(`MY_PACKAGE_REPLACED`) 알람 재등록: 리시버 경로는 `BOOT_COMPLETED`·`TIME_SET`과 같지만 이 두 방송은 직접 보내 보지 않았다.
- **출시 전 결정**: Google Play의 정확한 알람(`SCHEDULE_EXACT_ALARM`) 선언 정책, 알림 문구 검수, 부활 삼종기도 시기 경계(P15) 지도 신부 확인.

## 7. 정리 상태

- Android 에뮬레이터 둘과 임시 UI 테스트 프로젝트(저장소 밖 임시 폴더, 커밋 안 함)는 정리했다. iOS 시뮬레이터에는 이 빌드가 설치돼 있다.
- 기기 검증(§3-1~§3-3)은 §5-1·§5-4의 수정 **앞** 빌드로 했다. 그 두 수정(안내 문구, 권한 창이 떠 있는 동안 막힘 카드 숨김)은 단위 테스트와 그 뒤 §3-0 전체 재실행으로만 확인했고 기기에서 다시 보지는 않았다.
