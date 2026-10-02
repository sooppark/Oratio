# 03. 디자인 시스템 v0 — 전례력 컬러 × 종이 기도서

> 목적: `core:designsystem` 모듈과 모든 화면이 따르는 원칙, 토큰, 전례 테마 규칙, 컴포넌트 명세, 접근성 기준을 정한다. 토큰 hex 값은 확정값이고, 대비 수치는 이 값으로 계산한 측정치다.
> 기준일 2026-09-28 리서치 / 2026-10-02 작성

## 1. 원칙 5
| # | 원칙 | 실행 규칙 |
|---|---|---|
| 1 | **고요함** — 기도를 방해하지 않는다 | 광고·빨간 배지·과한 애니메이션 없음. 알림 문구는 독촉이 아니라 초대 |
| 2 | **누구나 읽는다** — 시니어 우선 가독성 | 기도문 기본 20sp, 앱 내 기도문 배율 90–200%, 터치 영역 48dp 이상, 텍스트 대비 4.5:1 이상. 전례색은 항상 텍스트 라벨과 함께 쓴다(색에만 의존하지 않음) |
| 3 | **전례의 시간을 따른다** | 포인트 색·인사말·추천 기도가 전례 시기에 맞춰 자동으로 바뀐다 |
| 4 | **종이 기도서의 온기** | 따뜻한 종이 톤, 명조 본문, 그림자 대신 얇은 선 |
| 5 | **세되, 비교하지 않는다** | 기도 횟수는 기록한다. 연속 기록(스트릭)은 선택 사항이고 기본값은 숨김. 개인 순위는 없고 공동체 합계만 보여 준다. 놓친 날은 부드럽게 복구한다. '기도일'이 바뀌는 시각은 새벽 3시(설정 가능) — 자정 전후에 기록이 어긋나는 기존 앱 버그를 막기 위해서다 |

---

## 2. 색 토큰

### 2-1. Paper neutrals
| 토큰 | Light | Dark(밤 기도) | 용도 |
|---|---|---|---|
| paper | #FAF7F0 | #1A1714 | 배경 |
| paperRaised | #FFFDF8 | #24201B | 카드·시트 |
| paperSunken | #F2EDE2 | #121010 | 그룹 배경 |
| line | #E3DACB | #3A342D | 구분선·테두리 |
| ink | #2A2521 | #EFE8DA | 본문 |
| inkMuted | #5F564D | #BDB3A3 | 보조 텍스트 |
| inkSubtle | #8A8075 | #8E8577 | 비활성·비텍스트 경계 (본문·힌트에 사용 금지, §2-4. 플랜의 '비활성·힌트'에서 바꿈 — 라이트 측정 대비 3.32–3.81:1로 텍스트 기준 4.5:1 미달) |

### 2-2. Liturgical accent (전례 시기별로 accent 세트 교체)
| OratioAccent | 전례색 | 적용 | accent L | container L | accent D |
|---|---|---|---|---|---|
| Green | 녹색 | 연중 시기 | #2F6B4A | #E3EFE6 | #7FB592 |
| Violet | 자색 | 대림·사순 | #5E3F86 | #ECE5F4 | #B7A1DA |
| Rose | 장미색 (선택) | 대림 제3주일·사순 제4주일 | #A8506F | #F7E4EA | #E39AB3 |
| Gold | 백색(금색으로 표현) | 성탄·부활 시기, 주님·성모·성인 대축일 | #8A6A1F | #F4EBD2 | #D9B75F |
| Red | 홍색 | 주님 수난 성지 주일·성금요일·성령 강림·순교자 대축일·축일 (9/20 한국 순교자 대축일 포함. 순교자 기념일은 테마를 바꾸지 않는다, §3-3) | #9E2F2F | #F6E1DE | #E08A80 |

- 전례의 "백색"은 종이 배경 위에서 보이지 않으므로 짙은 금색으로 표현한다.
- 다크 모드용 container hex는 정의하지 않는다(§2-3).

### 2-3. accent 세트 — onAccent / onAccentContainer 정의 원칙
세트 = **accent / onAccent / accentContainer / onAccentContainer**. 새 hex를 만들지 않고 §2-1·§2-2의 값으로만 구성한다.

