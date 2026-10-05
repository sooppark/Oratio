# 음력 명절 표 생성기

설(음력 1월 1일)과 한가위(음력 8월 15일)의 양력 날짜를 2020–2050년 범위로 계산해
`core/liturgy/src/commonMain/kotlin/io/github/sooppark/oratio/core/liturgy/data/LunarHolidayTable.kt`를 생성합니다.

개발할 때만 쓰는 도구입니다. 앱은 실행 중에 음력을 계산하지 않고 네트워크도 호출하지 않으며, 생성된 표만 읽습니다.

## 실행

Python 3.9 이상이 필요합니다. 아래 경로는 저장소 루트 기준이고, 가상환경은 어디에 만들어도 됩니다(저장소 밖 권장).

```sh
python3 -m venv /path/to/venv
/path/to/venv/bin/pip install -r tools/lunar/requirements.txt
/path/to/venv/bin/python tools/lunar/generate.py                     # 헤더의 Run date = 오늘
/path/to/venv/bin/python tools/lunar/generate.py --today 2026-10-03  # 실행일 지정
```

- 실행일이 같으면 출력 파일은 바이트 단위까지 같습니다.
- 날짜 목록은 표준 출력으로 나옵니다. `--out PATH`로 출력 경로를 바꿀 수 있습니다.
- 다음 검사 중 하나라도 실패하면 0이 아닌 코드로 종료하고 파일을 쓰지 않습니다.
  - 해마다 설은 1월 20일–2월 21일, 한가위는 9월 7일–10월 9일 사이에 정확히 한 번 있어야 합니다.
  - 날짜는 오름차순이어야 합니다.
  - 그해 모든 날을 양력에서 음력으로 거꾸로 변환해 대조합니다.
  - 알려진 값(2023-01-22, 2023-09-29, 2026-02-17, 2026-09-25)과 일치해야 합니다.

스크립트를 고치거나 다시 생성했다면 `generate.py`와 생성된 `.kt` 파일을 함께 커밋합니다.

## KASI 교차검증 (`--kasi-key`)

```sh
/path/to/venv/bin/python tools/lunar/generate.py --kasi-key 서비스키
```

공공데이터포털의 "한국천문연구원_음양력 정보"(데이터셋 15012679) 서비스키를 넘기면, 생성한 날짜 62개를
모두 KASI API(`LrsrCldInfoService/getSolCalInfo`, 음력→양력)로 대조합니다. 하나라도 다르면 실패합니다.
서비스키는 인코딩 키와 디코딩 키 중 어느 것이든 됩니다.
헤더에는 결과가 다음처럼 기록됩니다.

- 대조 통과: `KASI cross-check: passed YYYY-MM-DD`
- 키 없이 실행: `KASI cross-check: not performed (no API key)`

## 라이선스

[korean_lunar_calendar](https://github.com/usingsky/korean_lunar_calendar_py) 0.4.0을 사용하며, 라이선스는 MIT입니다.
설치된 패키지 메타데이터의 `License-Expression: MIT`와 dist-info의 `licenses/LICENSE`
(Copyright (c) 2018-2026 Jinil Lee)로 확인했습니다.
pip 21.x의 `pip show`는 이 필드를 표시하지 못해 License 칸이 비어 보입니다.
`generate.py`는 메타데이터의 라이선스가 MIT가 아니면 실패합니다.

## 범위 한계: 2050년

라이브러리 데이터가 음력 2050년 11월 18일까지만 있어서 표도 2050년에서 끝납니다.
엔진은 표 범위 밖의 연도에는 설·한가위 votive를 내지 않습니다.
2050년이 되기 전에 다른 출처로 표를 늘리고 KASI로 다시 검증해야 합니다.
