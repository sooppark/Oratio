# 번들 아이콘 — 출처·라이선스·변환

> `core:designsystem`이 번들하는 아이콘 8종의 출처와 변환 기록. 기준: docs/03 §6. 작성일 2026-10-03.

## 1. 출처와 라이선스
- **Material Symbols** (Outlined, weight 400, grade 0, optical size 24, fill 0) — Google
- 저장소: https://github.com/google/material-design-icons (`master` 커밋 `737e3324305806514d7909874fa1818ae1808232`, 2026-10-02)
  - 파일: `symbols/android/{이름}/materialsymbolsoutlined/{이름}_24px.xml`
- 라이선스: **Apache License 2.0** — 원문을 `src/commonMain/composeResources/files/licenses/MaterialSymbols-Apache-2.0.txt`로
  앱과 함께 배포한다(저장소 `LICENSE` 그대로, SHA-256 `58d1e17ffe5109a7ae296caafcadfdbe6a7d176f0bc4ab01e12a689b0499d8bd`).
  저장소에 NOTICE 파일은 없다.

## 2. 아이콘 목록
| `OratioIcon` | Material Symbols 이름 | 리소스 (`composeResources/drawable/`) | 쓰임 |
|---|---|---|---|
| `Today` | `today` | `icon_today.xml` | 하단 탭 '오늘' |
| `Pray` | `folded_hands` | `icon_folded_hands.xml` | 하단 탭 '기도' |
| `Together` | `groups` | `icon_groups.xml` | 하단 탭 '함께' |
| `Me` | `person` | `icon_person.xml` | 하단 탭 '나' |
| `Check` | `check` | `icon_check.xml` | 체크리스트·선택 칩의 체크 표시 |
| `OpenExternal` | `open_in_new` | `icon_open_in_new.xml` | 외부 앱·웹으로 여는 버튼 |
| `Back` | `arrow_back` | `icon_arrow_back.xml` | 상단 바 뒤로 가기 |
| `Settings` | `settings` | `icon_settings.xml` | 나 탭 상단 바 설정 버튼(2026-10-10 추가) |

## 3. 변환 (원본 XML → Compose 리소스)
Compose Resources의 XML 벡터 파서는 Android 테마 속성을 풀지 못하므로 두 가지만 바꿨다. 경로(`pathData`)·크기·뷰포트는 그대로다.
1. `android:tint="?attr/colorControlNormal"` 삭제 — 색은 `OratioIconImage`가 `ColorFilter.tint`로 입힌다.
2. `android:fillColor="@android:color/white"` → `#FF000000` — 색 필터가 덮어쓰므로 값 자체는 의미 없다.

`arrow_back`·`open_in_new`의 `android:autoMirrored="true"`는 유지한다(RTL에서 좌우 반전).

## 4. 새 아이콘 추가 절차
1. 같은 저장소의 `symbols/android/…/materialsymbolsoutlined/…_24px.xml`을 받아 §3대로 바꾼다.
2. `composeResources/drawable/icon_{이름}.xml`로 두고, `OratioIcon`에 항목과 `drawable` 매핑을 추가한다.
3. 이 문서 §2 표에 한 줄 추가한다. 다른 아이콘 세트(라이선스가 다른 것)를 섞을 때는 라이선스 원문을 함께 번들한다.

## 5. 54일·9일기도 상태 아이콘 (F3, 컴포넌트 전용)
`NovenaProgress`·`MonthCalendar`의 상태 표시(`NovenaMark`)에만 쓰는 아이콘이라 `OratioIcon`에는 넣지 않고 `NovenaProgress.kt`가
`Res.drawable`로 직접 참조한다. 출처·커밋·변환은 §1·§3과 같다(2026-10-05 추가).

| `NovenaMark` | Material Symbols 이름 | 리소스 (`composeResources/drawable/`) | 쓰임 |
|---|---|---|---|
| `Done` | `check` | `icon_check.xml`(§2와 공유) | 완료 |
| `MadeUp` | `history` | `icon_history.xml` | 보충 |
| `Imported` | `download` | `icon_download.xml` | 가져옴 |
| `Missed` | `remove` | `icon_remove.xml` | 미완료 |
| `Today` | `today` | `icon_today.xml`(§2와 공유) | 오늘 |
| `Upcoming` | `radio_button_unchecked` | `icon_radio_button_unchecked.xml` | 예정 |
