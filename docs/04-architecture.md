# 04. 기술 아키텍처 — KMP 골격·플랫폼 연동·전례력 엔진

> 목적: 툴체인, 모듈 구조, 플랫폼 연동 설계, 데이터·프라이버시, 전례력 엔진 명세와 테스트 케이스를 정해 골격 구현과 P0 구현의 기준으로 쓴다.
> 기준일 2026-09-28 리서치 / 2026-10-02 작성

## 1. 툴체인 (2026-09 기준 stable)
| 항목 | 버전 | 메모 | 리서치 근거 |
|---|---|---|---|
| Kotlin | 2.4.20 | 2.5.0 정식은 2026-12 예정 | 2.4.20(2026-09-07) stable. KGP 2.4.20 공식 호환: Gradle 7.6.3–9.7.0, AGP 8.5.2–9.3.1, Xcode 26.4 |
| Compose Multiplatform | 1.12.1 | iOS stable. Navigation 3는 1.10부터 iOS 지원 | 1.12.1(2026-09-22). 1.13.0-alpha01(2026-09-10): iOS Dynamic Type 개선, Android minSdk 24로 상향 |
| AGP | 9.3.1 | KGP 2.4.20 공식 호환 상한. 9.4.x는 호환표 밖이라 보류 | 9.4.1(2026-09-18) 최신, Gradle 9.6.0+·JDK 17 필요, 동작 미확인 |
| Gradle | AGP 9.3.1 최소 요구 이상, KGP 상한(9.7.0) 이하 | wrapper로 고정 | |
| JDK | 17 | 로컬 Corretto 17 | |
| Xcode | 로컬 26.6 (KGP 공식 테스트 버전은 26.4) | 2027-04부터 iOS 27 SDK 필수 → Kotlin 2.5.x로 올릴 계획 필요 | 2026-04-28부터 App Store 업로드에 Xcode 26+/iOS 26 SDK 필수. Xcode 27 지원 Kotlin 버전 미확인 |
| Android | compileSdk 37, targetSdk 36 (Play 필수), minSdk 26 | compileSdk 37은 CMP 1.12.1의 androidx.compose 1.12.1 AAR 메타데이터 요구(36이면 `checkDebugAarMetadata` 실패). 알림 채널(API 26)을 호환 분기 없이 사용 | Google Play 2026-08-31부터 신규·업데이트 앱 targetSdk 36 필수 / 골격(feat/kmp-scaffold) 빌드 결과 |
| iOS | 최소 16.0 | 잠금화면 위젯(iOS 16+) 대비 | CMP 1.11부터 iOS 최소 14, iosX64 타깃 제거 |

- iOS 타깃: `iosArm64`, `iosSimulatorArm64` (iosX64 없음).
- KSP 2.3.12는 Room을 넣을 때 추가한다.

CMP 1.8.0(2025-05, iOS Stable) 이후 주요 변화 (리서치 ③)
| 버전 | 내용 |
|---|---|
| 1.9 (2025-09) | Web Beta, iOS preferredFrameRate·PlatformImeOptions |
| 1.10 (2026-01) | Navigation 3 전 플랫폼(iOS 포함), 공용 @Preview, Hot Reload stable, UIKit interop overlay, IME inputView·inputAccessoryView |
| 1.11 (2026-05) | iOS 실험적 네이티브 텍스트 입력(UIView/UITextInput), concurrent rendering 기본, native/web 최소 Kotlin 2.3.10 |
| 1.12 (2026-08-25) | Skia m150, iOS lazy 스크롤 성능 개선 |

---

## 2. 모듈 구조

### 2-1. AGP 9 규칙
- AGP 9.0(2026-01)부터 `org.jetbrains.kotlin.multiplatform`과 `com.android.application`/`library`를 한 모듈에 함께 쓸 수 없다.
  - Android 진입점은 `androidApp`으로 분리한다.
  - KMP 모듈은 `com.android.kotlin.multiplatform.library` 플러그인과 `kotlin { android { … } }` 설정을 쓴다(`androidLibrary {}`는 AGP 9.1부터 deprecated). 리소스가 필요한 모듈은 그 안에 `androidResources { enable = true }`, JVM 단위 테스트가 필요하면 `withHostTest {}`를 둔다.
- AGP 9는 built-in Kotlin이 기본이라 `kotlin-android` 플러그인을 쓰지 않는다.
- `android.newDsl=false` 같은 임시 opt-out은 AGP 10에서 제거되므로 쓰지 않는다.
- KMP 라이브러리 모듈 제약
  - 빌드 variant 없음 → `debugImplementation` 대신 `androidRuntimeClasspath`
  - 리소스를 쓰려면 `androidResources { enable = true }`를 명시 (core:designsystem의 폰트)
  - namespace는 앱 모듈과 달라야 한다(§12)
- 2026-05부터 JetBrains 위저드 기본 구조: 전부 Compose인 앱 = `shared`(UI+로직 KMP 라이브러리) + `androidApp` + `iosApp`(Xcode 프로젝트, Gradle 모듈 아님). Oratio는 이 구조를 따른다.

### 2-2. 디렉터리
```
Oratio/
├─ androidApp/          com.android.application — MainActivity, Manifest
├─ iosApp/              Xcode 프로젝트 (Gradle 모듈 아님) — SwiftUI 진입점 → MainViewController
├─ shared/              KMP — App() 루트, iOS 프레임워크 산출. 추후 화면·DI·내비게이션
├─ core/designsystem/   KMP — 토큰, OratioTheme, 폰트(composeResources), 카탈로그 화면
├─ core/liturgy/        KMP(순수 Kotlin, UI 의존 없음, JVM 타깃 포함) — 전례 시기·전례색 엔진
├─ docs/
└─ gradle/libs.versions.toml
```
- Xcode 프로젝트 파일(pbxproj)은 손으로 만들지 않는다 → JetBrains KMP 위저드 산출물(Android + iOS, UI 공유)을 기반으로 한다.

### 2-3. 의존 방향
```
androidApp ──▶ shared ◀── iosApp (프레임워크)
                │
       ┌────────┴────────┐
       ▼                 ▼
core:designsystem    core:liturgy
(OratioAccent만 앎)   (LiturgicalColor만 앎)
```
| 모듈 | 아는 것 | 모르는 것 |
|---|---|---|
| core:designsystem | 시각 개념 `OratioAccent`(Green/Violet/Rose/Gold/Red), 토큰, 테마 | 전례 개념 전부 |
| core:liturgy | `LiturgicalColor`, 시기, 전례일 | Compose·UI 전부 |
| shared | 둘 다 | — |

- `LiturgicalColor` → `OratioAccent` 매핑은 **shared의 함수 하나**가 맡는다(백색 → Gold 포함, [03-design-system.md](03-design-system.md) §3-1).
- 진입점: `androidApp`의 MainActivity와 `iosApp`의 SwiftUI는 `App()`을 호스팅만 한다.

---

## 3. 골격 의존성 최소 원칙
| 넣는 것 | 이유 |
|---|---|
| Compose runtime / foundation / ui / resources | 디자인 시스템과 카탈로그 화면 |
| kotlinx-datetime 0.8.0 | 전례력 날짜 계산. 0.7에서 Instant/Clock이 kotlin.time으로 이동, dayOfMonth→day. 0.8에서 다음/이전 요일 함수 추가 |
| kotlin-test | 단위 테스트 |

