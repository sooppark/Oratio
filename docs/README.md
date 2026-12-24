# Oratio 문서

> 목적: Oratio(한국 천주교 기도 앱, KMP) POC 문서의 목차와 읽는 순서를 안내한다.
> 기준일 2026-09-28 리서치 / 2026-10-02 작성

## 문서 목록
| 파일 | 내용 | 주 독자 |
|---|---|---|
| [01-research.md](01-research.md) | 국내 앱 지표·기능 매트릭스·리뷰 원문, 반복 불만 12·기회 14, 해외 벤치마크, 한국어 지원, 라이선스, 인구통계, WYD, 출처 전체 | 기획·판단 근거 |
| [02-product.md](02-product.md) | 포지셔닝, 페르소나, 차별화 축, 하지 않을 것, 정보 구조, P0 F1–F8 수용 기준, P1/P2, 검증 설계(H1–H6), 로드맵, 리스크, 병행 트랙 | 기획·구현·QA |
| [03-design-system.md](03-design-system.md) | 원칙, 색 토큰·측정 대비, 전례 테마 규칙, 타이포·한국어 줄바꿈, 컴포넌트 15종 명세, 접근성 기준 | 디자인·구현 |
| [04-architecture.md](04-architecture.md) | 툴체인, 모듈 구조, 라이브러리, 플랫폼 연동(알림·오디오·위젯), 데이터·프라이버시, 전례력 엔진 명세와 테스트 케이스, 기도 구조 데이터 | 구현 |
| [05-cbck-license-request.md](05-cbck-license-request.md) | CBCK 저작권 사용 승인 신청서 **초안(제출 전 사용자 검토 필요)** | 사용자(제출) |
| [06-skeleton-verification.md](06-skeleton-verification.md) | 골격 검증 결과([04-architecture.md](04-architecture.md) §11 표: 단위 테스트, Android·iOS 빌드·실행과 스크린샷, 한글 줄바꿈, 폰트, 테마, 접근성, 앱 크기) | 구현·QA |
| [07-liturgical-calendar-review.md](07-liturgical-calendar-review.md) | 전례력 검수 — 한국어 축일·성인 이름·제목 형식·한국 고유 규칙 초안(**사람이 매일미사와 대조 필요**, 끝나야 출시 게이트 통과), 임시 규칙 §F | 사용자·지도 신부 |
| [08-f1-verification.md](08-f1-verification.md) | F1 오늘 검증 기록([02-product.md](02-product.md) §8-2 수용 기준: Android·iOS, 03:00 경계, 큰 글자, 스크린 리더, 스크린샷 `assets/f1/`) | 구현·QA |
| [09-f2-verification.md](09-f2-verification.md) | F2 묵주기도 검증 기록([02-product.md](02-product.md) §8-3 수용 기준: Android API 33·29 에뮬레이터, iOS 시뮬레이터, 실행한 명령·결과·스크린샷 `assets/f2/`, 기기 검증 지적 수정 후 재확인 §8) | 구현·QA |
| [10-f3-verification.md](10-f3-verification.md) | F3 54일·9일기도 검증 기록([02-product.md](02-product.md) §8-4 수용 기준: Room 1 → 2 업그레이드, Android API 36 에뮬레이터, iOS 시뮬레이터, 스크린샷 `assets/f3/`, 기기 검증 지적 수정 후 재확인 §8) | 구현·QA |
| [11-f5-verification.md](11-f5-verification.md) | F5 알림 검증 기록([02-product.md](02-product.md) §8-6 수용 기준·임시 규칙 P1–P15: Android API 36·29 에뮬레이터(권한 흐름, 알람 하나, 콜드 스타트 알림, 재부팅, 깊은 Doze), iOS 시뮬레이터(임시 XCUITest로 권한 창·대기 목록), 스크린샷 `assets/f5/`, 발견한 문제와 사람이 해야 할 확인) | 구현·QA |
| [12-prayer-texts-verification.md](12-prayer-texts-verification.md) | 직접 옮긴 기도문 본문 15개의 원문(라틴어·포르투갈어)과 검증 기록(Galaxy Z Fold7 실기기, 스크린샷 `assets/prayer-texts/`), 지도 신부가 검수할 항목 | 사용자·지도 신부·QA |

## 읽는 순서
1. 02 → 제품이 무엇이고 무엇을 하지 않는지
2. 01 → 그 판단의 근거
3. 03·04 → 골격·P0 구현 기준
4. 05 → 병행 트랙(라이선스) 착수

## 공통 규칙
- CBCK 저작권 기도문 본문은 문서·코드·샘플 어디에도 넣지 않는다. 기도 **이름**은 쓸 수 있고, 샘플 문장은 직접 쓴 자리표시 문장만 쓴다.
- '미확인' 표시는 1차 출처로 확인하지 못한 항목이다. 확인되면 출처와 함께 고친다.
- 전례력 정답은 연도별 CBCK 발표를 사람이 대조해 정한다(스크래핑·자동 수집 금지).
- 패키지 / applicationId / iOS bundle id: `com.soo.oratio`
- Compose 화면·컴포넌트 작성 규칙(공통 컴포넌트는 `core:designsystem`, 모든 화면·컴포넌트에 `@Preview`): [03-design-system.md](03-design-system.md) §9. 작업 방식 전체는 저장소 루트 `CLAUDE.md`.
