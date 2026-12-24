# 03. 디자인 시스템 v0 — 전례력 컬러 × 종이 기도서

> 목적: `core:designsystem` 모듈과 모든 화면이 따르는 원칙, 토큰, 전례 테마 규칙, 컴포넌트 명세, 접근성 기준을 정한다. 토큰 hex 값은 확정값이고, 대비 수치는 이 값으로 계산한 측정치다.
> 기준일 2026-09-28 리서치 / 2026-10-02 작성
> **2026-10-11 Serene Tech 개편**: 사용자가 준 Stitch 시안과 DESIGN.md "Serene Tech"를 따라 색(§2)·전례색 쓰임(§3)·서체(§4)·모양(§5)·컴포넌트(§6)를 바꿨다. 회색 캔버스 위 테두리 없는 흰 카드, 앱 강조색은 항상 Blue, 서체는 Pretendard 하나, 전례색은 전례일 배지에만 쓴다. 예전 값은 이 문서에서 지웠고, 그때의 화면은 06·08–10 검증 기록에 남아 있다.

## 1. 원칙 5
| # | 원칙 | 실행 규칙 |
|---|---|---|
| 1 | **고요함** — 기도를 방해하지 않는다 | 광고·빨간 배지·과한 애니메이션 없음. 알림 문구는 독촉이 아니라 초대 |
| 2 | **누구나 읽는다** — 시니어 우선 가독성 | 기도문 기본 20sp, 앱 내 기도문 배율 90–200%, 터치 영역 48dp 이상, 텍스트 대비 4.5:1 이상. 전례색은 항상 텍스트 라벨과 함께 쓴다(색에만 의존하지 않음) |
| 3 | **전례의 시간을 따른다** | 전례일 배지(전례색)·인사말·추천 기도가 전례 시기에 맞춰 자동으로 바뀐다. 앱 강조색은 바뀌지 않는다(2026-10-11, §3) |
| 4 | **고요한 면** (2026-10-11, 옛 '종이 기도서의 온기') | 회색 캔버스 위 흰 카드, 한 서체(Pretendard), 테두리·그림자 대신 면의 밝기 차이 |
| 5 | **세되, 비교하지 않는다** | 기도 횟수는 기록한다. 연속 기록(스트릭)은 선택 사항이고 기본값은 숨김. 개인 순위는 없고 공동체 합계만 보여 준다. 놓친 날은 부드럽게 복구한다. '기도일'이 바뀌는 시각은 새벽 3시(설정 가능) — 자정 전후에 기록이 어긋나는 기존 앱 버그를 막기 위해서다 |

---

## 2. 색 토큰
> (2026-10-11 Serene Tech 개편) 따뜻한 종이 톤을 회색 캔버스 + 흰 카드로 바꾸고, 앱 강조색 Blue를 더했다. 전례색 5종의 hex는 그대로다.

### 2-1. Neutrals
| 토큰 | Light | Dark(밤 기도) | 용도 |
|---|---|---|---|
| paper | #F2F4F6 | #17171C | 화면 바탕(회색 캔버스) |
| paperRaised | #FFFFFF | #212128 | 카드·시트·떠 있는 막대 |
| paperSunken | #F2F4F6 | #101014 | 카드 안의 묶음 바탕. 라이트에서는 paper와 같은 값이라 카드 위에서만 쓴다 |
| line | #E5E8EB | #2E2E36 | 구분선, 다크의 카드형 윤곽 |
| ink | #191F28 | #ECEEF1 | 본문 |
| inkMuted | #4E5968 | #B0B8C1 | 보조 텍스트 |
| inkSubtle | #7E8894 | #6B7684 | 비활성·비텍스트 경계 (본문·힌트에 사용 금지, §2-4 — 라이트 3.26–3.60:1, 다크 3.47–4.11:1로 텍스트 기준 4.5:1 미달) |

- 시안의 보조 글자색 #8B95A1은 회색 캔버스 위 2.76:1이라 비텍스트 기준 3:1에도 못 미쳐 #7E8894로 진하게 했다.

### 2-2. Accent — 앱 강조색 Blue + 전례색 5종
| OratioAccent | 전례색 | 적용 | accent L | container L | accent D |
|---|---|---|---|---|---|
| **Blue** | — | **앱 테마 강조색**(버튼·선택·진행·링크). 앱은 항상 Blue로 테마를 만든다 | #1B64DA | #E8F3FF | #5A9CF8 |
| Green | 녹색 | 연중 시기 | #2F6B4A | #E3EFE6 | #7FB592 |
| Violet | 자색 | 대림·사순 | #5E3F86 | #ECE5F4 | #B7A1DA |
| Rose | 장미색 (선택) | 대림 제3주일·사순 제4주일 | #A8506F | #F7E4EA | #E39AB3 |
| Gold | 백색(금색으로 표현) | 성탄·부활 시기, 주님·성모·성인 대축일 | #8A6A1F | #F4EBD2 | #D9B75F |
| Red | 홍색 | 주님 수난 성지 주일·성금요일·성령 강림·순교자 대축일·축일 (9/20 한국 순교자 대축일 포함) | #9E2F2F | #F6E1DE | #E08A80 |

- 시안의 Blue #3182F6은 흰 글자 대비 3.71:1이라 쓰지 않고 #1B64DA로 진하게 했다.
- 전례색 5종은 **전례일 배지에만** 쓴다(§3, §6-1). 테마 강조색이 되지 않는다.
- 전례의 "백색"은 흰 바탕 위에서 보이지 않으므로 짙은 금색으로 표현한다.
- 다크 모드용 container hex는 정의하지 않는다(§2-3).

### 2-3. accent 세트 — onAccent / onAccentContainer 정의 원칙
세트 = **accent / onAccent / accentContainer / onAccentContainer**. 새 hex를 만들지 않고 §2-1·§2-2의 값으로만 구성한다.

