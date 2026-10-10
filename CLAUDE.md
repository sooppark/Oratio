# Oratio — 작업 규칙

한국어 우선 가톨릭 기도 앱 POC. Kotlin Multiplatform + Compose Multiplatform(Android·iOS), 1인 개발, 출시를 전제로 시장을 검증한다.

## 새 세션 시작
1. `tasks/todo.md` 맨 위 **현재 상태**: 지금 단계, 다음 할 일, 사용자 확인 대기 목록.
2. `tasks/lessons.md`: 반복하지 말아야 할 실수.
3. 스펙
   - docs/02: 기능·수용 기준
   - docs/03: 디자인 시스템
   - docs/04: 아키텍처
   - docs/07: 전례력 검수
   - docs/06·08·09·10: 검증 기록
   - 목차는 docs/README.md에 있다.

## 브랜치·PR
- 작업마다 브랜치를 만들고 `main` 대상 PR을 올린다. 사용자는 squash로 병합한다.
  - 앞 PR 위에 쌓은 브랜치는 앞 PR이 병합되면 다시 쌓는다: `git rebase --onto origin/main <앞 브랜치의 옛 끝>`.
  - 그다음 `--force-with-lease`로 push한다.
- 병렬 작업은 `../Oratio-wt/<이름>` 워크트리에서 한다. 끝나면 워크트리와 로컬 브랜치를 정리한다.
- 커밋 작성자는 `sooppark <dustntn11@naver.com>`다. 회사 메일은 쓰지 않는다.
  - 커밋 메시지 끝에는 세션이 알려 주는 `Co-Authored-By` 줄을 넣는다.
  - PR 본문 끝에는 `🤖 Generated with [Claude Code](https://claude.com/claude-code)`를 넣는다.
- 문서에 커밋 해시를 적지 않는다. squash 병합하면 해시가 바뀐다.

## 검증
- 테스트는 이전 결과를 지우고 돌린다. "BUILD SUCCESSFUL"만으로는 증거가 아니다. 테스트가 0개인 타깃도 통과로 나온다.
  ```bash
  find . -path ./.git -prune -o -type d -path '*/build/test-results' -prune -exec rm -rf {} + ; ./gradlew allTests --no-build-cache ; scripts/test-counts.sh
  ```
  테스트 수가 바뀌면 `scripts/test-counts.sh`와 README의 테스트 수 표를 함께 고친다.
- 화면 기능은 Android 에뮬레이터와 iOS 시뮬레이터에서 확인한다. 결과는 docs/NN 검증 기록으로 남기고, 스크린샷은 `docs/assets/<기능>/`에 둔다.
- 툴체인을 올릴 때는 AGP와 Android Studio의 공식 호환표를 확인한다. 명령줄 빌드는 이 호환을 검사하지 않는다.
  - 지금 버전: AGP 9.3.1, Android Studio Quail 2 이상, JDK 21.

## 하지 않는 것
- CBCK 저작 기도문 본문은 코드·JSON·테스트·문서·스크린샷 어디에도 넣지 않는다. 기도 이름과 순서만 쓴다.
- CBCK 페이지를 스크래핑하거나 자동으로 수집하지 않는다.
- 로그인, 광고·추적 SDK는 넣지 않는다.
- 새 라이브러리는 docs/04 §3 최소 의존 원칙에 맞을 때만 추가한다.
- 화면 문구는 해요체로 쓴다. 빠진 날·중단을 탓하는 말은 쓰지 않는다. 금지어 목록은 `shared/src/commonTest/.../feature/pray/GuiltWords.kt`에 있다.

## 코드 작성 규칙 (2026-10-10)
- **주석은 한국어로만 쓴다.**
  - 대상은 KDoc, 한 줄·여러 줄 주석, `*.kts` 빌드 스크립트, 셸·Python 스크립트, Swift 주석이다.
  - 코드 식별자, API·라이브러리 이름, 이슈 번호, 표준·문서 이름은 원문 그대로 둔다. 예: `StateFlow`, Room, CMP-10735, UNLY 60, WCAG 1.4.3.
  - 화면 문구와 테스트 기대값처럼 문자열 리터럴인 것은 주석이 아니므로 해당하지 않는다.