- **Material3는 쓰지 않는다.**
  - JetBrains Material3는 1.9.0 이후 stable이 없다(1.9.0 stable / 1.12.0-alpha03이 CMP 1.12.1 페어, 최신 CMP 혼용 호환성 미확인).
  - 종이 기도서 무드에도 Material 기본 스타일이 맞지 않는다.
  - 디자인 시스템은 foundation 위에 직접 만든다.
- 나머지 라이브러리는 기능을 구현할 때 넣는다(§4).

---

## 4. 기능 구현 때 추가할 라이브러리 (선정만 해 둠)
| 라이브러리 | 버전 | 용도 | 메모 (리서치 ③) |
|---|---|---|---|
| Navigation 3 (JetBrains) | 1.1.2 | 내비게이션 | iOS는 reflection 불가 → SavedStateConfiguration에 polymorphic NavKey 등록. Google androidx.navigation3 1.2.0 ui는 Android 전용 |
| Lifecycle ViewModel | 2.11.0 | 화면 상태 | lifecycle-viewmodel-navigation3 2.11.0 |
| Koin | 4.2.2 | DI | Nav3 지원. 대안 Metro 1.4.5(컴파일러 플러그인, Kotlin 버전 민감) |
| Room + sqlite-bundled | 2.8.5 (+ sqlite-bundled 2.7.1) | 기도 기록 | 2.7.0부터 KMP. iOS BundledSQLiteDriver. KSP 2.3.12. 대안 SQLDelight 2.4.0 |
| DataStore Preferences | 1.2.1 | 설정 | KMP에서는 Preferences만. 대안 multiplatform-settings 1.3.0(App Group 공유 쉬움, 약 22개월 무릴리스) |
| kotlinx-serialization | 1.11.0 | 콘텐츠 JSON | |
| Alarmee | 2.7.1 | 반복 로컬 알림 | Apache-2.0, 반복 알림 지원. KMPNotifier 2.0.0은 단발 예약만 |
| Glance | 1.2.0 | Android 위젯 | Android 전용 |
| supabase-kt | — | 영적 예물 | 버전은 F4 구현 때 확정 |

P1 이후 후보
| 라이브러리 | 버전 | 용도 | 메모 |
|---|---|---|---|
| kotlinx-coroutines | 1.11.0 | 비동기 | |
| Media3 | 1.11.1 | Android 오디오 | MediaSessionService |
| TextToSpeechKt | 3.0.0 | TTS | MIT, Android/iOS/macOS/web |
| Coil 3 | 3.6.3 | 이미지 | coil-network-ktor3(Ktor 3.6.0) |
| ComposeMediaPlayer / mediamp | 0.11.4 / 0.5.0 | 오디오 | 백그라운드·잠금화면 미문서화 → 가이드 오디오에는 쓰지 않음 |

---

## 5. 플랫폼 연동 설계 (P0·P1 구현 때 적용)

### 5-1. 알림 (F5)
**공통**
- 알림 ID는 결정적으로 만든다: `종류 + 대상 + 날짜/슬롯` (예: angelus-06, novena-{id}-d12). 재예약할 때는 같은 종류의 기존 예약을 먼저 지운다 → 중복 알림 방지.
- 종류별로 예약을 분리한다(삼종기도·묵주기도·54일기도). 한 종류가 다른 종류의 슬롯을 쓰지 않는다.
- 예약 계획(무엇을 언제 몇 개)은 commonMain의 순수 함수로 계산하고 단위 테스트한다. 플랫폼 코드는 계획을 실행만 한다.

**iOS**
| 제약 | 설계 |
|---|---|
| 앱당 대기 알림 최대 64개(반복 트리거는 1개로 계산) | 삼종기도 = `UNCalendarNotificationTrigger(repeats: true)` 3개. 54일·9일기도처럼 날짜별 알림은 64개 이내로 롤링 예약하고, 앱 실행 시 다시 채운다. 예산 계산은 단위 테스트로 64 이하 보장 |
| 반복 트리거의 내용은 고정 (일반 지식 — 리서치 미수록, 구현 때 확인) | "부활 삼종기도" 문구 전환은 시기 경계에서 반복 트리거를 다시 등록해야 한다. 방안 A: 앱 실행·백그라운드 갱신 때 경계를 넘었으면 교체(알림은 끊기지 않지만, 앱을 열지 않으면 문구 전환이 늦을 수 있음). 방안 B: 경계 전후 구간을 날짜 지정 알림으로 예약(예산 소모, 앱을 오래 열지 않으면 알림이 끊길 수 있음). **F5 구현 때 스파이크로 결정** — 기본 제안은 A(알림이 끊기지 않는 것이 우선) |
| 커스텀 알림음 | 30초 미만 aiff/wav/caf, 앱 번들 또는 Library/Sounds |
| 알람급 알림 | AlarmKit(iOS 26+, NSAlarmKitUsageDescription, Swift 전용) — P0에서는 쓰지 않음 |

**Android**
| 제약 | 설계 |
|---|---|
| Android 14부터 SCHEDULE_EXACT_ALARM 신규 설치 기본 거부 | `canScheduleExactAlarms()` 확인 → 없으면 `setWindow()`(최소 10분 창) 또는 `setAndAllowWhileIdle()`로 대체. 설정 화면에서 권한 안내 |
| USE_EXACT_ALARM은 캘린더·알람시계 앱만(심사 판단 미확인) | 선언하지 않는다 |
| 채널 소리는 생성 후 변경 불가 | 소리 옵션별로 채널을 나눈다(종류 × 소리) |
| 시기별 문구 | 알림이 울릴 때 다음 회차를 그 시점의 전례 시기 문구로 예약 → 부활 삼종기도 전환 문제 없음 |
| 재부팅 후 재등록 | 필요 여부를 원문으로 재확인 못 함(미확인) → BOOT_COMPLETED 수신 시 재예약을 기본으로 넣고 실기기로 확인 |

- Alarmee 2.7.1을 쓸 경우 위 정확 알람·채널 요구를 만족하는지 구현 전에 확인한다(미확인).
- 기도 피크 시간대 참고: Hallow CEO 기준 오전 6:30~7:30. 로컬 알림이라 서버 부하는 없다.

### 5-2. 오디오 (P1)
- 기존 KMP 라이브러리는 백그라운드 재생을 보장하지 않는다 → **expect/actual로 구현**한다.
- Android: Media3 `MediaSessionService`(포그라운드 서비스). iOS: `AVAudioSession` `.playback` + 백그라운드 audio 모드 + `MPNowPlayingInfoCenter`.
- 짧은 효과음: SoundPool/Media3, AVAudioPlayer.
- "화면 꺼지면 중단"이 기존 앱의 핵심 불만이므로 처음부터 백그라운드 재생을 전제로 설계한다.
- 오디오 본문은 라이선스가 필요하다(05 문서에서 범위 문의).

