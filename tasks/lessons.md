# Oratio — 교훈 (같은 실수를 반복하지 않기 위한 규칙)

## 툴체인
- **AGP를 고를 때 Android Studio 호환표를 같이 본다**(2026-10-05).
  - 무슨 일: AGP 9.3.1을 골랐는데, 사용자의 Studio Quail 1은 AGP 9.2까지만 지원했다. 명령줄 빌드만 돌려서 몰랐다.
  - 규칙: 버전을 올리면 developer.android.com/studio/releases의 호환표를 확인하고, README·docs/04에 필요한 Studio 버전을 적는다.

## PR·브랜치
- **스택 PR의 base는 GitHub가 `main`으로 바꿔 주지 않는다**(2026-10-05).
  - 무슨 일: base가 앞 브랜치인 PR들이 그 브랜치로 병합되어, `main`에 들어가지 않았다.
  - 규칙: 모든 PR을 `main` 대상으로 만든다. 사용자가 squash 병합하면 뒤 브랜치를 `git rebase --onto origin/main <옛 끝>`으로 다시 쌓는다.
- **병렬 기능 브랜치는 공용 파일에 덧붙이는 자리를 미리 정한다**(2026-10-05, F2·F3). 덕분에 두 기능을 합칠 때 충돌이 4곳뿐이었다.
  - 바뀐 줄 사이에 그대로인 줄이 한 줄이라도 있으면 git이 충돌 없이 합친다.
  - 테스트 수 표는 항상 충돌한다. 두 번째로 병합하는 쪽이 실제로 잰 합계를 적는다.
  - `git rerere`를 켜 두고 두 브랜치를 미리 합쳐 보면, 실제 병합 때 같은 해결이 다시 적용된다.

- **상태를 보고하거나 기기에 빌드하기 전에 `git fetch`로 `origin/main`과 맞춘다**(2026-12-24).
  - 무슨 일: 로컬 `main`이 PR #31(F5 알림) 병합 전이었는데, fetch 없이 그 `tasks/todo.md`만 읽고 "다음은 F5 알림"이라고 보고했다. 알림이 빠진 빌드를 기기에 설치하기도 했다.
  - 규칙: 세션을 시작하면 `git fetch` 뒤 `git status -sb`로 로컬이 뒤처졌는지 본다. 뒤처졌으면 당긴 다음에 빌드하고 보고한다.
  - `tasks/todo.md` 맨 위 "현재 상태"가 `gh pr list --state merged`의 마지막 PR과 맞는지도 본다. 다르면 문서가 낡은 것이니 그 사실을 함께 알린다.

## 셸(zsh)
- 맞는 파일이 없는 glob(`*/build/test-results`)은 명령 전체를 멈춘다. `find … -exec rm -rf {} +`를 쓴다.
- 인자를 붙인 명령을 변수에 담으면 공백으로 나뉘지 않는다(`A="adb -s …"; $A …`가 실패한다). 함수 `a() { adb -s … "$@"; }`를 쓴다.
- `echo =====`처럼 `=`로 시작하는 단어는 명령 경로로 바뀐다. 따옴표로 감싼다.

## Compose 글자
- **스타일 값 테스트만으로는 렌더링을 보장하지 못한다**(2026-10-11).
  - 무슨 일: `OratioTypography` 테스트는 prayerBody 행간 34sp를 확인했다. 그런데 꺾인 줄 들여쓰기를 위해 줄마다 `ParagraphStyle`을 걸자, 기본 `LineHeightStyle`(Trim.Both)이 한 줄짜리 문단마다 위아래 여백을 잘라 냈다. 실제 행간은 서체 기본값(약 24dp)이었다.
  - 명조체는 기본 행간이 넓어서 한 PR 동안 아무도 몰랐다. 고딕으로 바꾸고 나서야 드러났다.
  - 규칙: 글자 배치를 바꾸면(문단 나누기·AnnotatedString·TextIndent) 렌더링된 높이나 줄 위치를 재는 iOS 테스트를 함께 둔다. 예: `prayerTextKeepsItsLineHeight`, `restLineIndentSkipsHardLineBreaks`.