| 슬롯 | Light | Dark | 원칙 |
|---|---|---|---|
| accent | accent L | accent D | 채운 버튼, 선택 표시, 강조 아이콘·텍스트 |
| onAccent | paperRaised L (#FFFFFF) | paper D (#17171C) | accent 면 위의 텍스트·아이콘. 라이트는 흰색, 다크는 어두운 바탕색 |
| accentContainer | container L | paperRaised D (#212128) | 옅은 강조 면(선택된 칩, Secondary 버튼, 배지, 응답 상자). 다크에서는 밤 기도의 고요함을 위해 색 면을 깔지 않고 카드 면을 쓴다 — 그래서 다크에서는 윤곽을 더한다(§6) |
| onAccentContainer | ink L (#191F28) | accent D | container 위의 텍스트. 라이트에서 accent L을 쓰면 Rose·Gold가 4.5:1 미달(§2-4)이라 ink를 쓴다 |

- container는 배경과 거의 구분되지 않는다(container L vs paper 1.02–1.14:1). **선택 상태를 container 면만으로 표현하지 않는다** — 아이콘·텍스트를 함께 쓴다.
- 전용 다크 container hex가 필요해지면 대비 테스트를 통과한 값을 이 표에 추가한 뒤 쓴다.

### 2-4. 측정 대비 (WCAG 상대 휘도 공식)
값은 `ContrastMatrixTest`가 고정한다(2026-10-11).

**Neutrals — 텍스트/배경**
| 텍스트 | 모드 | on paper | on paperRaised | on paperSunken | 판정 |
|---|---|---|---|---|---|
| ink | L | 15.02 | 16.56 | 15.02 | 통과 |
| ink | D | 15.37 | 13.76 | 16.33 | 통과 |
| inkMuted | L | 6.45 | 7.11 | 6.45 | 통과 |
| inkMuted | D | 8.91 | 7.98 | 9.47 | 통과 |
| inkSubtle | L | 3.26 | 3.60 | 3.26 | **텍스트 미달** (비텍스트 3:1은 통과) |
| inkSubtle | D | 3.87 | 3.47 | 4.11 | **텍스트 미달** (비텍스트 3:1은 통과) |
| line | L | 1.12 | 1.23 | 1.12 | 장식 전용 |
| line | D | 1.33 | 1.19 | 1.41 | 장식 전용 |

**Accent 세트**
| Accent | onAccent / accent (L) | onAccentContainer / container (L) | accent 텍스트 / paper (L) | accent 텍스트 / paperSunken (L) | onAccent / accent (D) | accent 텍스트 / paperRaised (D) |
|---|---|---|---|---|---|---|
| Blue | 5.41 | 14.74 | 4.91 | 4.91 | 6.42 | 5.75 |
| Green | 6.32 | 14.00 | 5.73 | 5.73 | 7.59 | 6.80 |
| Violet | 8.30 | 13.47 | 7.52 | 7.52 | 7.76 | 6.95 |
| Rose | 5.20 | 13.60 | 4.71 | 4.71 | 8.11 | 7.27 |
| Gold | 5.05 | 13.93 | 4.58 | 4.58 | 9.26 | 8.29 |
| Red | 7.24 | 13.20 | 6.56 | 6.56 | 6.90 | 6.18 |

참고: accent L 텍스트를 container L 위에 쓰면 Rose 4.27, Gold 4.24로 미달 → onAccentContainer를 ink로 정한 이유. Blue는 4.82(계산값, 테스트로 고정하지 않음)라 Secondary 버튼·선택 칩·Accent 배지·quote 라벨처럼 Blue 글자를 Blue container 위에 쓰는 컴포넌트가 성립한다.

**측정에서 나온 사용 규칙**
- inkSubtle은 **비활성 상태와 비텍스트 경계**(3:1 이상)에만 쓴다. 의미를 전하는 힌트·안내 문구는 inkMuted를 쓴다.
- 비활성 컴포넌트의 텍스트는 WCAG 1.4.3의 대비 예외(비활성 UI 컴포넌트)에 해당해 inkSubtle을 쓸 수 있다(일반 지식). 그 밖의 텍스트는 모두 4.5:1 이상이다.
- accent 텍스트 on 라이트 paperSunken 금지 쌍은 없어졌다(라이트 paperSunken = paper, 모든 accent 4.58 이상).
- accent 텍스트를 accentContainer 위에 쓰는 컴포넌트는 테마 강조색(Blue)으로만 그린다. 전례색 배지는 onAccentContainer 글자를 쓴다(§6-1).
- line은 장식 구분선 전용이다. 상호작용 컴포넌트의 경계(토글 off 트랙, 입력창 테두리, 다크·고대비의 미선택 칩)는 inkSubtle 이상을 쓴다(비텍스트 대비 3:1 — L 3.26–3.60, D 3.47–4.11).

### 2-5. 대비 4.5:1 — 단위 테스트로 강제
`core:designsystem`의 `commonTest`에서 아래 조합을 모두 검사한다. 하나라도 실패하면 빌드가 실패한다.

| 대상 | 조합 | 기준 |
|---|---|---|
| Neutrals | ink, inkMuted × paper, paperRaised, paperSunken × L/D | ≥ 4.5 |
| Accent 세트 | accent 6종 × L/D: onAccent/accent, onAccentContainer/accentContainer | ≥ 4.5 |
| Accent 텍스트 | accent 6종 × L/D: accent/paper, accent/paperRaised | ≥ 4.5 |
| 비텍스트 경계 | inkSubtle × paper, paperRaised, paperSunken × L/D | ≥ 3.0 |
| 고대비 모드 | §2-6 매핑 후 위 조합 전부 | ≥ 4.5 / ≥ 3.0 |

- 대비 계산 함수(상대 휘도, (L1+0.05)/(L2+0.05))도 테스트 대상이다. 기준값으로 흑/백 = 21.0을 검증한다.
- 라이트 paperSunken 위 accent 텍스트가 모든 accent에서 4.5:1 이상인지도 검사한다(`accentTextPassesOnLightPaperSunken`, 2026-10-11 옛 금지 쌍 대체).

### 2-6. 고대비 모드 (F6)
기존 토큰을 한 단계씩 진하게 바꿔 끼운다. 새 hex는 없다.

| 역할 | 기본 | 고대비 |
|---|---|---|
| 보조 텍스트 | inkMuted | ink |
| 비활성·경계 | inkSubtle | inkMuted |
| 구분선 | line | inkSubtle |
| accent 세트 | 그대로 | 그대로 |

- 고대비에서는 카드에도 테두리(line = inkSubtle, 3:1)를 두어 면의 경계를 선으로 보인다(§5).
- 시스템의 대비 증가 설정(iOS 대비 증가 등)을 켜면 고대비 모드를 기본으로 켠다.

---

## 3. 전례색 규칙
> (2026-10-11 Serene Tech 개편) 전례색은 더 이상 앱 테마를 바꾸지 않는다. 앱 강조색은 항상 Blue(§2-2)이고, 전례색은 오늘 탭 전례일 머리의 **배지에만** 쓴다(§6-1). 사용자 설정 "테마 색 고정"과 등급별 테마 규칙(`themeAccent`)은 없앴다.

### 3-1. 전례색 → OratioAccent 매핑
| 전례색 (core:liturgy `LiturgicalColor`) | OratioAccent (core:designsystem) | 비고 |
|---|---|---|
| 녹색 | Green | |
| 자색 | Violet | |
| 장미색 | Rose | v0 엔진은 출력하지 않음(§3-2) |
| 백색 | Gold | 백색을 금색으로 표현 |
| 홍색 | Red | |

- 매핑은 `shared`의 함수 하나(`LiturgicalColor.toOratioAccent()`)가 맡는다. designsystem은 `LiturgicalColor`를 모르고, liturgy는 `OratioAccent`를 모른다([04-architecture.md](04-architecture.md) §2).
- 흑색(위령 미사 가능)·금색(장엄한 날 대체)은 v0 엔진 출력에 없다. 필요해지면 매핑을 이 표에 추가한다.

### 3-2. 장미색 — 선택, 기본은 자색
- 장미색은 전례 규범상 **선택** 사항이다(대림 제3주일·사순 제4주일).
- CBCK 2026 매일미사는 사순 제4주일을 [자]로 표기한다.
- → **엔진 기본값은 자색**. 장미색은 토큰만 준비해 둔다. v0에는 장미색 사용 설정이 없다.
- 예: 2026-12-13(대림 제3주일) → Violet.

### 3-3. 배지 색 = 그날의 전례색
- 배지는 그날의 전례색(기념일이면 기념일 색)을 그대로 보인다. 색 이름을 글자로 함께 쓴다("연중 시기 · 녹색").
- 배지 면 = 그 색의 accentContainer, 점 = accent, 글자 = onAccentContainer(§2-3 — 모든 전례색에서 4.5:1 이상).
- 예

  | 날짜 | 배지 |
  |---|---|
  | 2026-09-20 (주일, 한국 순교자 대축일) | 홍색 |
  | 2026-05-29 (연중 시기, 복자 윤지충 바오로와 동료 순교자 기념일) | 홍색 |
  | 2026-09-28 (연중 평일) | 녹색 |

- 2026-10-10까지는 "고정한 색 → 대축일·축일 색 → 시기 색" 순으로 테마 accent를 정했다(기념일은 시기 색 유지). 개편으로 없앴다.

### 3-4. 성월은 색이 아니라 문구
- 성월(3월 성 요셉, 5월 성모, 6월 예수 성심, 9월 순교자, 10월 묵주 기도, 11월 위령)은 **문구·추천 기도로만** 반영한다.
- 이유: 9월에 홍색을 쓰면 그날의 전례색(연중 녹색)으로 오해될 수 있다.

### 3-5. 전환 동작
- 강조색이 고정이라 날짜가 바뀌어도 테마 색 전환은 없다. 라이트·다크·고대비 전환은 `animateColorAsState`로 부드럽게 바꾼다(200–300ms, 동작 줄이기 설정 시 즉시 전환).
- Material You 동적 색은 쓰지 않는다.
- 위젯(P1)은 GlanceTheme/SwiftUI에서 같은 토큰 값을 별도로 쓴다.

---

## 4. 타이포그래피
> (2026-10-11 Serene Tech 개편) 기도문 명조(Noto Serif KR)를 빼고 모든 글을 Pretendard로 쓴다. 폰트 파일과 OFL 원문도 지웠다.

### 4-1. 서체
| 역할 | 서체 | 라이선스 | 비고 |
|---|---|---|---|
| 기도문·UI 모두 | **Pretendard** | OFL 1.1 | v1.3.9 · 2023-11 |

### 4-2. 스타일
| 스타일 | 서체 | 크기/행간(sp) | 용도 |
|---|---|---|---|
| prayerDisplay | SemiBold, 자간 −0.025em | 28/36 | 기도 제목, 전례일 머리 제목(1.0×) |
| prayerBody | Regular | 20/34 | 기도문 본문 |
| prayerResponse | SemiBold | 20/34 | 응답(계응) 구분, 인용 카드 본문 |
| rubric | Regular · inkMuted | 14/20 | 지시문 ("다 함께" 등) |
| titleLarge | SemiBold, 자간 −0.02em | 24/32 | 화면 제목 |
| titleMedium | SemiBold, 자간 −0.01em | 18/26 | 섹션·카드 제목 |
| bodyLarge / bodyMedium | Regular | 17/26 · 15/22 | UI 본문 |
| label / caption | SemiBold / Regular | 13/18 · 13/18 | 버튼·칩·배지 / 메타 (caption은 고령 사용자를 위해 12/16에서 키움) |

- 서체는 모두 Pretendard다. 제목 스타일만 자간을 좁히고 본문 자간은 0이다(KRDS).

- 기도문 본문에서 응답(계응)은 굵기(SemiBold)로 구분하고, 스크린 리더용으로 "응답" 의미를 semantics에 함께 둔다(색에만 의존하지 않음).
- F6의 명조/고딕 선택은 명조 서체를 빼면서 없어졌다(2026-10-11). 다시 넣을지는 따로 정한다([02-product.md](02-product.md) F6).

### 4-3. 기도문 배율 규칙
- **기도문 크기 = 시스템 글꼴 배율 × 앱 내 기도문 배율(0.9–2.0)**. 행간도 같은 비율로 키운다.
- **UI 텍스트는 시스템 배율만** 따른다.
- 적용 대상: prayerDisplay, prayerBody, prayerResponse, rubric(기도문 안의 지시문). 그 외 스타일은 제외.
- 배율은 `OratioTheme(prayerScale)`로 주입하고 모든 기도문 화면에 예외 없이 적용한다(기존 앱의 "일부 화면만 적용" 불만 대응).
- 최대 배율에서도 잘림·겹침이 없어야 한다: 고정 높이 금지, 텍스트 컨테이너는 내용에 맞춰 늘어난다.
- 기도문 배율이 1.5 이상이면 행간을 글자 크기의 1.5배까지 줄인다(`PrayerScale.TIGHT_LINE_FROM`·`TIGHT_LINE_RATIO`, 본문·응답 20/34 → 1.5배에서 30/45). 큰 글자에서는 넓은 행간이 오히려 읽기를 늦춘다(고령 독자 임계 크기 연구, KRDS 행간 150% 이상은 지킨다). 원래 1.5배보다 좁은 제목·지시문 행간은 그대로다(2026-10-10).
- 기도 상세 화면 아래에 떠 있는 막대(`OratioDock`, §6-20)의 "글자 작게·크게" 버튼(글자 라벨, 52dp)으로 이 배율(`prayerScalePercent`, 10%씩)을 바로 바꾼다. 앱 전체 설정이라 화면을 옮겨도 유지된다(경쟁 앱의 "넘기면 크기가 돌아감" 불만 대응).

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
| 자간 | 골격 검증 결과: U+2060 삽입 전후 자간·행간 차이가 Android(API 33)·iOS 시뮬레이터(18.5) 배율 100%·200%에서 보이지 않았다(§8, `core/designsystem/FONTS.md`). 당시 기도문 서체(Noto Serif KR, 2026-10-11 삭제)에는 U+2060 글리프가 없었다. 지금 서체 Pretendard에는 있다 |

**검증(골격 스파이크)**: iOS·Android에서 보정 전/후를 배율 100%·200%로 비교 → 보정 후 어절 단위 줄바꿈, 200%에서도 넘침 없음.

**대안**: 효과가 없으면 iOS만 네이티브 텍스트(UIKitView + hangulWordPriority)로 대체하는 안을 검토한다. 이 경우 스크롤 interop 이슈(CMP-10398)를 함께 확인한다. Android는 플랫폼 WordBreak 옵션 사용도 함께 비교한다.

**단위 테스트**: 어절 내부 삽입, 공백 보존, 멱등성, 빈 문자열, 혼합 문자(한글·숫자·라틴·문장부호), 원문 복원(U+2060 제거 시 원문과 동일). 테스트 문장은 직접 쓴 자리표시 문장만 쓴다.

### 4-5. 폰트 굵기·번들·용량
| 서체 | 번들 굵기 | 근거 |
|---|---|---|
| Pretendard | Regular, Medium, SemiBold (3종) | 본문·caption / 목록 제목 / 제목·label·응답 |

- 폰트는 **번들한다**. iOS 기본 폰트(FontFamily.Default)에서는 W500/W300 굵기가 무시되는 이슈가 있다(CMP-8542, 미해결). 굵기마다 별도 Font 항목으로 등록한다.
- 형식: TTF/OTF(Compose Resources는 TTF/OTF/TTC/variable을 전 플랫폼 지원, WOFF/WOFF2는 web·macOS만).
- 한글 폰트는 용량이 커서 굵기를 최소화한다. Pretendard는 RFN 때문에 서브셋하지 않는다(§8 구현 현황). 2026-10-11 전에는 서브셋한 Noto Serif KR 2종도 번들했다.
- 한글 폰트를 번들하면 localeList가 CJK 글리프 선택에 반영되지 않는 이슈(CMP-10337)의 영향도 피한다.

### 4-6. 그 밖의 CMP 텍스트 이슈
| 이슈 | 영향 | 대응 |
|---|---|---|
| CMP-10193 iOS '볼드체 텍스트' CJK 미적용 | 1.13.0-alpha01에서 수정 (1.12.1 포함 여부 미확인) | 시스템 볼드 설정 시 동작을 QA 항목에 넣는다 |
| CMP-10584 / CMP-10706 CJK 선택 | 길게 누르면 1글자만 선택(CMP-10706 미해결) | CBCK가 복사를 허락하기 전에는 기도문 복사·텍스트 선택을 제공하지 않는다([05-cbck-license-request.md](05-cbck-license-request.md) §4·§9-4). 허락되면 길게 눌러 선택하는 대신 "전체 복사" 버튼을 따로 두고 원문을 복사한다(§6-2) |
| Dynamic Type | 1.5.0부터 fontScale 지원, 1.13.0-alpha01 개선(#3306) | 최대 글자 크기에서 레이아웃 검증 |

---

## 5. Spacing · Shape · Elevation · Motion · Haptics
> (2026-10-11 Serene Tech 개편) 모서리를 키우고 카드 테두리를 없앴다. 화면 기본 세로 간격을 16에서 24로 넓혔다.

| 분류 | 값 | 규칙 |
|---|---|---|
| Spacing (4pt 그리드) | 4 · 8 · 12 · 16 · 20 · 24 · 32 · 48 | 20 = 화면 좌우 여백, 24(xl) = 화면 기본 세로 간격(`OratioScrollingScreen`) |
| Shape | small 8 / medium 16 / large 24 / pill | small = 작은 상자, medium = 버튼·카드 안의 묶음·응답 상자, large = 카드·시트·떠 있는 막대, pill = 칩·배지 |
| Elevation | 기본 0 | 카드는 회색 캔버스(paper) 위 흰 면(paperRaised)으로만 구별하고 **테두리가 없다**. 고대비에서만 1dp 테두리(line = inkSubtle). 다크에서 면이 비슷해지는 배지·칩·Secondary 버튼·응답 상자·떠 있는 막대는 윤곽을 더한다(§6). 그림자는 시트·다이얼로그·떠 있는 막대(§6-20)에만 |
| Motion | 200–300ms | 시스템의 "동작 줄이기" 설정을 존중(켜면 즉시 전환 또는 짧은 페이드) |
| Haptics (묵주) | 알 하나 = light, 한 단 완료 = medium, 전체 완료 = success 패턴, 한 알 되돌리기 = 따로(두 번 짧게) | shared `platform/Haptics`(AppGraph가 넣는 인터페이스): Android `Vibrator` + `VibrationEffect`(API 29+ 미리 정의된 효과, 26–28은 길이로 구분하는 원샷), iOS `UIImpactFeedbackGenerator`(light·medium)·`UINotificationFeedbackGenerator`(success, 되돌리기는 warning). `LocalHapticFeedback`은 쓰지 않는다 — 시스템 '터치 진동' 스위치를 따르고 연속 패턴을 못 낸다. Core Haptics도 쓰지 않는다. 상세 [04-architecture.md](04-architecture.md) §5-4 |

---

## 6. 컴포넌트 명세
> 모든 컴포넌트는 foundation 위에 직접 만들고 Material3를 쓰지 않는다.
> 공통: 터치 영역 48dp 이상 · 상태는 색 + 아이콘/텍스트로 표시 · 스크린 리더 라벨 필수 · 한국어 텍스트는 `OratioText`로 표시(§4-4) · 샘플 문장은 자체 작성.
> 보이는 기호(✓·−·+·색 견본)는 장식이다 — 스크린 리더에는 라벨·상태 설명만 간다(골격 카탈로그에서 기호까지 읽히던 문제, [06-skeleton-verification.md](06-skeleton-verification.md) §6-7).
>
> **구현 현황(P0)**: 6-1·6-4·6-5(F2)·6-6(F3, 달력 `MonthCalendar` 포함)·6-7·6-8·6-9·6-11·6-12·6-14, 6-16, 6-17을 `core:designsystem`의 `com.soo.oratio.core.designsystem.component` 패키지에 구현했다.
> 각 표의 **구현** 줄이 실제 시그니처와 명세와 달라진 점이다(이름은 코드가 정답). 테마 없이도(`OratioTheme` 밖, 시스템 글꼴) 기본값으로 그려진다.
> 6-2 PrayerText · 6-3 PrayerListItem도 구현했다(2026-10-10, 기도 탭 목록과 기도 상세). 6-19 OratioBadge · 6-20 OratioDock은 2026-10-11 Serene Tech 개편에서 더했고, 같은 개편에서 6-1·6-2·6-3·6-6·6-7·6-8·6-16·6-17·6-18의 모양을 바꿨다. 나머지(6-10 FontScaleSlider · 6-13 ShareCard · 6-15 Sheet)는 명세만 있다.

### 6-1. LiturgicalDayHeader
| 항목 | 내용 |
|---|---|
| 목적 | 오늘 화면 상단에서 오늘의 전례일을 알린다 (F1) |
| 주요 속성 | `seasonLabel`(예: 연중 시기), `dayLabel`(예: 연중 제26주간 월요일), `celebration`(전례일 이름, 선택), `rankLabel`(대축일/축일/기념일, 선택), `colorLabel`(그날의 전례색 이름, 예: 녹색 — 기념일이면 기념일 색), `colorAccent: OratioAccent`(배지 색 = 그날의 전례색, §3-3. 테마 강조색은 항상 Blue라 이것과 무관하다. 위젯 JSON의 `colorAccent`와 같은 값, [04-architecture.md](04-architecture.md) §5-3), `devotionNote`(성월 문구, 선택) |
| 상태 | 평일 / 전례일 있음(이름·등급 표시) / 대축일(등급 배지 "대축일"로 구별) |
| 접근성 | 한 덩어리로 읽히도록 semantics 병합, heading 역할. 배지의 색 점은 장식(별도 낭독 없음)이고 색 이름은 텍스트로 표시 |
| 구현 | `LiturgicalDayHeader(seasonLabel, colorLabel, colorAccent: OratioAccent, modifier, dayLabel = null, celebration = null, rankLabel = null, devotionNote = null, emphasis = LiturgicalDayEmphasis.Ordinary)` + 순수 함수 `liturgicalDayHeaderSpokenLabel(seasonLabel, colorLabel, dayLabel, celebration, rankLabel): String`. 줄 구성: 전례색 배지 + 등급 배지 → 제목 → 둘째 줄 → 성월 문구. **전례색 배지**(2026-10-11) = pill, 면 accentContainer · 8dp 점 accent · 글자 "시기 · 색"(label, onAccentContainer) — 모두 그날 전례색의 세트(`oratioColors(colorAccent, …)`)이고, 다크에서는 line 윤곽을 더한다. **등급 배지**(`rankLabel`) = pill, paperRaised(흰) 면 + label inkMuted — 회색 캔버스 위라 paperSunken이면 면이 보이지 않는다(다크 line 윤곽). 제목은 모든 강조에서 prayerDisplay를 1.0×로 고정한 28/36 — 헤더는 UI 텍스트라 기도문 배율은 적용하지 않는다. `LiturgicalDayEmphasis`: **Ordinary** = dayLabel이 제목, celebration은 둘째 줄(bodyLarge inkMuted) / **Celebration**·**Solemnity** = celebration이 제목, dayLabel이 둘째 줄(bodyMedium inkMuted). 대축일은 크기가 아니라 등급 배지로 구별한다. 낭독: 성월 문구를 뺀 전체가 heading 노드 하나(`clearAndSetSemantics { heading(); contentDescription }`), 내용 = 시기·색·dayLabel·celebration·rankLabel을 ", "로 이은 문장(빈 값 생략, U+2060 제거. 예: "연중 시기, 녹색, 연중 제26주간 월요일"). `devotionNote`는 heading에 넣지 않고 별도 텍스트 노드로 읽힌다 |

### 6-2. PrayerText
| 항목 | 내용 |
|---|---|
| 목적 | 기도문을 제목/본문/응답/지시문 블록으로 표시한다 |
| 주요 속성 | `blocks: List<PrayerBlock>`(종류: title, body, versicle(선창), response(응답), rubric(지시문)), 배율은 테마의 `prayerScale`에서 읽음. `fontChoice`(명조/고딕)는 명조를 빼면서 없앴다(2026-10-11, §4-2) |
| 상태 | 본문 있음 / 직접 옮긴 본문(글 아래에 원문 출처와 안내를 caption·inkMuted로 표시, 화면이 맡음) / 본문 없음(이름·분류만, 안내 문구 표시) |
| 복사 | **기본은 없음**(복사 버튼 숨김, 텍스트 선택 끔). 콘텐츠가 `licenseStatus = approved`이고 `copyAllowed = true`(CBCK 승인 범위에 복사 포함, [04-architecture.md](04-architecture.md) §6-1)일 때만 "전체 복사" 버튼을 보인다. 허락 여부는 05 §9-4에서 문의 중이다. 허락되면 원문(U+2060 제거)을 복사한다 |
| 접근성 | 표시 문자열에만 U+2060 적용, semantics(그리고 허락된 복사)에는 원문. 응답 블록은 "응답" 의미를 semantics에 포함. 텍스트 locale ko-KR 지정(CMP 1.12부터 VoiceOver LocaleList 지원) |
| 구현 | `PrayerText(blocks: List<PrayerTextBlock>, modifier = Modifier, responseLabel: String = "응답")` + `enum class PrayerTextBlockType { Title, Rubric, Versicle, Response, Together, Leader, Body }`, `data class PrayerTextBlock(type, text)`. **기도서 기호 + 글자 라벨(2026-10-10 개편, 고령 사용자 가독성 리서치 반영):** 선창·응답·함께·주송은 기도서 기호(○ ● ◎ ✠, Canvas로 직접 그림 — 서체마다 ◎·✠ 모양이 달라서)와 라벨 글자("○ 선창" "● 응답" "◎ 함께" "✠ 주송", label SemiBold)를 함께 보인다. 선창·주송 라벨은 accent 글자, 응답·함께 라벨은 accent로 채운 pill 안의 onAccent 글자다(2026-10-11). 기도서에서 십자 표시(╋·┼·✠)는 사제·주송자 부분이라 `Leader`로 통일했다(옛 `Sign`). 보통은 왼쪽 라벨 칸(최소 72dp) + 오른쪽 글 칸이라 줄이 바뀌어도 글 첫머리에 맞춘다. 실효 배율(시스템 글꼴 배율 × 기도문 배율)이 `STACKED_LABEL_SCALE`(1.5) 이상이면 라벨을 글 위 한 줄로 올린다(2.0배에서는 한 줄이 8자 남짓이라 라벨 칸이 글자를 빼앗는다). 응답·함께는 `accentContainer` 상자(medium 16dp 모서리, 위아래 12dp) + prayerResponse(굵게). 상자 윤곽(line)은 다크·고대비에서만 둔다, 선창·주송·본문은 prayerBody. 줄바꿈 없는 6자 이하 블록("아멘.")은 바탕을 글 길이만큼만 그린다. 화면 폭 때문에 꺾인 줄만 1em 들여 써 기도서의 줄 나눔과 구별한다(`OratioText(restLineIndent)` → 줄마다 `ParagraphStyle`; `TextIndent`만 주면 iOS Skia가 `\n` 뒤 새 줄까지 들여 쓴다, iOS 테스트 `restLineIndentSkipsHardLineBreaks`). 지시문은 짧은 강조색 선 + 강조색 SemiBold rubric. **행간**: 기도서 한 줄이 한 문단이라 `LineHeightStyle` 기본값(Trim.Both)이면 문단마다 위아래 여백이 잘려 행간이 사라진다. `hangingParagraphs`는 `LineHeightStyle(Center, Trim.None)`을 준다(2026-10-11, iOS 테스트 `prayerTextKeepsItsLineHeight`). 간격: 선창·응답이 이어지면 xs, 지시문 뒤 xs·앞 xl, 그 밖 lg — 모두 기도문 배율(1 미만은 1)을 곱한다. 보이는 기호·라벨은 스크린 리더에서 숨기고 글 노드에 `stateDescription = 라벨`(응답은 `responseLabel`). 색만이 아니라 기호·라벨 글자·굵기로도 구별한다. 배율은 `prayerScale`을 따른다(고정 높이 없음). `Column`이다(CMP-10735). 복사·선택·공유 없음. 본문 미승인 상태와 글자 작게·크게 막대(§6-20), 화면 켜짐 유지는 화면(`PrayerDetailScreen`)이 맡는다 |

### 6-3. PrayerListItem
| 항목 | 내용 |
|---|---|
| 목적 | 기도 목록의 한 줄 (기도 탭) |
| 주요 속성 | `title`, `subtitle`(분류·진행 상태, 선택), `leading`(아이콘, 선택), `trailing`(진행 표시·화살표), `onClick` |
| 상태 | 기본 / 눌림 / 진행 중(trailing에 일차 표시) / 비활성 |
| 접근성 | 줄 전체가 하나의 버튼. 라벨 = 제목 + 부제. 최소 높이 56dp, 시스템 최대 배율에서 줄 높이가 늘어남 |
| 구현 | `PrayerListItem(title, onClick, modifier = Modifier, subtitle: String? = null, leading: (@Composable () -> Unit)? = null, trailing: (@Composable () -> Unit)? = { › }, enabled = true, showDivider = true, onClickLabel: String? = null)`. 줄 전체가 `clickable(role = Button)` 하나, 높이 56dp 이상(위아래 12dp), 글은 bodyLarge Medium 제목 + bodyMedium inkMuted 부제(`OratioText`, 어절 줄바꿈). 기본 trailing `›`(inkSubtle)는 장식이라 낭독하지 않는다. `onClickLabel`은 글만으로 동작이 드러나지 않을 때(다른 앱으로 열기 등) 동작 설명으로 읽힌다(2026-10-11, 오늘 탭 바로가기). 비활성이면 글이 inkSubtle이고 눌러도 반응이 없다. 아래에 1dp `line` 구분선. 기도 탭 목록은 본문이 없는 기도에 부제 "본문은 준비 중이에요"를 글로 붙여 상태를 색에 기대지 않는다 |

### 6-4. TodayChecklistItem
| 항목 | 내용 |
|---|---|
| 목적 | 오늘의 기도 체크리스트 한 항목 (F1) |
| 주요 속성 | `label`(예: 삼종기도 / 부활 시기엔 부활 삼종기도), `timeLabel`(선택), `checked`, `onCheckedChange`, `detail`(예: 54일기도 12일째, 선택) |
| 상태 | 미완료 / 완료(체크 아이콘 + 텍스트 상태) / 예정(시각 전) |
| 접근성 | Checkbox 역할, 상태 "완료됨/완료 안 됨" 낭독. 체크 표시는 아이콘 모양으로도 구분 |
| 구현 | `TodayChecklistItem(label, checked, onCheckedChange, modifier, detail = null, timeLabel = null, enabled = true, checkedLabel = "완료됨", uncheckedLabel = "완료 안 됨")`. 줄 전체(≥ 48dp)가 `toggleable(Role.Checkbox)` + stateDescription. 완료 = accent 상자 + 체크 아이콘 + 보이는 `checkedLabel` 글자(낭독은 stateDescription 한 번뿐). 둘째 줄 = `timeLabel · detail`. 비활성은 inkSubtle. **'예정(시각 전)' 상태는 미룸**(시각 알림 F5와 함께) |

### 6-5. BeadCounter
| 항목 | 내용 |
|---|---|
| 목적 | 화면을 보지 않고 묵주알을 센다 (F2) |
| 주요 속성 | `mysteryLabel`, `decade`(1–5), `bead`(1–10), `onAdvance`, `onUndo`, `hapticsEnabled` |
| 상태 | 진행 중 / 한 단 완료 / 전체 완료 / 일시정지(이어하기 대기) |
| 동작 | 화면 전체가 탭 영역. 탭마다 light, 한 단 완료 medium, 전체 완료 success 햅틱. 진행 중 화면 꺼짐 방지 |
| 접근성 | 탭 영역 = "다음 알" 버튼, 진행 시 "2단 3번째 알"처럼 위치 안내(라이브 영역, Android 기도 화면은 알림 — TalkBack이 같은 노드의 잦은 변경을 거르므로). 되돌리기 버튼은 별도 48dp 이상. 동작 줄이기 시 알 애니메이션 생략 |
| 구현 | `BeadCounter(eyebrow, title, position, prayersLabel, prayers: List<String>, beads: List<BeadStripItem>, stateDescription, onAdvance, modifier, advanceLabel = "다음 알", advanceActionLabel = "다음 알로 넘기기", hint = null, announce = null, contentPadding = PaddingValues(0.dp))` + `BeadStripItem(shape: BeadShape, mark: BeadMark)`, `BeadShape { Cross, Large, Small, Medal }`, `BeadMark { Done, Current, Upcoming }`. 크기는 호출하는 쪽이 정한다(기도 화면은 남은 높이 전부). 위에서부터 eyebrow(label, inkMuted) → title(prayerDisplay) → position(titleMedium) → 이번 구역 알 줄(지금 알은 1.4배 + accentContainer 테, 지난 알은 accent 채움, 남은 알은 inkSubtle 테두리 — 색만이 아니라 크기·채움으로 구분) → prayersLabel(rubric) → 기도 이름(prayerBody, 한 줄에 하나) → hint. 낭독: 영역 전체가 Button 노드 하나(라벨 `advanceLabel`, `stateDescription`, Polite 라이브 영역, 동작 라벨 `advanceActionLabel`), 안쪽 글과 알 줄은 따로 읽히지 않는다. `announce`를 주면 라이브 영역 대신 바뀐 `stateDescription`마다(처음 값은 빼고) 그 함수로 알린다(Android 기도 화면, docs/09 §8). 내용이 넘칠 때만 스크롤 — 살짝 미끄러진 탭도 한 알로 센다. 누름 효과·애니메이션 없음(밤에 화면 전체가 번쩍이지 않게, 동작 줄이기에서 바꿀 것도 없음). 명세와 다른 점: 위치는 `decade`/`bead` 숫자 대신 표시·낭독 문자열로 받고, `onUndo`·`hapticsEnabled`·일시정지(이어하기 대기)는 화면과 ViewModel 몫이다 — 되돌리기는 기도 화면의 별도 48dp 버튼, 이어하기는 시작 화면의 카드 |

### 6-6. NovenaProgress
| 항목 | 내용 |
|---|---|
| 목적 | 54일·9일기도 진행을 칸으로 보여 준다 (F3) |
| 주요 속성 | `totalDays`(54 또는 9), `phaseBoundary`(청원/감사 경계, 54일이면 27), `days: List<DayState>`, `today`, `onDayClick` |
| 칸 상태 | 완료 / 보충 / 가져옴 / 미완료 / 예정 / 오늘 — 각각 색 + 아이콘(또는 무늬)으로 구분 |
| 접근성 | 칸마다 "12일차, 청원, 완료"처럼 낭독. 청원·감사 구간은 텍스트 라벨로 표시. 칸 최소 크기가 48dp 미만이면 달력 보기를 기본으로 하고 칸 보기는 요약용 |
| 구현 | `NovenaProgress(sections: List<NovenaCellSection>, selectedDay: Int?, onDayClick: (Int) -> Unit, modifier, openLabel = "자세히 보기")` — 구간(`NovenaCellSection(title, cells, supporting, spokenTitle)`: 청원 1–27·감사 28–54, 9일기도는 하나)을 기능이 만들어 넘긴다(디자인 시스템은 날짜를 모른다). 칸 `NovenaCell(day, dayLabel, markLabel, spokenLabel, mark, actions: List<NovenaCellAction>)` = 숫자 + 16dp 아이콘 + 상태 글자, 선택하면 ink 2dp 테두리. 상태 `enum class NovenaMark { Done, MadeUp, Imported, Missed, Today, Upcoming }` — 역할 색만: 완료 accent 채움·check, 보충 accentContainer + accent 2dp·history, 가져옴 paperSunken·download, 미완료 paper + inkSubtle 점선·remove, 오늘 paperRaised + accent 3dp·today, 예정 paperRaised·radio_button_unchecked(2026-10-11 paper에서 바꿈 — 라이트 paper = paperSunken이라 가져옴과 면이 같아졌다)(아이콘 출처 `ICONS.md` §5). 열 수 `novenaGridColumns(width, fontScale)` = 9(≥ 464dp)/6(≥ 308dp)/3, 글꼴 > 1.15배면 3, > 2.0배면 2 → **칸은 항상 48dp 이상**이라 명세의 '48dp 미만이면 달력 기본' 규칙은 필요 없다. 높이는 내용을 따른다(잘림 없음). `NovenaLegend(labels)`·`NovenaMarkBadge(mark, label)`. 달력은 `MonthCalendar(month: CalendarMonthModel, selectedKey, onSelect, modifier, openLabel, forceAgenda = false, actions: (key: Int) -> List<NovenaCellAction> = { emptyList() })` 한 달씩(제목 heading, 일요일 시작) — 화면이 지나는 달을 모두 쌓는다(달 넘기기 없음). 7열이 48dp에 못 미치거나(`monthGridFits`: (폭 + 24dp) / 7 ≥ 48dp, 좌우 여백으로 12dp씩 넘침) 글꼴 > 1.15배면 하루 한 줄 목록. 낭독: 칸 하나 = Button 노드 하나(`spokenLabel`, 예 "12일째, 7월 14일 화요일, 청원, 영광의 신비, 미완료", 선택 상태, 클릭 동작 "자세히 보기", 사용자 지정 동작 "그날 바쳤어요"·"오늘 보충했어요"·"기록 지우기" — 달력의 칸과 목록 줄도 `actions`로 같은 동작을 준다). 숫자·아이콘·글자는 따로 읽히지 않고, 구간 제목은 기호 없는 낭독문("청원, 1일째부터 27일째까지")의 heading. 달력은 기도에 든 날만 초점을 받고 요일 줄·다른 날짜는 낭독에서 뺀다. 테스트: `NovenaMarkContrastTest`(강조색 6종 × 라이트/다크 × 고대비: 글자 4.5:1, 아이콘·상태 테두리 3:1, 상태마다 아이콘·모양이 다름), `NovenaLayoutRulesTest`, iOS `NovenaComponentsSemanticsTest` |

### 6-7. OratioButton (Primary / Secondary / Text)
| 항목 | 내용 |
|---|---|
| 목적 | 주요·보조 동작 |
| 주요 속성 | `text`, `onClick`, `variant`, `leadingIcon`(선택), `enabled` |
| 변형 | Primary = accent 면 + onAccent 텍스트 / Secondary = accentContainer 면 + accent 텍스트 / Text = accent 텍스트만 |
| 상태 | 기본 / 눌림 / 비활성(paperSunken 면 + inkSubtle 텍스트 — 대비 예외, §2-4) / 진행 중 |
| 접근성 | 최소 높이 52dp(Text는 48dp), Button 역할, 비활성 상태 낭독 |
| 구현 | `enum class OratioButtonVariant { Primary, Secondary, Text }`, `OratioButton(text, onClick, modifier, variant = Primary, leadingIcon: OratioIcon? = null, trailingIcon: OratioIcon? = null, enabled = true, onClickLabel: String? = null)`. (2026-10-11) 높이 52dp 이상(Text는 48dp), 모양 medium(16), 테두리 없음, 글자 15sp SemiBold(bodyMedium SemiBold, 가운데), 좌우 여백 20dp(Text 12dp), 아이콘 18dp는 장식(낭독 없음). Secondary는 다크·고대비에서 inkSubtle 윤곽을 더한다(다크 accentContainer = paperRaised라 면이 보이지 않는다). 비활성 = paperSunken 면(Text는 면 없음) + inkSubtle 글자. `onClickLabel`은 글자만으로 동작이 드러나지 않을 때(다른 앱으로 열기 등) 동작 설명으로 읽힌다. Secondary는 accent 글자를 accentContainer 위에 쓰므로 Blue 테마에서만 쓴다(§2-4). 눌림은 foundation 기본 표시. **'진행 중' 상태는 미룸** |

### 6-8. OratioChip
| 항목 | 내용 |
|---|---|
| 목적 | 선택지 고르기(신비 선택, 영적 예물 항목 등) |
| 주요 속성 | `label`, `selected`, `onClick`, `icon`(선택) |
| 상태 | 미선택(paperRaised 면 + inkMuted 글자) / 선택(accentContainer + accent 글자 + 체크 아이콘) / 비활성 |
| 접근성 | 선택 상태를 체크 아이콘으로도 표시(container는 배경과 1.02–1.14:1이라 색만으로 구분 불가). 선택 상태 낭독. 높이 48dp 이상 |
| 구현 | `OratioChip(label, selected, onClick, modifier, swatch: Color? = null, enabled = true, role: Role = Role.RadioButton)`. 명세의 `icon` 대신 색 견본 `swatch`(장식 — 라벨이 색 이름을 말해야 한다). `Role.RadioButton`·`Role.Tab`이면 selectable(묶음에 `Modifier.selectableGroup()`은 호출 쪽), `Role.Checkbox`·`Role.Switch`면 toggleable(여러 개 고르기). (2026-10-11) 선택 = accentContainer 면 + accent 글자 + 체크 아이콘(장식), 미선택 = paperRaised 면 + inkMuted 글자(칩은 대개 회색 캔버스 위), pill 모양. 윤곽은 다크·고대비에서만(선택 accent, 미선택 inkSubtle). 카탈로그의 전례색 칩도 이 컴포넌트를 쓴다 |

### 6-9. OratioToggle
| 항목 | 내용 |
|---|---|
| 목적 | 설정 켜기/끄기 (알림, 고대비 등) |
| 주요 속성 | `checked`, `onCheckedChange`, `label`, `description`(선택) |
| 상태 | 켜짐(accent 트랙) / 꺼짐(inkSubtle 이상 경계) / 비활성 |
| 접근성 | 라벨과 스위치를 한 줄 전체로 묶어 탭 가능. 상태를 "켜짐/꺼짐" 텍스트로 명시 지정(CMP-10834: iOS VoiceOver 토글 off 미안내, 미해결) |
| 구현 | `OratioToggle(label, checked, onCheckedChange, modifier, description: String? = null, enabled = true)`. 줄 전체 `toggleable(Role.Switch)` + stateDescription "켜짐"/"꺼짐". 트랙 옆에 같은 글자를 보이게 쓰되(색·위치만으로 구분하지 않음) 낭독에서는 뺀다. 카탈로그의 표시 설정 토글도 이 컴포넌트를 쓴다 |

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
| 구현 | `OratioTopBar(title, modifier, onBack: (() -> Unit)? = null, backLabel = "뒤로", showDivider = false, windowInsets = WindowInsets.statusBars, actions: @Composable RowScope.() -> Unit = {})`. paper 면(인셋 아래까지), 최소 높이 56dp, 뒤로 버튼 48dp(Role.Button, contentDescription = `backLabel`, 화살표 아이콘은 장식). 스크롤 시 테두리는 호출 쪽이 `showDivider`로 정한다. `actions`에는 `OratioTopBarAction(icon, label, onClick)`(48dp, Role.Button, contentDescription = `label`, 아이콘은 장식)을 둔다. 뒤로 버튼도 같은 컴포넌트다. 예: 나 탭 오른쪽 위 설정 |

### 6-12. OratioBottomBar (4탭)
| 항목 | 내용 |
|---|---|
| 목적 | 오늘 / 기도 / 함께 / 나 탭 이동 |
| 주요 속성 | `items`(아이콘 + 라벨 4개), `selectedIndex`, `onSelect` |
| 상태 | 선택(accent 아이콘·라벨 + 표시 막대) / 미선택(inkMuted) |
| 접근성 | 라벨 항상 표시. Tab 역할·선택 상태·"4개 중 1번째"를 직접 지정(CMP-9822: TabRow semantics 누락, 미해결). 빨간 배지 없음 |
| 구현 | `class OratioBottomBarItem(label, icon: OratioIcon)`, `OratioBottomBar(items, selectedIndex, onSelect: (Int) -> Unit, modifier, windowInsets = WindowInsets.navigationBars)`. paperRaised 면 + 위 line 구분선, 탭 높이 ≥ 64dp. 선택 = 아이콘 위 accent 막대 + accent 아이콘·SemiBold 라벨(막대·굵기로도 구분), 미선택 = inkMuted. 행 = `selectableGroup()` + `CollectionInfo(1, n)`, 탭 = `selectable(Role.Tab)` + `CollectionItemInfo(0, 1, i, 1)`, 아이콘은 장식. 이미 선택된 탭을 눌러도 `onSelect`가 불린다(루트로 돌아가기는 호출 쪽). 참고: Android 접근성 트리는 선택된 탭에 클릭 동작을 주지 않는다(Compose 기본 동작 — TalkBack으로는 현재 탭 재선택 불가) |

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
| 구현 | `EmptyState(title, message, modifier, action: (@Composable () -> Unit)? = null)`. 가운데 정렬, 제목 titleMedium(heading), 문구 bodyMedium inkMuted, `action`은 보통 Secondary `OratioButton`. **`illustration`은 미룸** |

### 6-15. Sheet
| 항목 | 내용 |
|---|---|
| 목적 | 하단 시트(선택지, 입력, 확인) |
| 주요 속성 | `title`, `content`, `onDismiss`, `dismissible` |
| 상태 | 열림 / 닫힘 / 입력 중 |
| 모양 | shape large 24, paperRaised 면, 그림자 허용, 배경 스크림 |
| 접근성 | 닫기 버튼을 따로 둔다(끌어 내리기만으로 닫지 않음). 열릴 때 포커스가 시트로 이동, 닫힐 때 원래 위치로 복귀(CMP-9333: 다이얼로그 후 포커스 점프, 미해결 → QA). 시트 안 한글 입력 회귀 테스트(CMP-10455: marked text 중 Dialog/BottomSheet 크래시, 2026-07 수정) |

### 6-16. 기본 부품 — OratioCard · OratioSectionHeader · OratioIcon (P0 추가)
| 항목 | 내용 |
|---|---|
| OratioCard | `OratioCard(modifier, content: @Composable ColumnScope.() -> Unit)` — (2026-10-11) paperRaised, large(24) 모양, 테두리 없음(고대비에서만 line 1dp, 그림자 없음, §5), 안쪽 여백 20dp, 자식 간격 12dp. 면은 `Modifier.oratioCardSurface()`로 따로 쓸 수 있다(카드 틀을 직접 짜는 `OratioQuoteCard`·`OratioDock`이 쓴다). 폭을 스스로 채우지 않는다(전폭이면 `Modifier.fillMaxWidth()`). 클릭 불가 — 동작은 안에 버튼으로 |
| OratioSectionHeader | `OratioSectionHeader(title, modifier, supporting: String? = null)` — 제목 titleMedium(heading), 보조 줄 bodyMedium inkMuted |
| OratioIcon | `enum class OratioIcon { Today, Pray, Together, Me, Check, OpenExternal, Back }`, `OratioIconImage(icon, contentDescription: String?, modifier, tint = Color.Unspecified /* → ink */, size: Dp = 24.dp)`. Material Symbols Outlined 24(Apache-2.0)를 Compose XML 벡터로 변환해 `composeResources/drawable`에 번들(출처·변환: `core/designsystem/ICONS.md`). `contentDescription = null`이면 semantics 노드가 없다(장식). 크기는 dp 고정이라 시스템 글꼴 배율을 따르지 않는다 |
| 라이선스 | `suspend fun readIconLicense(): String` — 번들 Apache-2.0 원문(`files/licenses/MaterialSymbols-Apache-2.0.txt`), 오픈소스 라이선스 화면용 |

### 6-17. 화면 틀과 묶음 — OratioScrollingScreen · OratioFeatureCard · OratioSection · OratioChipGroup · 입력 칸 (2026-10-05 §9 적용으로 `shared`에서 옮김)
| 항목 | 내용 |
|---|---|
| OratioScrollingScreen | `OratioScrollingScreen(title, modifier, onBack: (() -> Unit)? = null, verticalSpacing: Dp = xl, actions: @Composable RowScope.() -> Unit = {}, bottomBar: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit)` — 모든 화면의 틀. 기본 세로 간격 24dp(2026-10-11, 16에서 넓힘). `bottomBar`는 스크롤 아래에 고정되는 막대 자리다(예: 기도 상세의 `OratioDock`, 2026-10-11). `OratioTopBar`(상태 막대 여백 포함) 아래 세로 스크롤 `Column`(화면 가로 여백, 종이 배경). 스크롤하면 막대 밑에 구분선이 생긴다. 아래쪽 여백은 탭 막대 몫이라 채우지 않는다. `LazyColumn`이 아니라 `Column`이다(iOS VoiceOver가 너무 많이 읽음, CMP-10735). **자판**: 스크롤 영역이 자판 위(`WindowInsetsRulers.Ime`)에서 끝나 양식 끝의 버튼까지 스크롤할 수 있고, 자판에 가린 칸은 위로 스크롤된다. 아무것도 받지 않는 곳(제목·빈 곳)을 누르면 포커스가 풀려 자판이 닫힌다(iOS 숫자판엔 닫기 키가 없다). 두 플랫폼 모두 자판을 화면에 맡긴다(Android `adjustResize`, iOS `OnFocusBehavior.DoNothing`) |
| OratioFeatureCard | `OratioFeatureCard(title, description, actionLabel, onAction, modifier, status: @Composable ColumnScope.() -> Unit = {})` — 기능 진입 카드. 이름(titleMedium, heading — 스크린 리더가 카드 사이를 건너뛴다)·설명(bodyMedium inkMuted)·`status`(진행 상태 등, 선택)·전폭 `OratioButton` 하나. 폭을 스스로 채운다. 기도 탭 홈의 F2·F3 카드가 쓴다 |
| OratioSection | `OratioSection(title, modifier, supporting: String? = null, spacing: Dp = sm, content: @Composable ColumnScope.() -> Unit)` — `OratioSectionHeader` 아래에 내용을 `spacing` 간격으로 쌓은 묶음. 전폭 |
| OratioChipGroup | `OratioChipGroup(modifier, content)` — `OratioChip`(기본 `Role.RadioButton`)을 감싸는 `FlowRow` + `selectableGroup()`. 큰 글자에서 줄이 바뀌고, 스크린 리더는 하나 고르기 묶음으로 읽는다. 간격 xs |
| OratioNumberField | `OratioNumberField(state: TextFieldState, label, modifier, maxDigits = 2)` — 숫자 전용(IME가 조합하지 않는 값), 숫자 키보드, 폭 72dp·높이 48dp 이상. `label`이 스크린 리더가 읽는 이름이다(iOS VoiceOver가 Compose 입력 칸을 못 읽을 수 있음, CMP-10207). 완료 키(Android)는 포커스를 푼다 |
| OratioTextArea | `OratioTextArea(state, label, placeholder, maxChars, minLines, modifier)` — 여러 줄 입력, 최대 `maxChars`자, 비었을 때 `placeholder`(inkMuted). 윤곽선 inkSubtle(조작 경계 3:1)·paperRaised 면 |
| 도메인 | 모두 기능·도메인 타입을 모른다. 문구와 한도는 호출하는 기능이 넘긴다(예: 54일기도의 `IntentionField`는 지향 메모 문구·글자 수를 넘기는 얇은 래퍼) |

---

### 6-18. OratioQuoteCard (2026-10-10)
| 항목 | 내용 |
|---|---|
| 목적 | 짧은 인용문 한 줄과 출처(오늘 탭 "오늘의 한 말씀") |
| 구현 | `OratioQuoteCard(text, source, modifier, label: String? = null)` — (2026-10-11) `OratioCard`와 같은 면(`oratioCardSurface`, 여백 20dp, 간격 12dp) 안에 label(label, accent) → 본문(prayerResponse, 기도문 배율 따름) → 1dp line 구분선 → 출처(caption, inkMuted). 개편 전의 전례색 빛 번짐(`backgroundSeed`)은 시안의 "장식 없는 면"을 따라 없앴고, 그 대비 테스트(`QuoteGlowContrastTest`)도 지웠다 |
| 접근성 | 카드 전체를 한 노드로 묶어 라벨·본문·출처를 한 번에 읽는다 |

### 6-19. OratioBadge (2026-10-11)
| 항목 | 내용 |
|---|---|
| 목적 | 짧은 상태·분류 글(오늘의 기도 "n/m 완료", 기도 상세의 분류) |
| 구현 | `enum class OratioBadgeTone { Accent, Neutral }`, `OratioBadge(text, modifier, tone = Accent)` — pill, 글자 label 스타일, 좌우 10dp·위아래 4dp. **Accent** = accentContainer 면 + accent 글자(긍정 상태 — Blue 테마 전용, 4.82:1, `ContrastMatrixTest.blueAccentTextOnItsContainerMeets4_5`) / **Neutral** = paperRaised(흰) 면 + inkMuted 글자(중립 정보, 회색 캔버스 위에 놓인다). 다크·고대비에서는 면이 카드와 비슷해지므로 line 윤곽을 더한다 |
| 접근성 | 누를 수 없다. 상태를 글자로만 말한다(색에 기대지 않음). 글은 그대로 낭독된다 |

### 6-20. OratioDock (2026-10-11)
| 항목 | 내용 |
|---|---|
| 목적 | 화면 아래에 떠 있는 막대. 기도하는 동안 손이 닿는 곳에 자주 쓰는 조작을 둔다(기도 상세의 글자 작게·크게) |
| 구현 | `OratioDock(modifier, content: @Composable RowScope.() -> Unit)` — 전폭, 바깥 여백 좌우 16dp·위아래 8dp, `oratioCardSurface()`(흰 면, large 24dp 모서리, 고대비 테두리) + 옅은 그림자(12dp, ink α 0.06). 다크에서는 그림자가 보이지 않으므로 line 윤곽을 더한다. 안쪽 여백 8dp, 자식은 가운데 정렬·8dp 간격. `OratioScrollingScreen(bottomBar = { OratioDock { … } })`로 스크롤 아래에 고정한다 |
| 접근성 | 막대 자체는 노드가 아니다. 안의 버튼(52dp 이상)이 각자 라벨·역할을 갖는다 |

### 6-21. OratioStepButton · OratioTimeStepper (2026-11-21, F5)
| 항목 | 내용 |
|---|---|
| 목적 | 자판 없이 값을 한 단계씩 맞춘다. 54일기도의 일차 입력과 알림 시각 입력이 쓴다 |
| 구현 | `OratioStepButton(symbol, description, onClick, modifier, enabled = true)` — 최소 48dp 정사각형, 테두리 inkSubtle, 기호는 accent(비활성이면 inkSubtle). `OratioTimeStepper(label, minutesOfDay, onMinutesOfDayChange, modifier, enabled = true)` — "오후 8시 30분" 한 줄(titleMedium) 아래에 "시 [−][+]"와 "분 [−][+]"를 `FlowRow`로 둔다. 시는 한 시간씩(23시 다음은 0시), 분은 5분씩(55분 다음은 같은 시의 0분, 시는 그대로). 하루 안의 분(0..1439)만 받아 도메인 타입을 모른다. 시각 표기 `formatKoreanTime`: 0분이면 "오후 8시", 0시는 "오전 12시", 12시는 "오후 12시" |
| 접근성 | 기호는 낭독에서 빠지고 버튼은 설명만 읽는다: 단계 버튼은 "묵주기도 알림 시각 시 줄이기"처럼 라벨을 붙인다(한 화면에 시각 입력이 여럿일 수 있다). 값 노드는 "라벨 + 시각"으로 읽히고 바뀔 때마다 다시 읽힌다(Polite). 글자가 커지면 줄이 바뀐다. 비활성이면 `disabled`로 낭독된다 |
| 메모 | 카탈로그의 `Stepper`(글자 배율 시연)는 배경이 있는 다른 모양이라 이 버튼으로 바꾸지 않았다(디버그 화면 전용) |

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
| 의존 | Compose runtime/foundation/ui/resources만. Material3 없음 (테스트: kotlin-test, iOS 테스트만 compose ui-test) |
| 폰트 | composeResources/font 에 Pretendard 3종(2026-10-11 Noto Serif KR 2종 삭제) |
| 아이콘 | composeResources/drawable 에 Material Symbols 11종 — `OratioIcon` 7종 + 54일·9일기도 상태 전용 4종(`NovenaMark`, ICONS.md §5). Apache-2.0, 원문 동봉 — `core/designsystem/ICONS.md` |
| 컴포넌트 | `component` 패키지 — §6 각 표의 **구현** 줄과 §6-16 |
| 테스트 | `commonTest`(Android host + iOS 시뮬레이터): 대비 4.5:1(§2-5), U+2060 유틸(§4-4), 헤더 낭독 문장. `iosTest`(iOS 시뮬레이터, `runComposeUiTest`): 컴포넌트 시맨틱스 — 역할·상태 설명·heading·병합 라벨·✓/−/+ 미낭독·48dp — 와 카탈로그의 기호 미낭독. Compose UI 테스트는 Android에서 기기 테스트가 필요해 host 테스트(`withHostTest`)에는 넣지 않는다. 모두 `./gradlew :core:designsystem:allTests` |
| Preview | `OratioPreview(accent, darkTheme, highContrast) { … }` — 모든 `@Preview`의 틀(테마 + 종이 배경, 애니메이션 없음). `@Preview`는 commonMain의 `androidx.compose.ui.tooling.preview.Preview`(`org.jetbrains.compose.ui:ui-tooling-preview`, 이 모듈이 `api`로 노출). 렌더링용 `ui-tooling`은 `androidRuntimeClasspath`에만 있어 앱에 들어가지 않는다. 규칙은 §9 |
| 카탈로그 | 강조색 전환(Blue 앱 강조색 + 전례색 5종, 라벨 포함), 라이트/다크, 기도문 배율 0.9–2.0, 타이포 견본, 줄바꿈 보정 전/후 비교, **'컴포넌트' 섹션**(§6 구현 컴포넌트 전부를 현재 테마로 — 체크·토글·칩·탭·버튼이 실제로 동작). 샘플 문장은 직접 쓴 자리표시 텍스트만(CBCK 본문 금지). 검증용 하네스이며 제품 화면이 아니다 |

**구현 현황** — `core:designsystem` commonMain(패키지 `com.soo.oratio.core.designsystem`, 컴포넌트는 하위 패키지 `component`)의 공개 API. 이름은 코드가 정답이고, 이 표는 찾아보기용이다.

| API | 내용 |
|---|---|
| `OratioTheme(accent: OratioAccent = Blue, darkTheme = isSystemInDarkTheme(), highContrast = false, prayerScale = PrayerScale.DEFAULT, reduceMotion = false, content)` | 테마 루트. `highContrast`는 §2-6, `prayerScale`은 `PrayerScale.coerce`로 0.9–2.0에 맞춘다, 앱은 accent를 넘기지 않아 항상 Blue다(다른 값은 카탈로그·미리보기용), `reduceMotion = true`면 색을 애니메이션 없이 즉시 바꾼다(아니면 `OratioMotion.THEME_TRANSITION_MILLIS`) |
| `object OratioTheme { colors; typography; spacing; shapes; prayerScale }` | 가장 가까운 `OratioTheme`이 제공한 값 |
| `enum class OratioAccent { Blue, Green, Violet, Rose, Gold, Red }` | 시각적 accent 세트(§2-2). Blue = 앱 강조색, 나머지 = 전례색 배지. 전례색 → accent 매핑은 `shared`(§3-1) |
| `OratioColors` / `oratioColors(accent, darkTheme, highContrast = false)` | 색 **역할**(paper, paperRaised, paperSunken, line, ink, inkMuted, inkSubtle, accent, onAccent, accentContainer, onAccentContainer, isDark, isHighContrast). 고대비에서는 neutral 역할에 한 단계 진한 토큰이 들어간다 |
| `OratioTypography` | prayerDisplay, prayerBody, prayerResponse, rubric, titleLarge, titleMedium, bodyLarge, bodyMedium, label, caption(§4-2). 모두 Pretendard·ko-KR, 기도문 스타일 4종(prayer* 3종 + rubric)만 `prayerScale` 적용 |
| `object PrayerScale { MIN 0.9, MAX 2.0, DEFAULT 1.0, STEP 0.1, coerce() }` | §4-3 기도문 배율 |
| `OratioSpacing` · `OratioShapes` · `OratioElevation` · `OratioMotion` | §5 값 |
| `relativeLuminance(color)` · `contrastRatio(a, b)` | §2-4·§2-5 WCAG 대비 계산(대비 테스트와 카탈로그의 측정 표시가 `contrastRatio`를 쓴다) |
| `object KoreanLineBreak { WORD_JOINER; insertWordJoiners(text); removeWordJoiners(text) }` | §4-4 U+2060 유틸 |
| `OratioText(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified, maxLines: Int = Int.MAX_VALUE, overflow: TextOverflow = TextOverflow.Clip, keepKoreanWords: Boolean = true)` | `BasicText` 래퍼 — 표시 문자열에 `KoreanLineBreak.insertWordJoiners`를 적용하고, semantics(그리고 허락된 복사)에는 원문을 둔다. 모든 한국어 표시 텍스트의 기본 진입점(§4-4 적용 범위) |
| `DesignCatalog(initialAccent: OratioAccent, modifier)` | 검증용 카탈로그. 자기 `OratioTheme`과 상태를 갖고, 배경을 칠하고 `safeDrawingPadding`을 직접 적용한다. 칩·토글은 `OratioChip`·`OratioToggle`을 쓰고, '컴포넌트' 섹션이 있다 |
| `component.*` (P0) | `PrayerText` · `PrayerTextBlock` · `PrayerTextBlockType` · `PrayerListItem` · `OratioBadge` · `OratioBadgeTone` · `OratioDock` · `oratioCardSurface` · `OratioQuoteCard` · `LiturgicalDayHeader` · `LiturgicalDayEmphasis` · `liturgicalDayHeaderSpokenLabel` · `TodayChecklistItem` · `OratioBottomBar` · `OratioBottomBarItem` · `OratioTopBar` · `OratioButton` · `OratioButtonVariant` · `OratioToggle` · `OratioChip` · `OratioCard` · `OratioSectionHeader` · `OratioScrollingScreen` · `OratioFeatureCard` · `OratioSection` · `OratioChipGroup` · `OratioNumberField` · `OratioTextArea` · `EmptyState` · `OratioIcon` · `OratioIconImage` · `readIconLicense`, F2 `BeadCounter` · `BeadStripItem` · `BeadShape` · `BeadMark`, F3 `NovenaProgress` · `NovenaCellSection` · `NovenaCell` · `NovenaCellAction` · `NovenaMark` · `NovenaLegend` · `NovenaMarkBadge` · `novenaGridColumns` · `MonthCalendar` · `CalendarMonthModel` · `CalendarDay` · `CalendarAgendaRow` · `monthGridFits` — 시그니처는 §6 각 표의 **구현** 줄과 §6-16 |
| `OratioPreview(accent: OratioAccent = Blue, darkTheme = false, highContrast = false, content)` | `@Preview`용 틀 — `OratioTheme(reduceMotion = true)` + paper 배경(§9) |
| `FontLicense` / `suspend fun readFontLicenses()` | 번들 폰트 OFL 원문(`composeResources/files/licenses/`)을 읽는다(오픈소스 라이선스 화면용) |

폰트(상세: `core/designsystem/FONTS.md`)
- Noto Serif KR Regular·SemiBold(한글 중심 서브셋, 굵기당 약 4 MB)는 2026-10-11 Serene Tech 개편에서 폰트 파일·OFL 원문과 함께 지웠다. 출처 기록은 FONTS.md에 남긴다.
- Pretendard v1.3.9 Regular·Medium·SemiBold — **원본 그대로**(RFN "Pretendard"라 서브셋하면 이름을 바꿔야 하므로 수정하지 않음). 굵기당 약 1.57 MB.
- 번들 합계 12,774,232 B(APK 안 압축 9,033,775 B). debug APK 9,486,121 B → 18,591,992 B, iOS debug .app 약 41 MB → 54,272 KB(`du -sk`). 이 값은 Noto Serif KR을 포함한 골격 당시 측정이다. 삭제 뒤에는 다시 재지 않았다.
- 없는 글리프: ✠(U+2720)는 Pretendard에 없어 대체 폰트로 표시된다(기도문의 ✠ 기호는 Canvas로 직접 그린다, §6-2). U+2060·℟·℣이 없던 것은 삭제한 Noto Serif KR 이야기다.

## 9. 화면·컴포넌트 작성 규칙 (2026-10-05)
> 저장소 루트의 `CLAUDE.md` "Compose UI 규칙"과 같은 내용이다. 둘 중 하나를 고치면 다른 쪽도 고친다.

### 9-1. 컴포넌트는 어디에 두나
| 종류 | 위치 | 예 |
|---|---|---|
| 두 곳 이상에서 쓰거나 특정 기능을 모르는 UI(카드·버튼·화면 틀·입력·진행 표시·빈 상태) | `core/designsystem/.../component/` + 카탈로그 예시(`CatalogComponents.kt`) + §6 명세 | `OratioCard`, `BeadCounter`, `NovenaProgress` |
| 한 기능의 화면과, 그 기능의 도메인 타입을 받는 조각 | `shared/.../feature/<기능>/` | `TodayScreen`, `MissedDaysCard(novena)` |
| ViewModel·AppGraph·내비게이션 연결 | `shared/.../feature/<기능>/`의 `XxxRoute` (화면은 `XxxScreen(state, onIntent)`, docs/04 §2-7) | `TodayRoute` |

- 기능 패키지에 만든 조각을 다른 기능이 쓰게 되면 그때 디자인 시스템으로 옮긴다. 기능의 도메인 타입 대신 표시용 값(문자열·상태 enum)을 받게 바꾼다.
- 디자인 시스템 컴포넌트는 `shared`·`core:liturgy`·`core:data`를 모른다(docs/04 §2-3).

### 9-2. Preview
- 모든 화면(`XxxScreen`)과 컴포넌트는 같은 파일 아래쪽에 `private` Preview를 둔다.
  ```kotlin
  @Preview
  @Composable
  private fun TodayScreenPreview() = OratioPreview {
      TodayScreen(previewState(LocalDate(2026, 10, 3)), onIntent = {})
  }
  ```
- 주요 상태를 하나씩 보여 준다(빈 상태·내용 있음·완료, 라이트·다크(`OratioPreview(darkTheme = true)`), 필요하면 고대비·큰 글자(`@Preview(fontScale = 2f)`)).
- 화면 상태는 순수 함수가 있으면 그것으로 만든다(예: `buildTodayUiState` + 고정 날짜 — 실제 전례력 엔진 결과). 가짜 값은 직접 쓴 자리표시 문장만(CBCK 본문 금지).
- ViewModel·저장소·네트워크·`AppGraph`를 부르지 않는다. `onIntent`와 콜백은 빈 람다(`onIntent = {}`).
- 렌더링: Android Studio(Android 대상). iOS 화면은 시뮬레이터와 `iosTest`의 `runComposeUiTest`로 확인한다.

### 9-3. 적용 현황
- 이 규칙은 2026-10-05에 정했고, 같은 날 기존 코드에 적용했다.
  - 옮긴 컴포넌트: `app/ScrollingScreen` → `OratioScrollingScreen`, `feature/pray/PrayFeatureCard` → `OratioFeatureCard`(§6-17). 두 기능 화면(`me`·`novena`)에 같은 모양이 따로 있던 `Section`·`ChipRow`는 `OratioSection`·`OratioChipGroup`, 도메인 타입을 모르는 `NumberField`와 지향 메모 입력 칸의 틀은 `OratioNumberField`·`OratioTextArea`로 옮겼다.
  - 남긴 것(기능 전용): `MissedDaysCard`(54일기도 `MissedPrompt`), `TodayNovenaSectionView`, `StepButton`(54일기도 양식의 ± 버튼 — 한 기능에서만 쓴다), `DevotionCard`·`LinkFailureCard`(오늘), `PrayedCard`(묵주기도). 다른 기능이 쓰게 되면 그때 옮긴다(§9-1).
  - 화면 상태 구조(2026-10-10): 모든 화면이 `XxxScreen(state, onIntent)`다. 이전의 `XxxActions`·콜백 목록과 `previewActions`는 없앴고 Preview는 `onIntent = {}`를 넘긴다(docs/04 §2-7).
  - `@Preview`: `core:designsystem`의 모든 컴포넌트와 `shared/feature`의 모든 화면(`XxxScreen`)에 같은 파일 아래쪽 `private` Preview를 달았다. 상태를 `Route`와 `Screen`으로 나누지 않았던 화면(기도 홈, 라이선스, 묵주기도 홈 카드)은 나눴다.