### 5-3. 위젯 (P1)
| 플랫폼 | 설계 |
|---|---|
| Android (Glance 1.2.0) | 같은 프로세스 → 공유 Kotlin 코드(Room, DataStore)를 직접 호출. 자정 이후 WorkManager에서 `updateAll()` |
| iOS (WidgetKit) | SwiftUI 전용, 메모리 한도 30MB(초과 시 Jetsam), 갱신 예산 하루 40–70회. 앱이 **향후 30일치** 전례 데이터를 App Group JSON으로 미리 써 두고, 위젯은 자정 전환 타임라인으로 읽기만 한다. 쓴 뒤 `WidgetCenter.reloadAllTimelines()`(Swift). **Kotlin 프레임워크는 위젯에 링크하지 않는다**(메모리·크기 위험, widgetbridge README "링크하면 종료·심사 거부" 주장은 미확인) |

App Group JSON (제안, 값은 2026-09-28 예시)
```json
{
  "schemaVersion": 1,
  "generatedAt": "2026-09-28T03:00:00+09:00",
  "days": [
    {
      "date": "2026-09-28",
      "seasonLabel": "연중 시기",
      "dayLabel": "연중 제26주간 월요일",
      "celebration": null,
      "colorLabel": "녹색",
      "colorAccent": "Green",
      "themeAccent": "Green",
      "lectionary": { "sunday": "가해", "weekday": "2해" },
      "devotionMonth": "순교자 성월"
    }
  ]
}
```
- 담는 값: 전례일명·색·주기·성인·성월(리서치 ③ 권장 항목). 기도 기록·지향은 넣지 않는다.
- `colorLabel`·`colorAccent`는 그날의 전례색(이름·견본), `themeAccent`는 테마 accent다. 기념일에는 둘이 다를 수 있다(예: 2026-05-29 → `colorLabel` "홍색" · `colorAccent` Red · `themeAccent` Green, §7-5). 위젯의 색 견본은 `colorAccent`, 위젯 테마는 `themeAccent`를 쓴다(헤더 `colorAccent`와 같은 규칙, [03-design-system.md](03-design-system.md) §6-1).