| 슬롯 | Light | Dark | 원칙 |
|---|---|---|---|
| accent | accent L | accent D | 채운 버튼, 선택 표시, 강조 아이콘·텍스트 |
| onAccent | paperRaised L (#FFFDF8) | paper D (#1A1714) | accent 면 위의 텍스트·아이콘. 라이트는 밝은 종이색, 다크는 어두운 종이색 |
| accentContainer | container L | paperRaised D (#24201B) | 옅은 강조 면(선택된 칩, 강조 카드). 다크에서는 밤 기도의 고요함을 위해 색 면을 깔지 않고 카드 면을 쓴다 |
| onAccentContainer | ink L (#2A2521) | accent D | container 위의 텍스트. 라이트에서 accent L을 쓰면 Rose·Gold가 4.5:1 미달(§2-4)이라 ink를 쓴다 |

- container는 배경과 거의 구분되지 않는다(container L vs paper 1.11–1.17:1). **선택 상태를 container 면만으로 표현하지 않는다** — 아이콘·텍스트를 함께 쓴다.
- 전용 다크 container hex가 필요해지면 대비 테스트를 통과한 값을 이 표에 추가한 뒤 쓴다.

### 2-4. 측정 대비 (WCAG 상대 휘도 공식)
**Neutrals — 텍스트/배경**
| 텍스트 | 모드 | on paper | on paperRaised | on paperSunken | 판정 |
|---|---|---|---|---|---|
| ink | L | 14.17 | 14.91 | 12.99 | 통과 |
| ink | D | 14.64 | 13.28 | 15.56 | 통과 |
| inkMuted | L | 6.71 | 7.06 | 6.15 | 통과 |
| inkMuted | D | 8.62 | 7.82 | 9.16 | 통과 |
| inkSubtle | L | 3.62 | 3.81 | 3.32 | **텍스트 미달** (비텍스트 3:1은 통과) |
| inkSubtle | D | 4.91 | 4.45 | 5.21 | paperRaised에서 **미달** |
| line | L | 1.29 | 1.36 | 1.19 | 장식 전용 |
| line | D | 1.45 | 1.32 | 1.54 | 장식 전용 |

**Accent 세트**
| Accent | onAccent / accent (L) | onAccentContainer / container (L) | accent 텍스트 / paper (L) | accent 텍스트 / paperSunken (L) | onAccent / accent (D) | accent 텍스트 / paperRaised (D) |
|---|---|---|---|---|---|---|
| Green | 6.22 | 12.82 | 5.91 | 5.41 | 7.59 | 6.88 |
| Violet | 8.16 | 12.33 | 7.75 | 7.11 | 7.75 | 7.03 |
| Rose | 5.11 | 12.45 | 4.86 | **4.45** | 8.11 | 7.35 |
| Gold | 4.96 | 12.75 | 4.72 | **4.32** | 9.25 | 8.39 |
| Red | 7.12 | 12.09 | 6.76 | 6.20 | 6.90 | 6.26 |

참고: accent L 텍스트를 container L 위에 쓰면 Rose 4.27, Gold 4.24로 미달 → onAccentContainer를 ink로 정한 이유.

**측정에서 나온 사용 규칙**
- inkSubtle은 **비활성 상태와 비텍스트 경계**(3:1 이상)에만 쓴다. 의미를 전하는 힌트·안내 문구는 inkMuted를 쓴다.
- 비활성 컴포넌트의 텍스트는 WCAG 1.4.3의 대비 예외(비활성 UI 컴포넌트)에 해당해 inkSubtle을 쓸 수 있다(일반 지식). 그 밖의 텍스트는 모두 4.5:1 이상이다.
- accent 색 텍스트는 라이트 모드 paperSunken 위에 쓰지 않는다(Rose·Gold 미달).
- line은 장식 구분선 전용이다. 상호작용 컴포넌트의 경계(토글 off 트랙, 미선택 칩, 입력창 테두리)는 inkSubtle 이상을 쓴다(비텍스트 대비 3:1 — L 3.32–3.81, D 4.45–5.21).

### 2-5. 대비 4.5:1 — 단위 테스트로 강제
`core:designsystem`의 `commonTest`에서 아래 조합을 모두 검사한다. 하나라도 실패하면 빌드가 실패한다.

| 대상 | 조합 | 기준 |
|---|---|---|
| Neutrals | ink, inkMuted × paper, paperRaised, paperSunken × L/D | ≥ 4.5 |
| Accent 세트 | accent 5종 × L/D: onAccent/accent, onAccentContainer/accentContainer | ≥ 4.5 |
| Accent 텍스트 | accent 5종 × L/D: accent/paper, accent/paperRaised | ≥ 4.5 |
| 비텍스트 경계 | inkSubtle × paper, paperRaised, paperSunken × L/D | ≥ 3.0 |
| 고대비 모드 | §2-6 매핑 후 위 조합 전부 | ≥ 4.5 / ≥ 3.0 |

- 대비 계산 함수(상대 휘도, (L1+0.05)/(L2+0.05))도 테스트 대상이다. 기준값으로 흑/백 = 21.0을 검증한다.
- 금지 조합(accent 텍스트 on paperSunken L)은 컴포넌트에서 쓰지 않는다는 것을 코드 리뷰 체크리스트로 관리한다.

### 2-6. 고대비 모드 (F6)
기존 토큰을 한 단계씩 진하게 바꿔 끼운다. 새 hex는 없다.

| 역할 | 기본 | 고대비 |
|---|---|---|
| 보조 텍스트 | inkMuted | ink |
| 비활성·경계 | inkSubtle | inkMuted |
| 구분선 | line | inkSubtle |
| accent 세트 | 그대로 | 그대로 |

- 시스템의 대비 증가 설정(iOS 대비 증가 등)을 켜면 고대비 모드를 기본으로 켠다.

---

## 3. 전례 테마 규칙

### 3-1. 전례색 → OratioAccent 매핑
| 전례색 (core:liturgy `LiturgicalColor`) | OratioAccent (core:designsystem) | 비고 |
|---|---|---|
| 녹색 | Green | |
| 자색 | Violet | |
| 장미색 | Rose | v0 엔진은 출력하지 않음(§3-2) |
| 백색 | Gold | 백색을 금색으로 표현 |
| 홍색 | Red | |

- 매핑은 `shared`의 함수 하나가 맡는다. designsystem은 `LiturgicalColor`를 모르고, liturgy는 `OratioAccent`를 모른다([04-architecture.md](04-architecture.md) §2).
- 흑색(위령 미사 가능)·금색(장엄한 날 대체)은 v0 엔진 출력에 없다. 필요해지면 매핑을 이 표에 추가한다.

### 3-2. 장미색 — 선택, 기본은 자색
- 장미색은 전례 규범상 **선택** 사항이다(대림 제3주일·사순 제4주일).
- CBCK 2026 매일미사는 사순 제4주일을 [자]로 표기한다.
- → **엔진 기본값은 자색**. 장미색은 토큰만 준비해 둔다. v0에는 장미색 사용 설정이 없다.
- 예: 2026-12-13(대림 제3주일) → Violet.

### 3-3. 색 결정 우선순위
1. 사용자가 고정한 색
2. 당일 전례일(대축일·축일) 색 — 대축일보다 높은 등급의 날(파스카 성삼일, 주님 수난 성지 주일 등)도 포함(도출/일반 지식, 감수 대상)
3. 전례 시기 색

- 기념일의 전례색은 헤더 텍스트로 표시하고 테마는 시기 색을 유지한다(v0 규칙).
- 그래서 헤더의 색 이름(그날의 전례색)과 테마 accent가 다를 수 있다. core:liturgy는 그날의 전례색을 내고, shared가 등급을 보고 테마 accent를 정한다([04-architecture.md](04-architecture.md) §7-5).
- 예

  | 날짜 | 헤더 색 이름 | 테마 |
  |---|---|---|
  | 2026-09-20 (주일, 한국 순교자 대축일) | 홍색 | Red |
  | 2026-05-29 (연중 시기, 복자 윤지충 바오로와 동료 순교자 기념일) | 홍색 | **Green** (기념일 → 시기 색 유지) |
  | 2026-09-28 (연중 평일) | 녹색 | Green |

### 3-4. 성월은 색이 아니라 문구
- 성월(3월 성 요셉, 5월 성모, 6월 예수 성심, 9월 순교자, 10월 묵주 기도, 11월 위령)은 **문구·추천 기도로만** 반영한다.
- 이유: 9월에 홍색 테마를 쓰면 그날의 전례색(연중 녹색)으로 오해될 수 있다.

### 3-5. 전환 동작
- 테마 전환은 `animateColorAsState`로 부드럽게 바꾼다(200–300ms, 동작 줄이기 설정 시 즉시 전환).
- Material You 동적 색은 쓰지 않는다(전례색과 충돌).
- 위젯(P1)은 GlanceTheme/SwiftUI에서 같은 토큰 값을 별도로 쓴다.

---

## 4. 타이포그래피

### 4-1. 서체
| 역할 | 서체 | 라이선스 | 비고 |
|---|---|---|---|
| Serif (기도문) | **Noto Serif KR** | OFL 1.1 | |
| Sans (UI) | **Pretendard** | OFL 1.1 | v1.3.9 · 2023-11 |

### 4-2. 스타일
| 스타일 | 서체 | 크기/행간(sp) | 용도 |
|---|---|---|---|
| prayerDisplay | Serif SemiBold | 28/40 | 기도 제목 |
| prayerBody | Serif Regular | 20/34 | 기도문 본문 |
| prayerResponse | Serif SemiBold | 20/34 | 응답(계응) 구분 |
| rubric | Sans Regular · inkMuted | 14/20 | 지시문 ("다 함께" 등) |
| titleLarge | Sans SemiBold | 22/30 | 화면 제목 |
| titleMedium | Sans SemiBold | 18/26 | 섹션·카드 제목 |
| bodyLarge / bodyMedium | Sans Regular | 17/26 · 15/22 | UI 본문 |
| label / caption | Sans Medium / Regular | 13/18 · 12/16 | 버튼·칩 / 메타 |

- 기도문 본문에서 응답(계응)은 굵기(SemiBold)로 구분하고, 스크린 리더용으로 "응답" 의미를 semantics에 함께 둔다(색에만 의존하지 않음).
- F6의 명조/고딕 선택은 prayer* 스타일의 서체만 바꾼다(크기·행간 유지).

### 4-3. 기도문 배율 규칙
- **기도문 크기 = 시스템 글꼴 배율 × 앱 내 기도문 배율(0.9–2.0)**. 행간도 같은 비율로 키운다.
- **UI 텍스트는 시스템 배율만** 따른다.
- 적용 대상: prayerDisplay, prayerBody, prayerResponse, rubric(기도문 안의 지시문). 그 외 스타일은 제외.
- 배율은 `OratioTheme(prayerScale)`로 주입하고 모든 기도문 화면에 예외 없이 적용한다(기존 앱의 "일부 화면만 적용" 불만 대응).
- 최대 배율에서도 잘림·겹침이 없어야 한다: 고정 높이 금지, 텍스트 컨테이너는 내용에 맞춰 늘어난다.

### 4-4. 한국어 줄바꿈 (핵심 리스크)
**문제**: CMP iOS는 한글을 **음절 단위로 줄바꿈**한다 — CMP-10864(2026-09-27 등록, 2026-09 기준 미해결). SkParagraph가 locale을 받지 않고, Android 외 플랫폼에는 WordBreak 옵션이 없다. UIKit에는 hangulWordPriority(iOS 14+)가 있다.

**전략: U+2060(WORD JOINER) 유틸**
| 항목 | 규칙 |
|---|---|
| 동작 | 공백으로 나뉜 어절 안의 글자 사이에 U+2060을 넣어, 줄바꿈이 어절 경계(공백)에서만 일어나게 한다 |
| 위치 | `core:designsystem` commonMain의 순수 함수. 표시용 문자열에만 적용 |
| 멱등성 | 이미 U+2060이 있는 문자열에 다시 적용해도 결과가 같다 |
| 공백·개행 | 공백·개행은 건드리지 않는다 |
| 대상 | 한글 또는 한자가 든 어절만. 라틴·숫자·가나만 있는 어절은 그대로. U+200B(ZWSP)·U+00AD(SHY)는 어절 경계로 보고 양옆에 U+2060을 넣지 않는다 |
| 문자 단위 | 코드 포인트로 읽고 grapheme cluster 사이에만 U+2060을 넣는다 — 서로게이트 쌍, 결합 문자(보조 평면 포함), 이체 선택자, 이모지 ZWJ·피부색·국기·태그 시퀀스, 옛한글 조합 자모를 나누지 않는다 |
| 적용 범위 | 기도문만이 아니라 **UI 라벨을 포함한 모든 한국어 표시 텍스트**. 화면 코드는 `BasicText`를 직접 쓰지 않고 `OratioText`(§8)로 표시한다 — Android 카탈로그에서 UI 라벨도 어절 중간에서 끊겼다('켜/짐') |
| 원문 보존 | 복사, 텍스트 선택, 접근성(semantics), 검색에는 **원문**을 쓴다 |
| 긴 어절 | 골격 검증 결과: 한 줄 폭보다 긴 어절은 넘치거나 잘리지 않고 **글자 단위로 줄바꿈**됐다(Android 100%·200%·시스템 글꼴 2.0×200%, [06-skeleton-verification.md](06-skeleton-verification.md) §3-5). 별도 대체 규칙 없이 이 동작을 기본으로 두고, 실기기에서 다시 확인한다 |
| 자간 | 골격 검증 결과: U+2060 삽입 전후 자간·행간 차이가 Android(API 33)·iOS 시뮬레이터(18.5) 배율 100%·200%에서 보이지 않았다(§8, `core/designsystem/FONTS.md`). Noto Serif KR에 U+2060 글리프가 없어 대체 폰트로 처리되므로 실기기에서 다시 확인한다 |

**검증(골격 스파이크)**: iOS·Android에서 보정 전/후를 배율 100%·200%로 비교 → 보정 후 어절 단위 줄바꿈, 200%에서도 넘침 없음.

**대안**: 효과가 없으면 iOS만 네이티브 텍스트(UIKitView + hangulWordPriority)로 대체하는 안을 검토한다. 이 경우 스크롤 interop 이슈(CMP-10398)를 함께 확인한다. Android는 플랫폼 WordBreak 옵션 사용도 함께 비교한다.

**단위 테스트**: 어절 내부 삽입, 공백 보존, 멱등성, 빈 문자열, 혼합 문자(한글·숫자·라틴·문장부호), 원문 복원(U+2060 제거 시 원문과 동일). 테스트 문장은 직접 쓴 자리표시 문장만 쓴다.

### 4-5. 폰트 굵기·번들·용량
| 서체 | 번들 굵기 | 근거 |
|---|---|---|
| Noto Serif KR | Regular, SemiBold (2종) | prayerBody / prayerDisplay·prayerResponse |
| Pretendard | Regular, Medium, SemiBold (3종) | 본문·caption / label / 제목 |

- 폰트는 **번들한다**. iOS 기본 폰트(FontFamily.Default)에서는 W500/W300 굵기가 무시되는 이슈가 있다(CMP-8542, 미해결). 굵기마다 별도 Font 항목으로 등록한다.
- 형식: TTF/OTF(Compose Resources는 TTF/OTF/TTC/variable을 전 플랫폼 지원, WOFF/WOFF2는 web·macOS만).
- 한글 폰트는 용량이 커서 굵기를 위 5종으로 최소화한다. 서브셋 크기는 미확인 → 골격 단계에서 앱 크기 증가분을 측정해 서브셋 적용 여부를 정한다(빈 CMP 앱 약 50MB라는 보고가 있음). 골격 결과: Noto Serif KR만 서브셋, 측정값은 §8 구현 현황.
- 한글 폰트를 번들하면 localeList가 CJK 글리프 선택에 반영되지 않는 이슈(CMP-10337)의 영향도 피한다.

### 4-6. 그 밖의 CMP 텍스트 이슈
| 이슈 | 영향 | 대응 |
|---|---|---|
| CMP-10193 iOS '볼드체 텍스트' CJK 미적용 | 1.13.0-alpha01에서 수정 (1.12.1 포함 여부 미확인) | 시스템 볼드 설정 시 동작을 QA 항목에 넣는다 |
| CMP-10584 / CMP-10706 CJK 선택 | 길게 누르면 1글자만 선택(CMP-10706 미해결) | CBCK가 복사를 허락하기 전에는 기도문 복사·텍스트 선택을 제공하지 않는다([05-cbck-license-request.md](05-cbck-license-request.md) §4·§9-4). 허락되면 길게 눌러 선택하는 대신 "전체 복사" 버튼을 따로 두고 원문을 복사한다(§6-2) |
| Dynamic Type | 1.5.0부터 fontScale 지원, 1.13.0-alpha01 개선(#3306) | 최대 글자 크기에서 레이아웃 검증 |

---

## 5. Spacing · Shape · Elevation · Motion · Haptics
| 분류 | 값 | 규칙 |
|---|---|---|
| Spacing (4pt 그리드) | 4 · 8 · 12 · 16 · 20 · 24 · 32 · 48 | 20 = 화면 좌우 여백 |
| Shape | small 8 / medium 12 / large 20 / pill | medium = 카드, large = 시트 |
| Elevation | 기본 0 | 카드는 line 색 1dp 테두리. 그림자는 시트·다이얼로그에만 |
| Motion | 200–300ms | 시스템의 "동작 줄이기" 설정을 존중(켜면 즉시 전환 또는 짧은 페이드) |
| Haptics (묵주) | 알 하나 = light, 한 단 완료 = medium, 전체 완료 = success 패턴 | 기본은 `LocalHapticFeedback`(iOS에서 UIFeedbackGenerator로 연결). 세밀 패턴은 expect/actual(Android VibrationEffect / iOS UIImpactFeedbackGenerator·Core Haptics) |

---

## 6. 컴포넌트 명세
> 이번 단계는 명세만 쓴다. 구현은 다음 단계. 모든 컴포넌트는 foundation 위에 직접 만들고 Material3를 쓰지 않는다.
> 공통: 터치 영역 48dp 이상 · 상태는 색 + 아이콘/텍스트로 표시 · 스크린 리더 라벨 필수 · 한국어 텍스트는 `OratioText`로 표시(§4-4) · 샘플 문장은 자체 작성.

### 6-1. LiturgicalDayHeader
| 항목 | 내용 |
|---|---|
| 목적 | 오늘 화면 상단에서 오늘의 전례일을 알린다 (F1) |
| 주요 속성 | `seasonLabel`(예: 연중 시기), `dayLabel`(예: 연중 제26주간 월요일), `celebration`(전례일 이름, 선택), `rankLabel`(대축일/축일/기념일, 선택), `colorLabel`(그날의 전례색 이름, 예: 녹색 — 기념일이면 기념일 색), `colorAccent: OratioAccent`(색 견본 = 그날의 전례색. 테마 accent가 아니다 — 기념일에는 둘이 다를 수 있다, §3-3. 위젯 JSON의 `colorAccent`와 같은 값, [04-architecture.md](04-architecture.md) §5-3), `devotionNote`(성월 문구, 선택) |
| 상태 | 평일 / 전례일 있음(이름·등급 표시) / 대축일(prayerDisplay 크기 강조) |
| 접근성 | 한 덩어리로 읽히도록 semantics 병합, heading 역할. 색 견본은 장식(별도 낭독 없음)이고 색 이름은 텍스트로 표시 |

### 6-2. PrayerText
| 항목 | 내용 |
|---|---|
| 목적 | 기도문을 제목/본문/응답/지시문 블록으로 표시한다 |
| 주요 속성 | `blocks: List<PrayerBlock>`(종류: title, body, versicle(선창), response(응답), rubric(지시문)), 배율은 테마의 `prayerScale`에서 읽음, `fontChoice`(명조/고딕) |
| 상태 | 본문 있음 / 본문 미승인(이름·순서만, 안내 문구 표시) |
| 복사 | **기본은 없음**(복사 버튼 숨김, 텍스트 선택 끔). 콘텐츠가 `licenseStatus = approved`이고 `copyAllowed = true`(CBCK 승인 범위에 복사 포함, [04-architecture.md](04-architecture.md) §6-1)일 때만 "전체 복사" 버튼을 보인다. 허락 여부는 05 §9-4에서 문의 중이다. 허락되면 원문(U+2060 제거)을 복사한다 |
| 접근성 | 표시 문자열에만 U+2060 적용, semantics(그리고 허락된 복사)에는 원문. 응답 블록은 "응답" 의미를 semantics에 포함. 텍스트 locale ko-KR 지정(CMP 1.12부터 VoiceOver LocaleList 지원) |

### 6-3. PrayerListItem
| 항목 | 내용 |
|---|---|
| 목적 | 기도 목록의 한 줄 (기도 탭) |
| 주요 속성 | `title`, `subtitle`(분류·진행 상태, 선택), `leading`(아이콘, 선택), `trailing`(진행 표시·화살표), `onClick` |
| 상태 | 기본 / 눌림 / 진행 중(trailing에 일차 표시) / 비활성 |
| 접근성 | 줄 전체가 하나의 버튼. 라벨 = 제목 + 부제. 최소 높이 48dp 이상, 시스템 최대 배율에서 줄 높이가 늘어남 |

### 6-4. TodayChecklistItem
| 항목 | 내용 |
|---|---|
| 목적 | 오늘의 기도 체크리스트 한 항목 (F1) |
| 주요 속성 | `label`(예: 삼종기도 / 부활 시기엔 부활 삼종기도), `timeLabel`(선택), `checked`, `onCheckedChange`, `detail`(예: 54일기도 12일째, 선택) |
| 상태 | 미완료 / 완료(체크 아이콘 + 텍스트 상태) / 예정(시각 전) |
| 접근성 | Checkbox 역할, 상태 "완료됨/완료 안 됨" 낭독. 체크 표시는 아이콘 모양으로도 구분 |

### 6-5. BeadCounter
| 항목 | 내용 |
|---|---|
| 목적 | 화면을 보지 않고 묵주알을 센다 (F2) |
| 주요 속성 | `mysteryLabel`, `decade`(1–5), `bead`(1–10), `onAdvance`, `onUndo`, `hapticsEnabled` |
| 상태 | 진행 중 / 한 단 완료 / 전체 완료 / 일시정지(이어하기 대기) |
| 동작 | 화면 전체가 탭 영역. 탭마다 light, 한 단 완료 medium, 전체 완료 success 햅틱. 진행 중 화면 꺼짐 방지 |
| 접근성 | 탭 영역 = "다음 알" 버튼, 진행 시 "2단 3번째 알"처럼 위치 안내(라이브 영역). 되돌리기 버튼은 별도 48dp 이상. 동작 줄이기 시 알 애니메이션 생략 |

### 6-6. NovenaProgress
| 항목 | 내용 |
|---|---|
| 목적 | 54일·9일기도 진행을 칸으로 보여 준다 (F3) |
| 주요 속성 | `totalDays`(54 또는 9), `phaseBoundary`(청원/감사 경계, 54일이면 27), `days: List<DayState>`, `today`, `onDayClick` |
| 칸 상태 | 완료 / 보충 / 가져옴 / 미완료 / 예정 / 오늘 — 각각 색 + 아이콘(또는 무늬)으로 구분 |
| 접근성 | 칸마다 "12일차, 청원, 완료"처럼 낭독. 청원·감사 구간은 텍스트 라벨로 표시. 칸 최소 크기가 48dp 미만이면 달력 보기를 기본으로 하고 칸 보기는 요약용 |

### 6-7. OratioButton (Primary / Secondary / Text)
| 항목 | 내용 |
|---|---|
| 목적 | 주요·보조 동작 |
| 주요 속성 | `text`, `onClick`, `variant`, `leadingIcon`(선택), `enabled` |
| 변형 | Primary = accent 면 + onAccent 텍스트 / Secondary = inkSubtle 이상 테두리 + accent 텍스트 / Text = accent 텍스트만 |
| 상태 | 기본 / 눌림 / 비활성(inkSubtle 텍스트 — 대비 예외, §2-4) / 진행 중 |
| 접근성 | 최소 높이 48dp, Button 역할, 비활성 상태 낭독 |

### 6-8. OratioChip
| 항목 | 내용 |
|---|---|
| 목적 | 선택지 고르기(신비 선택, 영적 예물 항목 등) |
| 주요 속성 | `label`, `selected`, `onClick`, `icon`(선택) |
| 상태 | 미선택(inkSubtle 이상 테두리) / 선택(accentContainer + onAccentContainer + 체크 아이콘) / 비활성 |
| 접근성 | 선택 상태를 체크 아이콘으로도 표시(container는 배경과 1.11–1.17:1이라 색만으로 구분 불가). 선택 상태 낭독. 높이 48dp 이상 |

### 6-9. OratioToggle
| 항목 | 내용 |
|---|---|
| 목적 | 설정 켜기/끄기 (알림, 고대비 등) |
| 주요 속성 | `checked`, `onCheckedChange`, `label`, `description`(선택) |
| 상태 | 켜짐(accent 트랙) / 꺼짐(inkSubtle 이상 경계) / 비활성 |
| 접근성 | 라벨과 스위치를 한 줄 전체로 묶어 탭 가능. 상태를 "켜짐/꺼짐" 텍스트로 명시 지정(CMP-10834: iOS VoiceOver 토글 off 미안내, 미해결) |

### 6-10. FontScaleSlider
| 항목 | 내용 |
|---|---|
| 목적 | 앱 내 기도문 배율 조절 (F6·F7) |
| 주요 속성 | `value`(0.9–2.0), `onValueChange`, `step`(v0 제안: 0.1), 미리보기 문장(자체 작성) |
| 상태 | 기본 / 끌기 중 / 최소·최대 도달 |
| 동작 | 양 끝에 '−'(줄이기)·'+'(키우기) 버튼. 방향은 항상 같다(회귀 테스트) |
| 접근성 | Slider 역할, 값은 "150%"처럼 낭독. '−'·'+' 버튼 48dp 이상 |

### 6-11. OratioTopBar
| 항목 | 내용 |
|---|---|
| 목적 | 화면 제목과 뒤로 가기 |
| 주요 속성 | `title`(titleLarge), `onBack`(선택), `actions`(선택) |
| 상태 | 기본 / 스크롤 시 하단 line 테두리 표시 |
| 접근성 | 제목은 heading. 뒤로 버튼 라벨 "뒤로". 최대 배율에서 제목이 두 줄로 늘어날 수 있음 |

### 6-12. OratioBottomBar (4탭)
| 항목 | 내용 |
|---|---|
| 목적 | 오늘 / 기도 / 함께 / 나 탭 이동 |
| 주요 속성 | `items`(아이콘 + 라벨 4개), `selectedIndex`, `onSelect` |
| 상태 | 선택(accent 아이콘·라벨 + 표시 막대) / 미선택(inkMuted) |
| 접근성 | 라벨 항상 표시. Tab 역할·선택 상태·"4개 중 1번째"를 직접 지정(CMP-9822: TabRow semantics 누락, 미해결). 빨간 배지 없음 |

### 6-13. ShareCard
| 항목 | 내용 |
|---|---|
| 목적 | 영적 예물 봉헌 카드·공유 이미지 (F4) |
| 주요 속성 | `title`, `recipient`(대상), `totals`(항목별 합계), `dateLabel`, `accent`, 앱 표시 |
| 상태 | 미리보기 / 이미지 생성 중 / 생성 완료(저장·공유) |
| 접근성 | 이미지를 공유할 때 같은 내용을 텍스트로도 공유 메시지에 넣는다. 미리보기 화면은 텍스트로 읽힌다. CBCK 본문 미포함 |

### 6-14. EmptyState
| 항목 | 내용 |
|---|---|
| 목적 | 기록·목록이 비었을 때 다음 행동을 안내 |
| 주요 속성 | `title`, `message`, `action`(OratioButton, 선택), `illustration`(장식, 선택) |
| 상태 | 처음 사용 / 결과 없음 / 오프라인(F4) |
| 접근성 | 장식 이미지는 낭독 제외. 문구는 초대형("~해 볼까요?"), 죄책감 주는 표현 금지 |

### 6-15. Sheet
| 항목 | 내용 |
|---|---|
| 목적 | 하단 시트(선택지, 입력, 확인) |
| 주요 속성 | `title`, `content`, `onDismiss`, `dismissible` |
| 상태 | 열림 / 닫힘 / 입력 중 |
| 모양 | shape large 20, paperRaised 면, 그림자 허용, 배경 스크림 |
| 접근성 | 닫기 버튼을 따로 둔다(끌어 내리기만으로 닫지 않음). 열릴 때 포커스가 시트로 이동, 닫힐 때 원래 위치로 복귀(CMP-9333: 다이얼로그 후 포커스 점프, 미해결 → QA). 시트 안 한글 입력 회귀 테스트(CMP-10455: marked text 중 Dialog/BottomSheet 크래시, 2026-07 수정) |

---

## 7. 접근성 기준

### 7-1. 기준
| 기준 | Oratio 적용 |
|---|---|
| KWCAG 2.2 (4원칙·14지침·33검사항목) | 출시 전 자체 점검 대상. 모바일 애플리케이션 콘텐츠 접근성 지침 2.0도 참고 |
| 인식의 용이성 | 텍스트 대비 4.5:1(§2-5 테스트, 비활성 텍스트 제외 §2-4), 비텍스트 경계 3:1, **색에만 의존 금지**(전례색·상태·선택 모두 텍스트/아이콘 병행), 장식 이미지 낭독 제외 |
| 운용의 용이성 | 터치 영역 **48dp 이상**, 화면 전체 탭(묵주), 끌기 동작에는 버튼 대안, 동작 줄이기 존중 |
| 이해의 용이성 | 하단 탭 4개, 일관된 배율 조절 방향, 초대형 문구, 한국어 어절 단위 줄바꿈 |
| 견고성 | 모든 컴포넌트에 역할·상태 semantics 지정, ko-KR locale 지정 |

### 7-2. 스크린 리더 (VoiceOver / TalkBack)
- 모든 화면을 VoiceOver(iOS)와 TalkBack(Android)으로 끝까지 조작할 수 있어야 한다.
- iOS VoiceOver 관련 CMP 미해결 이슈 — 수동 QA 필수
  | 이슈 | 내용 | 대응 |
  |---|---|---|
  | CMP-9333 | 다이얼로그 후 포커스 점프 | Sheet 닫힘 후 포커스 확인 |
  | CMP-10207 | TextField 미낭독 | 입력 필드에 라벨 semantics 명시 |
  | CMP-10735 | LazyList 과다 안내 | 목록 항목 semantics 병합 |
  | CMP-10834 | 토글 off 미안내 | stateDescription 직접 지정 |
  | CMP-9822 | TabRow semantics 누락 | BottomBar 직접 구현, Tab 역할 지정 |
- 골격 단계 검증: iOS Accessibility Inspector, Android TalkBack — 색 견본 라벨이 읽히고 포커스 순서가 정상.

### 7-3. 글자 크기
- 시스템 최대 글꼴 배율(Android fontScale, iOS Dynamic Type)과 기도문 배율 2.0을 함께 적용해 레이아웃을 검증한다.
- 고정 높이·한 줄 강제(`maxLines = 1` + 말줄임)를 기도문에 쓰지 않는다.

### 7-4. 시니어 QA
- 접근성 QA는 사람이 직접 한다(50대 이상 베타 참여자 포함). 측정: H4(가독성 만족도 4.3/5 이상, [02-product.md](02-product.md) §9).

---

## 8. 구현 메모 (core:designsystem)
| 항목 | 내용 |
|---|---|
| 진입점 | `OratioTheme(accent, darkTheme, highContrast, prayerScale, reduceMotion)` + CompositionLocal (시그니처는 아래 구현 현황) |
| 제공 값 | 색(neutrals + accent 세트), 타이포(§4-2), spacing, shape, prayerScale |
| 의존 | Compose runtime/foundation/ui/resources만. Material3 없음 |
| 폰트 | composeResources/font 에 Noto Serif KR 2종, Pretendard 3종 |
| 테스트 | 대비 4.5:1(§2-5), U+2060 유틸(§4-4) — `allTests` |
| 카탈로그 | 전례색 5종 전환(라벨 포함), 라이트/다크, 기도문 배율 0.9–2.0, 타이포 견본, 줄바꿈 보정 전/후 비교. 샘플 문장은 직접 쓴 자리표시 텍스트만(CBCK 본문 금지). 검증용 하네스이며 제품 화면이 아니다 |

**구현 현황(골격)** — `core:designsystem` commonMain(패키지 `io.github.sooppark.oratio.core.designsystem`)의 공개 API. 이름은 코드가 정답이고, 이 표는 찾아보기용이다.

| API | 내용 |
|---|---|
| `OratioTheme(accent: OratioAccent, darkTheme = isSystemInDarkTheme(), highContrast = false, prayerScale = PrayerScale.DEFAULT, reduceMotion = false, content)` | 테마 루트. `highContrast`는 §2-6, `prayerScale`은 `PrayerScale.coerce`로 0.9–2.0에 맞춘다, `reduceMotion = true`면 색을 애니메이션 없이 즉시 바꾼다(아니면 `OratioMotion.THEME_TRANSITION_MILLIS`) |
| `object OratioTheme { colors; typography; spacing; shapes; prayerScale }` | 가장 가까운 `OratioTheme`이 제공한 값 |
| `enum class OratioAccent { Green, Violet, Rose, Gold, Red }` | 시각적 accent 세트(§2-2). 전례색 → accent 매핑은 `shared`(§3-1) |
| `OratioColors` / `oratioColors(accent, darkTheme, highContrast = false)` | 색 **역할**(paper, paperRaised, paperSunken, line, ink, inkMuted, inkSubtle, accent, onAccent, accentContainer, onAccentContainer, isDark, isHighContrast). 고대비에서는 neutral 역할에 한 단계 진한 토큰이 들어간다 |
| `OratioTypography` | prayerDisplay, prayerBody, prayerResponse, rubric, titleLarge, titleMedium, bodyLarge, bodyMedium, label, caption(§4-2). 모두 ko-KR, 기도문 스타일 4종(prayer* 3종 + rubric)만 `prayerScale` 적용 |
| `object PrayerScale { MIN 0.9, MAX 2.0, DEFAULT 1.0, STEP 0.1, coerce() }` | §4-3 기도문 배율 |
| `OratioSpacing` · `OratioShapes` · `OratioElevation` · `OratioMotion` | §5 값 |
| `relativeLuminance(color)` · `contrastRatio(a, b)` | §2-4·§2-5 WCAG 대비 계산(대비 테스트와 카탈로그의 측정 표시가 `contrastRatio`를 쓴다) |
| `object KoreanLineBreak { WORD_JOINER; insertWordJoiners(text); removeWordJoiners(text) }` | §4-4 U+2060 유틸 |
| `OratioText(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified, maxLines: Int = Int.MAX_VALUE, overflow: TextOverflow = TextOverflow.Clip, keepKoreanWords: Boolean = true)` | `BasicText` 래퍼 — 표시 문자열에 `KoreanLineBreak.insertWordJoiners`를 적용하고, semantics(그리고 허락된 복사)에는 원문을 둔다. 모든 한국어 표시 텍스트의 기본 진입점(§4-4 적용 범위) |
| `DesignCatalog(initialAccent: OratioAccent, modifier)` | 검증용 카탈로그. 자기 `OratioTheme`과 상태를 갖고, 배경을 칠하고 `safeDrawingPadding`을 직접 적용한다 |
| `FontLicense` / `suspend fun readFontLicenses()` | 번들 폰트 OFL 원문(`composeResources/files/licenses/`)을 읽는다(오픈소스 라이선스 화면용) |

폰트(상세: `core/designsystem/FONTS.md`)
- Noto Serif KR Regular·SemiBold — notofonts/noto-cjk Serif2.003 `SubsetOTF/KR`을 **한글 중심으로 서브셋**(한자 제외: CJK 통합 한자 8,138자 등). 굵기당 원본 약 7.6 MB → 4,070,212 B / 3,961,896 B. RFN이 없어 서브셋해도 이름을 바꾸지 않는다(OFL §3). 기도문에 한자가 들어오면 그 글자만 시스템 폰트로 대체된다.
- Pretendard v1.3.9 Regular·Medium·SemiBold — **원본 그대로**(RFN "Pretendard"라 서브셋하면 이름을 바꿔야 하므로 수정하지 않음). 굵기당 약 1.57 MB.
- 번들 합계 12,774,232 B(APK 안 압축 9,033,775 B). debug APK 9,486,121 B → 18,591,992 B, iOS debug .app 약 41 MB → 54,272 KB(`du -sk`).
- 없는 글리프: Noto Serif KR에 U+2060·℟(U+211F)·℣(U+2123) 없음, ✠(U+2720)는 두 서체 모두 없음 → 대체 폰트로 표시. U+2060 대체로 인한 자간·행간 차이는 Android(API 33)·iOS 시뮬레이터(18.5) 배율 100%·200%에서 보이지 않았다.