- **테스트는 given-when-then으로 쓴다.**
  - 테스트 본문을 `// given`, `// when`, `// then` 주석으로 나눈다. 필요하면 `// given: 한국어 설명`처럼 뒤에 설명을 붙인다. 이 세 단어는 한국어 주석 규칙의 예외다.
  - 준비할 것이 없으면 `// given`을 생략한다.
  - 동작과 검증이 한 식이면 `// when & then`으로 묶는다(예: `assertFailsWith { … }`).
  - 여러 경우를 반복하는 테스트는 반복문 안에서도 같은 순서를 지킨다.
  - 테스트 함수 이름은 기존 영어 camelCase를 그대로 둔다. 무엇을 확인하는지는 KDoc(한국어)으로 적는다.

## Compose UI 규칙 (자세히: docs/03 §9)
- **공통 컴포넌트는 `core:designsystem`에 둔다.**
  - 두 곳 이상의 화면이나 기능에서 쓰는 UI는 `core/designsystem/.../component/`에 만든다. 특정 기능의 상태·도메인 타입을 모르는 UI도 마찬가지다. 예: 카드, 버튼, 화면 틀, 입력, 진행 표시.
  - 디자인 카탈로그(`CatalogComponents.kt`)에 예시를 더하고, docs/03 §6에 명세를 적는다.
  - `shared/.../feature/<기능>/`에는 그 기능의 화면과, 그 기능의 도메인 타입(예: `Novena`)을 받는 조각만 둔다.
- **모든 화면과 컴포넌트는 `@Preview`로 미리 볼 수 있어야 한다.**
  - 화면은 `XxxRoute`와 `XxxScreen(state, onIntent)`로 나눈다. `XxxRoute`는 ViewModel·AppGraph·내비게이션을 연결하고, `XxxScreen`은 상태와 `onIntent`만 받는다.
  - `XxxScreen`의 Preview는 같은 파일 아래쪽에 `private`으로 둔다. 주요 상태를 하나씩 보여 준다. 예: 빈 상태·내용 있음, 라이트·다크, 큰 글자.
  - 컴포넌트도 같은 파일에 Preview를 둔다.
  - Preview 형식은 `@Preview`(`androidx.compose.ui.tooling.preview.Preview`, commonMain) + `@Composable private fun XxxPreview() = OratioPreview { … }`다. `OratioPreview`는 디자인 시스템 테마와 종이 배경을 입힌다.
  - Preview에는 가짜 상태만 넣는다. ViewModel·저장소·네트워크·AppGraph는 부르지 않는다.
  - 렌더링은 Android Studio에서 Android 대상으로만 된다. iOS는 시뮬레이터나 `iosTest`의 `runComposeUiTest`로 확인한다.
- **화면 상태는 MVI로 짓는다**(자세히: docs/04 §2-7, 라이브러리 없음).
  - 화면마다 `XxxUiState`, `sealed interface XxxIntent`(사용자 동작 이름: `CheckChanged`, `OpenOfficial`), `sealed interface XxxEffect`(한 번 하는 일: 이동, 쓰기 뒤 열기)를 둔다. effect가 없으면 `NoEffect`.
  - ViewModel은 `MviViewModel<S, I, E>`(`shared/app/mvi/`)를 잇고 `state`·`effects`·`onIntent`만 공개한다. 나머지는 `private`이다. state는 `combine(...).toState(...)`로 만들거나 `MutableStateFlow.update { }`로 바꾼다.
  - Route는 `CollectEffects(viewModel.effects) { … }`로 effect를 받아 내비게이션을 부르고, 화면에는 `viewModel::onIntent`를 넘긴다. 계속 참인 것(실패 카드, 한도 도달)은 state, 한 번 일어나는 일(이동)은 effect다.
  - 화면 안의 조각은 그 화면의 intent를 받는다. 상태도 ViewModel도 없는 정적 화면·조각은 콜백을 받아도 된다.
  - ViewModel 테스트는 `onIntent`로 구동하고 effect를 모아 확인한다. 새 `Actions` 클래스나 ViewModel의 공개 메서드를 만들지 않는다.
- 한국어 텍스트는 `OratioText`로 쓴다.
- 터치 영역은 48dp 이상으로 한다.
- 상태를 색만으로 나타내지 않는다. 아이콘이나 글자를 함께 쓴다.
- VoiceOver가 읽는 화면은 `LazyColumn` 대신 `Column`으로 만든다(CMP-10735, docs/04 §10).