### 5-4. 햅틱
- 기본은 `LocalHapticFeedback`(iOS에서 UIFeedbackGenerator로 연결, PR #1255, 2024-04).
- 묵주알 패턴(light / medium / success)은 expect/actual: Android `VibrationEffect`, iOS `UIImpactFeedbackGenerator`·Core Haptics.

### 5-5. 테마
- 전례 시기별 색 세트 + `animateColorAsState`.
- Material You 동적 색은 전례색과 충돌하므로 쓰지 않는다.
- 위젯은 GlanceTheme / SwiftUI에서 같은 토큰 값을 따로 쓴다.

### 5-6. TTS (P1, 라이선스 확인 후)
- Android `TextToSpeech`(Locale.KOREAN), iOS `AVSpeechSynthesizer`(ko-KR), 또는 TextToSpeechKt 3.0.0.
- CMP 1.12부터 VoiceOver가 LocaleList를 지원 → Text에 ko-KR 지정.
- 한국어 음성 품질 미확인. CBCK 본문을 TTS로 읽는 것이 승인 범위에 드는지 05 문서에서 문의한다.

### 5-7. 공식 앱·웹 연결 (F1)
- 매일미사·성경 버튼은 공식 앱 또는 공식 웹으로 연결한다. 본문은 앱에 담지 않는다.
- Android: 공식 앱 패키지(예: 매일미사 `pk.catholic.missa`, 가톨릭성경 `kr.or.catholic.bible`)가 설치돼 있으면 실행하고, 없으면 웹 또는 스토어로 연다. Android 11+ 패키지 가시성 선언(`<queries>`)이 필요하다(일반 지식 — 리서치 미수록, 구현 때 확인).
- iOS: 공식 앱의 URL 스킴은 미확인 → 웹(매일미사: https://missa.cbck.or.kr/) 또는 App Store 링크.
- 성경 웹 주소는 구현 때 공식 사이트로 확정한다.

---

## 6. 데이터와 프라이버시

### 6-1. 콘텐츠 스키마 (기도문 번들 JSON)
기도문은 앱에 번들한 JSON으로 제공한다(오프라인 우선). 필드 = id, 제목, 분류, 블록[지시문/선창/응답/본문], 출처, 저작권 표기.

```json
{
  "id": "placeholder-sample",
  "title": "자리표시 기도",
  "category": "sample",
  "locale": "ko-KR",
  "licenseStatus": "placeholder",
  "copyAllowed": false,
  "blocks": [
    { "type": "rubric",   "text": "자리표시 지시문입니다." },
    { "type": "versicle", "text": "자리표시 선창 문장입니다." },
    { "type": "response", "text": "자리표시 응답 문장입니다." },
    { "type": "body",     "text": "이 문장은 레이아웃을 확인하려고 직접 쓴 자리표시 본문입니다." }
  ],
  "source": null,
  "copyright": null
}
```
| 필드 | 규칙 |
|---|---|
| blocks.type | rubric(지시문) / versicle(선창) / response(응답) / body(본문) → [03-design-system.md](03-design-system.md) §4-2 스타일에 대응 |
| source | 승인받은 출처(예: 가톨릭 기도서 판차). 승인 전에는 null |
| copyright | CBCK가 지정하는 저작권 표기 문구. 승인 전에는 null |
| locale (추가 제안) | 다국어 확장 대비 |
| licenseStatus (추가 제안) | approved / pending / placeholder. **approved만 본문을 표시**하고, 나머지는 이름·순서만 보여 준다 |
| copyAllowed (추가 제안) | CBCK 승인 범위에 복사가 들어 있을 때만 true. 기본 false. `licenseStatus = approved`이면서 true일 때만 PrayerText가 "전체 복사" 버튼을 보인다([03-design-system.md](03-design-system.md) §6-2). 허락 여부는 [05-cbck-license-request.md](05-cbck-license-request.md) §9-4에서 문의 중이며, 그 전에는 복사·공유 기능이 없다(05 §4) |

- 본문은 승인 후 탑재한다. 그 전에는 이름과 순서(기도 id 목록)만 번들한다.
- 묵주기도·54일기도 순서도 같은 방식(기도 id + 반복 횟수 목록)으로 표현하고, 순서 자체는 지도 신부 감수 후 고정한다.

### 6-2. 로컬 저장과 기도일
| 데이터 | 저장소 |
|---|---|
| 기도 기록, 54일·9일기도 진행, 묵주 진행 위치 | Room (기능 구현 때) |
| 설정(배율·테마·서체·알림·기도일 경계) | DataStore Preferences |

**기도일(prayer day) 규칙**
- 경계 시각 기본 03:00(설정 가능).
- 계산: 기기 시간대 기준 현지 날짜·시각을 구하고, 시각이 경계보다 이르면 전날, 아니면 그날. (Instant에서 3시간을 빼는 방식이 아니라 현지 시각 비교로 한다.)
- 예: 02:59 → 전날 기도일, 03:00 → 그날 기도일.
- 순수 함수로 commonMain에 두고 단위 테스트한다(자정 전후 기록 오류 방지).
- 전례일 표시(달력 날짜)와 기도 기록(기도일)은 서로 다른 기준이다. 00:00–02:59 표시 방식은 F1에서 정한다.

### 6-3. 프라이버시
- 종교 정보는 개인정보보호법 제23조 '사상·신념' 민감정보로 보는 해석이 일반적이다(법률 검토 필요).
- 원칙: 로컬 우선 저장, 계정 없이 시작, 분석은 익명·동의 기반, 지향(청원 내용)은 서버로 보내지 않는다, 광고·추적 SDK 없음.

| 데이터 | 저장 위치 | 서버 전송 | 비고 |
|---|---|---|---|
| 기도 기록·54일 진행 | 기기 | 안 함 | 백업·복원은 P1(파일) |
| 지향 메모 | 기기 | 안 함 | 분석 이벤트에도 넣지 않음 |
| 세례명·영명축일 | 기기 | 안 함 | 종교 정보 |
| 설정 | 기기 | 안 함 | |
| "지금 쓰는 앱" 응답 | 기기 | 분석 동의 시 익명 이벤트 | H5 |
| 분석 이벤트 | — | 동의 시에만, 익명 | 광고 ID·기기 고유 식별자 없음 |
| 영적 예물(제목·대상·항목·합계·닉네임 선택) | Supabase 서울 리전 | 함 | 익명 인증, RLS, 연락처 없음, 마감 후 보관 기간이 지나면 자동 삭제. **서버에 남는 유일한 종교 관련 데이터** → 동의 흐름·처리방침 법률 검토 대상 |
| 앱 안 피드백 | 서버(도구 미정) | 사용자가 보낼 때 | 연락처 없음 |

- 스토어 개인정보 표기(Apple 개인정보 라벨, Play 데이터 보안)는 위 표와 일치시킨다.

---

## 7. 전례력 엔진 명세 (core:liturgy)

### 7-1. 원칙과 범위
- 한국 전례력을 담은 라이브러리나 API가 없다 → **순수 Kotlin(commonMain) + kotlinx-datetime으로 직접 구현**한다.
- romcal·LitCal은 보편 전례력 테스트 대조용으로만 참고한다.

| 참고 구현체 | 라이선스 | 메모 |
|---|---|---|
| romcal | MIT, TS, 3.0.0-dev.140 | 국가 전례력 약 60개, 한국 없음·ko 로케일 없음 |
| LitCal API | Apache-2.0, PHP, v5.7(2025-12-16) | VA/CA/IT/NL/US + dev HR |
| calendarium-romanum | LGPL-3/MIT, Ruby | |
| paranSaeu/LiturgicalCalendar | 라이선스 없음 | Kotlin 한국어 취미 프로젝트 — **재사용 불가, 참고만** |
| Java/Kotlin 라이브러리 | — | 유지보수 중인 것 없음 |

| 구분 | 범위 |
|---|---|
| **골격 (이번 작업)** | ① 부활절(Meeus/Jones/Butcher) ② 이동 축일: 재의 수요일(E−46), 성지 주일(E−7), 성령 강림(E+49), 한국은 공현·승천·성체 성혈을 주일로 ③ 시기 판정: 대림·성탄·연중·사순·파스카 성삼일·부활 ④ 전례색: 시기 색 + 성지 주일·성금요일·성령 강림은 홍색 |
| **다음 단계 (P0 F1 구현 전에 완료)** | 연중 주간 번호, 주일 독서 주기(가·나·다해)와 평일 1·2해, 성인력 + CBCK 13단계 우선순위·이동 규칙, 성월, 한국 고유 전례일(9/20, 12/8, 5/29, 설·한가위) |

### 7-2. 부활절 (Meeus/Jones/Butcher)
리서치 ③ 원문 그대로(정수 나눗셈). 2026년 적용 시 4/5, CBCK 발표와 일치.
```
a=Y%19; b=Y/100; c=Y%100; d=b/4; e=b%4; f=(b+8)/25; g=(b-f+1)/3
h=(19a+b-d-g+15)%30; i=c/4; k=c%4; l=(32+2e+2i-h-k)%7; m=(a+11h+22l)/451
month=(h+l-7m+114)/31; day=(h+l-7m+114)%31+1
```

### 7-3. 이동 축일 (E = 부활절)
| 축일 | 계산 | 한국 | 2026 |
|---|---|---|---|
| 재의 수요일 | E−46 | | 2/18 |
| 주님 수난 성지 주일 | E−7 | | 3/29 |
| 성금요일 | E−2 | | 4/3 |
| 부활 대축일 | E | | 4/5 |
| 주님 승천 | E+42 | **주일로 옮김** (보편 전례력의 목요일 E+39 대신 — E+39는 도출/일반 지식, 감수 대상) | 5/17 |
| 성령 강림 | E+49 | | 5/24 |
| 삼위일체 | E+56 | | 5/31 |
| 성체 성혈 | E+63 | **주일로 옮김** | 6/7 |
| 예수 성심 | E+68 | | 6/12 |
| 주님 공현 | 1/2–8 사이 주일 | **주일로 옮김** | 1/4 |
| 주님 세례 | 공현 다음 주일. 공현이 1/7이나 1/8이면 그다음 월요일 | | 1/11 |
| 그리스도왕 | 대림 제1주일 −7일 | | 11/22 |
| 대림 제1주일 | 11/27–12/3 사이 주일(11/30에 가장 가까운 주일) | | 11/29 |
| 성가정 | 성탄 팔일 축제 안의 주일 | | 12/27 |

- 2026년 값은 모두 CBCK와 일치(리서치 ③).
- 성탄이 주일이라 팔일 축제 안에 주일이 없는 해의 성가정 처리는 리서치에 없다 → 다음 단계에서 CBCK 규정 확인(미확인).

### 7-4. 시기 경계와 판정 (v0)
| 시기 | 시작 | 끝 | 기본 색 |
|---|---|---|---|
| 대림 | 대림 제1주일 | 12/24 | 자색 |
| 성탄 | 12/25 | 주님 세례 (다음 해 1월) | 백색 |
| 연중 (전반) | 주님 세례 다음 날 | 재의 수요일 전날 | 녹색 |
| 사순 | 재의 수요일 | 성주간 수요일 | 자색 |
| 파스카 성삼일 | 성목요일 | 성토요일 | 날짜별(아래) |
| 부활 | 부활 대축일 | 성령 강림 대축일 | 백색 |
| 연중 (후반) | 성령 강림 다음 날 | 대림 제1주일 전날 | 녹색 |

```
season(d):
  E = easter(d.year); adv1 = advent1(d.year); bap = baptism(d.year)
  d <= bap            -> CHRISTMAS   // 1/1 ~ 주님 세례
  d <  E-46           -> ORDINARY
  d <  E-3            -> LENT
  d <  E              -> TRIDUUM     // 성목·성금·성토 (날짜 단위)
  d <= E+49           -> EASTER
  d <  adv1           -> ORDINARY
  d <  12/25          -> ADVENT
  else                -> CHRISTMAS
```
- **날짜 단위 단순화**: 실제 성삼일은 성목요일 저녁 주님 만찬 미사부터 부활 주일 저녁기도까지다(일반 지식 — 리서치 미수록, 감수 대상). 엔진은 날짜 단위로 판정하므로 성목요일~성토요일을 성삼일로, 부활 주일을 부활 시기 첫날로 둔다(감수 대상).

### 7-5. 전례색 (골격)
| 날 | 색 |
|---|---|
| 시기 기본 | 대림·사순 자 / 성탄·부활 백 / 연중 녹 |
| 주님 수난 성지 주일 (E−7) | 홍 |
| 성금요일 (E−2) | 홍 |
| 성령 강림 (E+49) | 홍 |
| 성목요일 (E−3) | 백 (주님 만찬 미사 기준 — 도출/일반 지식, 감수 대상. CBCK 표기 대조 필요) |
| 성토요일 (E−1) | 낮에는 미사 없음(일반 지식 — 리서치 미수록, 감수 대상) → 표기 값 미확인. 골격 임시값 **자**(낮 미사 없음·부활 성야는 날짜 단위로 부활 주일에 포함, §7-4) — CBCK 2026 매일미사 대조·감수 대상 |
| 대림 제3주일·사순 제4주일 | **자** (장미색은 선택, 엔진 기본값 아님) |

- GIRM 346: 백·홍·녹·자 기본. 장미색은 대림 제3주일·사순 제4주일 선택(2026 매일미사는 사순 제4주일 [자]). 흑색은 위령 미사 가능, 금색은 장엄한 날 대체. 한국 장례 미사 색 특칙 미확인.
- 다음 단계에서 전례일(대축일·축일·기념일)의 고유 색이 붙는다. 이때 **그날의 전례색(헤더)과 테마 accent를 나눈다**([03-design-system.md](03-design-system.md) §3-3).

  | 값 | 정하는 곳 | 규칙 |
  |---|---|---|
  | `LiturgicalDay.color` — 그날의 전례색 | core:liturgy | 그날 거행하는 전례의 색. 기념일이면 기념일 색. 헤더에 색 이름(텍스트)과 견본으로 표시 |
  | `LiturgicalDay.seasonColor` — 시기 색 (다음 단계 필드) | core:liturgy | 위 표 '시기 기본' 행의 색(성삼일은 시기 기본 색이 없어 `color`와 같게 둔다). 기념일에 테마가 쓰는 값 |
  | 테마 accent | shared | 사용자가 고정한 색 > 대축일·축일(그리고 성삼일·성지 주일처럼 그보다 높은 등급의 날)의 `color` > `seasonColor`. **기념일·선택 기념일은 테마를 바꾸지 않는다** |

  | 날짜 | `color` (헤더) | 테마 accent |
  |---|---|---|
  | 2026-09-20 한국 순교자 대축일 | 홍 | Red |
  | 2026-05-29 복자 윤지충 바오로와 동료 순교자 기념일 (연중) | 홍 | **Green** |
  | 2026-03-29 주님 수난 성지 주일 | 홍 | Red (골격 규칙과 같음) |
- 골격 엔진은 기념일을 출력하지 않으므로, 골격에서는 테마 accent가 `color`를 매핑한 값과 같다.

### 7-6. 연중 주간 번호 (다음 단계)
리서치 ③ 공식(정수 나눗셈). 2026-05-28 = 제8주간으로 CBCK와 일치. 33주만 있는 해 자동 처리.
```
전반부 (주님 세례 ~ 재의 수요일 전날):
  B' = 주님 세례 당일(주일인 경우) 또는 그 이전 주일
  week = (d − B') / 7 + 1
후반부 (성령 강림 다음 날 ~ 대림 제1주일 전날):
  S = d 당일 또는 그 이전 주일
  week = 35 − (대림 제1주일 − S) / 7
```
- 2026은 전반부가 제6주간(2/17)에서 끝나고 성령 강림 다음 날(5/25)이 제8주간이다 — 제7주간 생략(공식에서 도출, CBCK 대조 필요). 리서치 표기: 2026 연중 시기 34주간.
- 그리스도왕 대축일 = 연중 제34주일.

### 7-7. 독서 주기 (다음 단계)
| 구분 | 공식 | 2026 |
|---|---|---|
| 전례년 Y | 대림 제1주일부터 시작하는 해 = 대림 이후 해의 연도 | 2025-11-30 ~ 2026-11-28 = 전례년 2026 |
| 주일 | Y % 3: 1 = 가해, 2 = 나해, 0 = 다해 | 가해 (CBCK 일치) |
| 평일(연중) | 홀수해 1해, 짝수해 2해 | 짝수해 = 2해 (CBCK 일치) |

- 도출: 2026-11-29(대림 제1주일)부터는 전례년 2027 → 나해·1해(CBCK 대조 필요).

### 7-8. 우선순위와 이동 (다음 단계)
- 기준: CBCK '전례력의 이해' **13개 등급 순위표**.
- 이동 예: 2024 주님 탄생 예고 → 4/8, 원죄 없이 잉태되신 동정 마리아 대축일 → 12/9.
- 한국 규칙 예: 9/20 한국 순교자 대축일은 연중 주일과 겹쳐도 대축일로 거행(2026). 12/8은 대림 주일과 겹치면 다음 날.

### 7-9. 한국 전례력 사실 (CBCK 매일미사 기준)
| 날짜 | 전례일 | 등급/비고 |
|---|---|---|
| 9/20 | [홍] 성 김대건 안드레아 사제와 성 정하상 바오로와 동료 순교자들 | 대축일. 2026년은 주일인데도 대축일로 거행 |
| 7/5 | [홍] 한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 | **현재 대축일 아님.** 2019 추계 총회 결정으로 "과거 대축일이었던 7월 5일에 신심 미사를 성대하게". 2026 표기도 "신심 미사" |
| 5/29 | [홍] 복자 윤지충 바오로와 동료 순교자들 | 한국 고유 기념일(2014 시복). 2026은 성 바오로 6세 교황과 함께 표기. gcatholic 6/1 표기는 CBCK와 불일치 → CBCK 따름 |
| 12/8 | 한국 교회의 수호자, 원죄 없이 잉태되신 복되신 동정 마리아 | 대축일. 대림 주일과 겹치면 다음 날(예: 2024 12/9) |
| 음력 1/1 | [백] 설 | 2026-02-17, 기원 미사 선택 |
| 음력 8/15 | [백] 한가위 | 2026-09-25, 수확 감사 미사 선택 |

- 의무 축일: 모든 주일, 성탄(12/25), 천주의 성모 마리아(1/1), 성모 승천(8/15). 공현·승천·성체 성혈은 주일로.
- 성령 강림 후 목요일 '영원한 대사제 축일'은 한국 전례력에 없음(2026-05-28은 연중 제8주간 목요일).
- 특별 주일(용어집): 해외 원조 1월 마지막 주일, 성소 부활 제4주일, 홍보 주님 승천, 생명 5월 첫째 주일, 청소년 5월 마지막 주일, 교황 성 베드로·바오로 근처 주일, 농민 7월 셋째 주일, 조부모와 노인 7월 넷째 주일, 전교 10월 마지막 주일 전 주일, 평신도 연중 제32주일, 인권 대림 제2주일, 자선 대림 제3주일.
- 군인 주일은 용어집 "10월 첫 주일"이지만 2026 매일미사는 10/11(한가위 연휴 회피). **용어집이 최신이 아니므로 연도별 CBCK 발표를 정답으로 한다.**

### 7-10. 성월
| 월 | 성월 |
|---|---|
| 3월 | 성 요셉 |
| 5월 | 성모 |
| 6월 | 예수 성심 |
| 9월 | 순교자 |
| 10월 | 묵주 기도(전교의 달) |
| 11월 | 위령 (11/1~8 전대사) |
- 성월은 색이 아니라 문구·추천 기도로만 반영한다([03-design-system.md](03-design-system.md) §3-4).

### 7-11. 음력 명절
- 설(음력 1/1), 한가위(음력 8/15).
- 결정: **미리 계산한 표를 번들**한다. 표는 한국천문연구원 음양력 API(data.go.kr 15012679)로 개발 시점에 만들고, 앱은 런타임에 API를 호출하지 않는다. 번들 범위는 구현 때 정한다.

### 7-12. 공개 API (골격 구현에서 확정)
```kotlin
// core:liturgy — commonMain, UI 의존 없음
enum class LiturgicalSeason { ADVENT, CHRISTMAS, ORDINARY, LENT, TRIDUUM, EASTER }
enum class LiturgicalColor { GREEN, VIOLET, ROSE, WHITE, RED }

data class LiturgicalDay(
    val date: LocalDate,
    val season: LiturgicalSeason,
    val color: LiturgicalColor,   // 그날의 전례색(헤더 표시용). 테마 accent는 shared가 정한다(§7-5)
    // 다음 단계(color 뒤에 기본값과 함께 덧붙임): seasonColor, rank, celebration, week, sundayCycle, weekdayCycle, devotionMonth
)

object LiturgicalCalendar {
    val supportedYears: IntRange // 1583..4099 — 1583 = 첫 그레고리력 완전 연도, 4099 = 보수적 상한(계산식 한계 아님)

    fun easter(year: Int): LocalDate

    // 이동 축일 날짜(§7-3, 한국 규칙 반영) — §8-1 날짜 픽스처를 이 함수들로 검증
    fun epiphany(year: Int): LocalDate      // 1/2–8 사이 주일
    fun baptism(year: Int): LocalDate       // 주님 세례
    fun ashWednesday(year: Int): LocalDate  // E−46
    fun palmSunday(year: Int): LocalDate    // E−7
    fun goodFriday(year: Int): LocalDate    // E−2
    fun ascension(year: Int): LocalDate     // E+42 (주일)
    fun pentecost(year: Int): LocalDate     // E+49
    fun corpusChristi(year: Int): LocalDate // E+63 (한국은 주일)
    fun advent1(year: Int): LocalDate       // 대림 제1주일

    fun dayOf(date: LocalDate): LiturgicalDay
}

// shared — 테마 accent 결정(03 §3-3). 골격: pinned ?: day.color 매핑
// (core:liturgy API 아님. shared/ThemeAccent.kt에 구현 — feat/skeleton-integration. 매핑은 fun LiturgicalColor.toOratioAccent(): OratioAccent, WHITE → Gold)
fun themeAccent(day: LiturgicalDay, pinned: OratioAccent? = null): OratioAccent
```
- 시각·시간대는 받지 않는다(날짜만). 기도일 변환은 호출하는 쪽(§6-2)의 책임이다.
- `LiturgicalCalendar`의 모든 함수와 `dayOf(date)`는 `supportedYears` 밖의 연도(`dayOf`는 `date.year`)에 `IllegalArgumentException`을 던진다. 범위를 넓히는 것은 API 변경이므로 테스트도 함께 고친다.
- `LiturgicalDay` 확장 규칙: 다음 단계 필드는 `color` 뒤에 **기본값과 함께 덧붙인다**. 기존 필드 순서를 바꾸거나 기본값 없는 필드를 넣지 않으므로, 지금의 생성자 호출과 필드 읽기는 그대로 컴파일된다.
- `ROSE`는 열거형에 두되 골격 엔진은 출력하지 않는다.
- 골격의 `dayOf()`는 축일 이름(celebration)을 내지 않는다. 그래서 §8-1의 이름 붙은 날짜(공현·세례·재의 수요일·성지 주일·성금요일·승천·성령 강림·성체 성혈·대림 제1주일)는 위 날짜 함수로, 시기·색은 `dayOf()`로 검증한다. `advent1`·`baptism`은 §7-4 시기 판정에도 쓴다.

---

## 8. 테스트 케이스

### 8-1. 골격 픽스처 (`./gradlew :core:liturgy:allTests`)
**부활절**
| 연도 | 기대값 | 근거 |
|---|---|---|
| 2024 | 03-31 | plan |
| 2025 | 04-20 | plan |
| 2026 | 04-05 | CBCK 일치 |
| 2027 | 03-28 | plan |
| 가장 이른 날짜 | 03-22 (예: 1818, 2285) | 알고리즘 범위 검증(도출) |
| 가장 늦은 날짜 | 04-25 (예: 1943, 2038) | 알고리즘 범위 검증(도출) |

**2026 CBCK 발표값** — '기대' 열의 날짜는 §7-12의 날짜 함수로, '시기'·'색' 열은 `dayOf()`로 검증한다.
| 날짜 | 기대 | 시기 | 색 |
|---|---|---|---|
| 2026-01-04 | 주님 공현 | 성탄 | 백 |
| 2026-01-11 | 주님 세례 | 성탄 | 백 |
| 2026-02-18 | 재의 수요일 | 사순 | 자 |
| 2026-03-29 | 주님 수난 성지 주일 | 사순 | **홍** |
| 2026-04-03 | 성금요일 | 성삼일 | **홍** |
| 2026-04-05 | 부활 대축일 | 부활 | 백 |
| 2026-05-17 | 주님 승천(주일) | 부활 | 백 |
| 2026-05-24 | 성령 강림 | 부활 | **홍** |
| 2026-06-07 | 성체 성혈 대축일(주일) | 연중 | — (골격은 축일 고유 색을 내지 않으므로 검증하지 않는다. 색은 다음 단계 §8-2) |
| 2026-11-29 | 대림 제1주일 | 대림 | 자 |

**2027**
| 날짜 | 기대 |
|---|---|
| 2027-02-10 | 재의 수요일 |
| 2027-11-28 | 대림 제1주일 |

**시기 판정**
| 날짜 | 기대 |
|---|---|
| 2026-09-28 | 연중 시기, 녹색 |
| 2026-12-13 (대림 제3주일) | 대림, **자색** (장미색 아님) |

### 8-2. 다음 단계 — 한국 고유 전례일·주간·주기
| 날짜 | 기대 | 확인 포인트 |
|---|---|---|
| 2026-09-20 | 한국 순교자 대축일 [홍] | 주일이어도 대축일 |
| 2026-07-05 | 신심 미사 [홍], 대축일 **아님** | 2019 결정 반영 |
| 2026-05-29 | 복자 윤지충 바오로와 동료 순교자 기념일 [홍] | 성 바오로 6세 교황과 함께 표기, gcatholic 6/1 아님. `color` 홍, 테마 accent는 시기 색 Green 유지(§7-5) |
| 2026-12-08 | 한국 교회의 수호자 대축일 | 화요일 → 이동 없음 |
| 2024-12-08 → 2024-12-09 | 대축일 다음 날로 이동 | 12/8이 대림 제2주일 |
| 2026-02-17 | 설 [백] | 음력 표 |
| 2026-09-25 | 한가위 [백] | 음력 표 |
| 2026-05-28 | 연중 제8주간 목요일 | 영원한 대사제 축일 없음 |
| 2026-05-31 | 삼위일체 대축일 | E+56 |
| 2026-06-07 | 성체 성혈 대축일(주일) | E+63 |
| 2026-06-12 | 예수 성심 대축일 | E+68 |
| 2026-11-22 | 그리스도왕 대축일 | 대림1 −7 |
| 2026-12-27 | 성가정 축일 | 팔일 축제 안 주일 |
| 2026-10-11 | 군인 주일 | 용어집과 다름 → 연도별 데이터 |
| 2026 주일 | 가해 / 평일 2해 | 독서 주기 |
| 2024 주님 탄생 예고 | 04-08로 이동 | 우선순위 |

2026 이동 축일 전체(CBCK 일치): 공현 1/4, 세례 1/11, 재의 수요일 2/18, 성지 주일 3/29, 부활 4/5, 승천 5/17, 성령 강림 5/24, 삼위일체 5/31, 성체 성혈 6/7, 예수 성심 6/12, 그리스도왕 11/22, 대림 제1주일 11/29, 성가정 12/27.

### 8-3. 공식에서 도출한 경계 케이스 (CBCK 대조 후 확정)
| 케이스 | 기대(도출) |
|---|---|
| 2024 공현 1/7 → 주님 세례 | 2024-01-08(월) |
| 2030-12-08(주일, 대림 제2주일) | 12/9로 이동 |
| 2026-09-28 주간 | 연중 제26주간 월요일 |
| 2026 연중 전반부 마지막 | 2026-02-17 = 제6주간 |
| 2026-05-25 | 연중 제8주간(제7주간 생략) |
| 2026-11-29 독서 주기 | 나해 · 1해 |

### 8-4. 정답 데이터 원칙
- 연도별 CBCK 발표(매일미사 일자별 페이지)를 **사람이 대조**해 테스트 케이스로 고정한다.
- CBCK 정책상 **스크래핑·자동 수집·AI 학습은 하지 않는다**("자동화 도구(AI 학습, 로봇, 매크로, 스파이더, 스크래퍼 등)" 불허).
- 각 케이스에 출처(CBCK 페이지 URL)와 대조한 날짜를 주석으로 남긴다.
  - 주석 형식(`core/liturgy` 테스트): `// <축일> — https://missa.cbck.or.kr/DailyMissa/yyyymmdd, not yet compared`. 사람이 그 페이지를 대조하면 `not yet compared`를 `compared YYYY-MM-DD`(대조한 날)로 바꾼다.
  - 현황(2026-10-03): 2026 CBCK 픽스처는 모두 `not yet compared`다. 리서치 ③이 CBCK 발표와 일치한다고 보고했을 뿐, 사람이 매일미사 일자별 페이지와 대조한 케이스는 아직 없다.
- 보편 전례력은 romcal·LitCal을 테스트 오라클로 쓰되, 한국 고유 규칙(공현·승천·성체 성혈 주일 이동, 9/20, 12/8, 7/5, 5/29, 설·한가위)은 CBCK만 정답으로 한다.
- 용어집이 최신이 아니므로 특별 주일 등은 연도별 발표를 우선한다.
- 지도 신부 감수 결과(시기 경계 단순화, 성토요일 색, 4일 주기 순서 등)는 확정되면 테스트에 반영한다.

---

## 9. 기도 구조 데이터

### 9-1. 묵주기도 요일별 신비 (Rosarium Virginis Mariae 38항, 권장)
| 요일 | 신비 |
|---|---|
| 월·토 | 환희 |
| 화·금 | 고통 |
| 수·주일 | 영광 |
| 목 | 빛 |
- 사용자가 다른 신비를 고를 수 있다. 신비 제목(20개)은 CBCK 승인 대상으로 보고 승인 전에는 신비 이름(환희·빛·고통·영광)만 표시한다.

### 9-2. 54일 기도 구조
| 항목 | 내용 |
|---|---|
| 하루 | 묵주기도 5단 |
| 구간 | 27일 청원 + 27일 감사 |
| 기원 | 1884 나폴리 포르투나 아그렐리 |
| 원형 신비 주기 | 환희 → 고통 → 영광 3일 주기 (27 = 3×9) |
| 4일 주기 | 빛의 신비를 넣은 4일 주기가 국내 통용되나 공식 규정 없음(미확인) → 설정 옵션 |
| 묵상문 | 「묵주기도로 드리는 9일기도」(아베마리아 출판사) 등 제3자 권리 → 싣지 않는다 |

계산 (F3)
```
dayDate(n)  = startDate + (n − 1)일          // n = 1..54
phase(n)    = n ≤ 27 ? 청원 : 감사
mystery(n)  = cycle[(n − 1) % cycle.size]   // cycle = [환희, 고통, 영광] 기본
```
- 4일 주기에서는 27이 4로 나누어떨어지지 않아 28일차(감사 시작)가 주기 중간에 온다 → 이어 갈지 감사 구간에서 다시 시작할지 감수로 정한다.
- 9일기도는 n = 1..9.

### 9-3. 레지오 마리애 뗏세라 순서 (P1 레지오 모드)
Concilium 영문판 기준 구조, 한국어는 통용 명칭. **한국어판 권리자 미확인 → 기도문 문구(첫 구절 포함)는 싣지 않고 이름만 쓴다.**

| 부분 | 순서 |
|---|---|
| ① 시작 기도 | 성호경 → 성령 송가 → 계응 → 기도 → 시작 계응(시편 51,17 — 일반 지식, 감수 대상) → 영광송 → 묵주 기도 5단 + 성모 찬송 → 계응과 기도 → 호칭(예수 성심, 성모 성심, 성 요셉, 성 요한 사도, 성 루도비코 마리아 몽포르) → 성호경 |
| ② 까떼나 (주회 중간) | 후렴(아가 6,10 — 일반 지식, 감수 대상) → 마니피캇 → 영광송 → 후렴 → 원죄 없으신 잉태 계응 → 중개자 기도 |
| ③ 마침 기도 | 성호경 → 성모님의 보호를 청하는 기도(Sub tuum praesidium — 라틴어 명칭은 일반 지식, 리서치 미수록, 감수 대상) → 호칭(모든 은총의 중재자 또는 쁘레시디움 명칭, 세 대천사, 천사들, 세례자 요한, 베드로·바오로) → 레지오 기도 → 떠난 단원을 위한 기도 → 성호경 |

---

## 10. CMP iOS 함정과 대응 (2025–2026)
| 영역 | 내용 | 대응 |
|---|---|---|
| 한글 줄바꿈 | CMP-10864(2026-09-27 등록, 미해결): iOS에서 한글이 음절 단위로 줄바꿈. SkParagraph가 locale을 받지 않고 Android 외 플랫폼에는 WordBreak 옵션 없음. UIKit에는 hangulWordPriority(iOS 14+) | U+2060 삽입 유틸 스파이크(03 §4-4). 실패 시 UIKitView 네이티브 텍스트(스크롤 interop CMP-10398) |
| 한글 IME | CMP-7667/7670 자모 분리(1.8.0 수정), CMP-10455 marked text 중 Dialog/BottomSheet 크래시(2026-07 수정), CMP-10746 iOS 26.6 입력 세션 재시작(2026-09 수정, 포함 버전 미확인) | 실기기 BottomSheet/Dialog 한글 입력 회귀 테스트, `usingNativeTextInput(true)`(실험적) 검토 |
| CJK 선택 | CMP-10584 길게 누르면 1글자만 선택, CMP-10706(미해결) | CBCK 허락 전에는 기도문 복사·텍스트 선택을 제공하지 않는다(05 §4·§9-4). 허락되면 선택 대신 "전체 복사" 버튼(`licenseStatus = approved` + `copyAllowed`, §6-1) |
| 폰트 | CMP-8542 iOS FontFamily.Default에서 W500/W300 무시(미해결), CMP-10193 iOS '볼드체 텍스트' CJK 미적용(1.13.0-alpha01 수정), CMP-10337 localeList가 CJK 글리프 선택 미반영(미해결) | 한글 폰트 번들, 필요한 굵기 포함 |
| VoiceOver | CMP-9333 다이얼로그 후 포커스 점프, CMP-10207 TextField 미낭독, CMP-10735 LazyList 과다 안내, CMP-10834 토글 off 미안내, CMP-9822 TabRow semantics 누락(모두 미해결) | VoiceOver 수동 QA 필수(03 §7-2) |
| Dynamic Type | 1.5.0부터 fontScale 지원, 1.13.0-alpha01 개선(#3306) | 최대 글자 크기 레이아웃 검증 |
| 스크롤 | CMP-8152 iOS FPS drop(미해결) | 구형 기기 프로파일링 |
| 바이너리 크기 | Skia 번들. 2023 보고 70→86MB(#3632), 2024 보고 빈 CMP 앱 50.8MB vs 비-CMP 1.7MB(#4855), 최신 미확인 | 실제 다운로드 크기 측정 |
| 빌드 | AGP 9.4 호환표 밖, Material3 alpha만, multiplatform-settings 장기 무릴리스, 2027-04 Xcode 27 필수 | 버전 고정, 업그레이드 계획 |

---

## 11. 골격 검증
| 항목 | 방법 | 기준 |
|---|---|---|
| 단위 테스트 | `./gradlew :core:liturgy:allTests :core:designsystem:allTests :shared:allTests` | §8-1 픽스처, 대비 4.5:1, 줄바꿈 유틸 모두 통과 |
| Android 빌드·실행 | `./gradlew :androidApp:assembleDebug` → `Pixel_3a_API_33_arm64-v8a`에 설치·실행 → `adb exec-out screencap` | 카탈로그가 뜨고 스크린샷 확보 |
| iOS 빌드·실행 | `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -destination 'platform=iOS Simulator,name=iPhone 16,OS=18.5' build` (OS를 빼면 `OS:latest`로 해석되어, iPhone 16이 18.5 런타임에만 있는 개발 머신에서는 실패. `generic/platform=iOS Simulator`도 가능) → `xcrun simctl install/launch` → `xcrun simctl io booted screenshot` | 카탈로그가 뜨고 스크린샷 확보. Xcode 26.6 + Kotlin 2.4.20 조합의 경고는 기록 |
| 한글 줄바꿈 (핵심) | iOS·Android에서 보정 전/후를 배율 100%·200%로 비교 | 보정 후 어절 단위로 줄바꿈, 200%에서도 넘침 없음 |
| 폰트 | 명조·고딕 굵기별 렌더링 | iOS에서도 굵기 차이가 보임(CMP-8542 회피 확인) |
| 테마 | 전례색 5종 × 라이트/다크 | 모든 조합이 토큰대로 전환되고 텍스트 라벨이 함께 표시됨 |
| 접근성 | iOS Accessibility Inspector, Android TalkBack | 색 견본의 라벨이 읽히고 포커스 순서가 정상 |
| 앱 크기 | debug APK, iOS .app 크기 | 수치를 기록해 폰트 서브셋 필요 여부를 판단(빈 CMP 앱 약 50MB라는 보고가 있음) |

완료 기준: 표를 모두 통과하고, 두 플랫폼 스크린샷을 사용자에게 보여 확인받는다.

---

## 12. 패키지명
| 항목 | 값 |
|---|---|
| Android applicationId | `io.github.sooppark.oratio` |
| iOS bundle id | `io.github.sooppark.oratio` |
| Kotlin 루트 패키지 | `io.github.sooppark.oratio` |
| 모듈 namespace | 앱 모듈과 달라야 한다(AGP 9 KMP 라이브러리 제약). 권장: `io.github.sooppark.oratio.shared`, `.designsystem`, `.liturgy` |
| App Group (P1 위젯) | 권장: `group.io.github.sooppark.oratio` |

---

## 13. 참고 출처 (리서치 ③)
툴체인
- https://kotlinlang.org/docs/releases.html
- https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html
- https://github.com/JetBrains/compose-multiplatform/releases
- https://kotlinlang.org/docs/multiplatform/whats-new-compose-112.html
- https://kotlinlang.org/docs/multiplatform/whats-new-compose-111.html
- https://kotlinlang.org/docs/multiplatform/whats-new-compose-110.html
- https://kotlinlang.org/docs/multiplatform/whats-new-compose-190.html
- https://developer.android.com/build/releases/agp-9-0-0-release-notes
- https://developer.android.com/build/releases/gradle-plugin
- https://kotlinlang.org/docs/multiplatform/multiplatform-project-agp-9-migration.html
- https://blog.jetbrains.com/kotlin/2026/05/new-kmp-default-structure/
- https://developer.apple.com/news/upcoming-requirements/
- https://developer.apple.com/news/?id=k1mtkt1k
- https://support.google.com/googleplay/android-developer/answer/11926878

라이브러리
- https://kotlinlang.org/docs/multiplatform/compose-navigation-3.html
- https://developer.android.com/jetpack/androidx/releases/navigation3
- https://developer.android.com/jetpack/androidx/releases/room
- https://developer.android.com/kotlin/multiplatform/datastore
- https://developer.android.com/jetpack/androidx/releases/glance
- https://github.com/InsertKoinIO/koin/releases
- https://github.com/ZacSweers/metro/releases
- https://github.com/Tweener/alarmee
- https://github.com/mirzemehdi/KMPNotifier
- https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-usage.html

플랫폼
- https://developer.android.com/about/versions/14/changes/schedule-exact-alarms
- https://developer.android.com/training/notify-user/channels
- https://developer.apple.com/forums/thread/811171
- https://developer.apple.com/documentation/widgetkit/keeping-a-widget-up-to-date
- https://developer.apple.com/documentation/AlarmKit
- https://github.com/vaazh-studios/widgetbridge

CMP 함정
- https://youtrack.jetbrains.com/issue/CMP-10864
- https://youtrack.jetbrains.com/issue/CMP-7670
- https://youtrack.jetbrains.com/issue/CMP-8542
- https://kotlinlang.org/docs/multiplatform/compose-ios-accessibility.html
- https://github.com/JetBrains/compose-multiplatform/issues/3632

전례력
- https://www.liturgyoffice.org.uk/Calendar/Info/GNLY.pdf
- https://missa.cbck.or.kr/LiturgyInfo
- https://missa.cbck.or.kr/Liturgy/2026
- https://missa.cbck.or.kr/DailyMissa/20260920
- https://missa.cbck.or.kr/DailyMissa/20260705
- https://missa.cbck.or.kr/DailyMissa/20260529
- https://missa.cbck.or.kr/DailyMissa/20261011
- https://cbck.or.kr/Glossary/Supplement/1
- https://github.com/romcal/romcal
- https://github.com/Liturgical-Calendar/LiturgicalCalendarAPI
- https://www.data.go.kr/data/15012679/openapi.do
- https://legionofmary.ie/images/uploads/files/Legion_of_Mary_Tessera_EN.pdf
- https://www.catholictimes.org/article/20240929500019
