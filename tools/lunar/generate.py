#!/usr/bin/env python3
"""LunarHolidayTable.kt를 만든다: 설(음력 1/1)과 한가위(음력 8/15)의 양력 날짜.

개발 시점 도구일 뿐이다. 앱은 실행 중에 음력을 계산하거나 네트워크를 부르지 않고, 생성된 Kotlin 표를 읽는다.
변환은 korean_lunar_calendar(KASI 기반 표, 오프라인)를 쓴다. 선택 옵션 --kasi-key는 모든 날짜를
data.go.kr의 KASI 음양력 API(데이터셋 15012679)와 대조한다.

검사가 하나라도 실패하면 종료 코드가 0이 아니며, 모든 검사를 통과해야만 출력 파일을 쓴다.
Python 3.9+. tools/lunar/README.md 참고.
"""

import argparse
import datetime as dt
import http.client
import importlib.metadata
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Dict, List, NamedTuple, Optional, Sequence, Tuple

from korean_lunar_calendar import KoreanLunarCalendar

GENERATOR_VERSION = "1"
LIBRARY = "korean_lunar_calendar"

FIRST_YEAR = 2020
# korean_lunar_calendar 0.4.0의 데이터는 음력 2050-11-18까지이므로 2050이 다룰 수 있는 마지막 해다.
LAST_YEAR = 2050
YEARS = range(FIRST_YEAR, LAST_YEAR + 1)

REPO_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_OUT = (
    REPO_ROOT
    / "core/liturgy/src/commonMain/kotlin/io/github/sooppark/oratio/core/liturgy/data/LunarHolidayTable.kt"
)

# 한국천문연구원 음양력 정보 (data.go.kr 15012679). getSolCalInfo = 양력일 정보: 음력 날짜를 넣으면 양력 날짜가 나온다.
# (getLunCalInfo는 반대 방향이다: 양력 날짜를 넣으면 음력 날짜가 나온다.)
KASI_ENDPOINT = "https://apis.data.go.kr/B090041/openapi/service/LrsrCldInfoService/getSolCalInfo"
KASI_NON_LEAP = "평"  # 평달(윤달 아님)의 lunLeapmonth 값. "윤"은 윤달을 뜻한다.
KASI_TIMEOUT_SECONDS = 20
KASI_ATTEMPTS = 3


class Holiday(NamedTuple):
    kotlin_name: str
    label: str
    lunar_month: int
    lunar_day: int
    earliest: Tuple[int, int]  # (월, 일), 양력 날짜의 경계(포함)
    latest: Tuple[int, int]
    known: Tuple[dt.date, ...]  # 따로 알려진 양력 날짜. 반드시 일치해야 한다


HOLIDAYS = (
    Holiday("seollal", "설", 1, 1, (1, 20), (2, 21), (dt.date(2023, 1, 22), dt.date(2026, 2, 17))),
    Holiday("chuseok", "한가위", 8, 15, (9, 7), (10, 9), (dt.date(2023, 9, 29), dt.date(2026, 9, 25))),
)


class CheckFailed(Exception):
    """타당성 검사나 KASI 대조가 실패했다."""


class LibraryInfo(NamedTuple):
    version: str
    license: str
    homepage: str


def library_info() -> LibraryInfo:
    """설치된 패키지 메타데이터에 기록된 이름, 라이선스, 홈페이지."""
    md = importlib.metadata.metadata(LIBRARY)
    license_name = (md.get("License-Expression") or md.get("License") or "").strip()
    if not license_name and "License :: OSI Approved :: MIT License" in (md.get_all("Classifier") or []):
        license_name = "MIT"
    if license_name != "MIT":
        raise CheckFailed(f"{LIBRARY} metadata license is {license_name!r}, expected 'MIT'; update the header text")

    homepage = (md.get("Home-page") or "").strip()
    for entry in md.get_all("Project-URL") or []:
        label, _, url = entry.partition(",")
        if label.strip().lower() == "homepage":
            homepage = url.strip()
    if not homepage:
        raise CheckFailed(f"{LIBRARY} metadata has no home page URL")
    return LibraryInfo(md["Version"], license_name, homepage)


def lunar_to_solar(cal: KoreanLunarCalendar, year: int, month: int, day: int) -> dt.date:
    # setLunarDate는 잘못되었거나 범위 밖인 날짜를 예외가 아니라 False를 돌려 알린다.
    if not cal.setLunarDate(year, month, day, False):
        raise CheckFailed(f"{LIBRARY} rejected lunar {year}-{month:02d}-{day:02d} (outside its data range?)")
    return dt.date.fromisoformat(cal.SolarIsoFormat())


def compute(cal: KoreanLunarCalendar, holiday: Holiday) -> List[dt.date]:
    return [lunar_to_solar(cal, year, holiday.lunar_month, holiday.lunar_day) for year in YEARS]


def check(cal: KoreanLunarCalendar, holiday: Holiday, dates: Sequence[dt.date]) -> None:
    """범위, 순서, 알려진 값을 검사하고, 해마다 모든 날을 역방향(양력 -> 음력)으로 훑는다."""
    errors = []
    for year, date in zip(YEARS, dates):
        lo = dt.date(year, *holiday.earliest)
        hi = dt.date(year, *holiday.latest)
        if not lo <= date <= hi:
            errors.append(f"{holiday.label} {year}: {date} is outside {lo}..{hi}")

        # 그해의 양력 날 중 정확히 하루만 평달의 음력 M/D로 되돌아와야 하고, 그날이 우리가 구한 날이어야 한다.
        hits = []
        day = dt.date(year, 1, 1)
        while day.year == year:
            if not cal.setSolarDate(day.year, day.month, day.day):
                raise CheckFailed(f"{LIBRARY} rejected solar {day}")
            if (cal.lunarMonth, cal.lunarDay, cal.isIntercalation) == (holiday.lunar_month, holiday.lunar_day, False):
                hits.append(day)
            day += dt.timedelta(days=1)
        if hits != [date]:
            errors.append(f"{holiday.label} {year}: reverse scan found {[str(h) for h in hits]}, forward gave {date}")

    if len(dates) != len(YEARS):
        errors.append(f"{holiday.label}: {len(dates)} dates for {len(YEARS)} years")
    if any(a >= b for a, b in zip(dates, dates[1:])):
        errors.append(f"{holiday.label}: dates are not strictly ascending")
    for known in holiday.known:
        if known not in dates:
            errors.append(f"{holiday.label}: known date {known} is missing (got {dates[known.year - FIRST_YEAR]})")
    if errors:
        raise CheckFailed("\n".join(errors))


def _service_key_param(key: str) -> str:
    # data.go.kr은 같은 키를 "Encoding"(퍼센트 인코딩)과 "Decoding"(원문) 두 형태로 발급한다.
    # 어느 쪽이든 되도록 먼저 디코딩한 뒤 정확히 한 번만 인코딩한다.
    return urllib.parse.quote(urllib.parse.unquote(key.strip()), safe="")


def _kasi_fetch(url: str) -> bytes:
    last_error: Optional[Exception] = None
    for attempt in range(1, KASI_ATTEMPTS + 1):
        try:
            with urllib.request.urlopen(url, timeout=KASI_TIMEOUT_SECONDS) as response:
                return response.read()
        except urllib.error.HTTPError as e:
            # data.go.kr은 키·할당량 오류를 HTTP 4xx와 XML 본문으로 답하므로, 본문에서 메시지를 읽는다.
            return e.read()
        except (OSError, http.client.HTTPException) as e:  # URLError, 소켓 타임아웃, 연결 끊김, 짧게 읽힘
            last_error = e
            if attempt < KASI_ATTEMPTS:
                time.sleep(attempt)
    raise CheckFailed(f"KASI request failed after {KASI_ATTEMPTS} attempts: {last_error}")


def kasi_solar_date(key: str, year: int, month: int, day: int) -> dt.date:
    """KASI API가 알려 주는, 평달 음력 날짜 year-month-day의 양력 날짜."""
    query = urllib.parse.urlencode({"lunYear": f"{year:04d}", "lunMonth": f"{month:02d}", "lunDay": f"{day:02d}"})
    url = f"{KASI_ENDPOINT}?{query}&ServiceKey={_service_key_param(key)}"
    body = _kasi_fetch(url)
    what = f"KASI lunar {year}-{month:02d}-{day:02d}"
    # API는 DTD를 보내지 않는다. 표준 라이브러리 파서가 엔티티를 펼치게 두지 말고 거부한다.
    if b"<!DOCTYPE" in body or b"<!ENTITY" in body:
        raise CheckFailed(f"{what}: unexpected DTD in response")
    try:
        root = ET.fromstring(body)
    except ET.ParseError as e:
        raise CheckFailed(f"{what}: unparsable response ({e}): {body[:200]!r}") from None

    if root.tag == "OpenAPI_ServiceResponse":  # data.go.kr 게이트웨이 오류(잘못된 키, 할당량 등)
        raise CheckFailed(
            f"{what}: gateway error {root.findtext('.//returnReasonCode')} "
            f"{root.findtext('.//errMsg')} ({root.findtext('.//returnAuthMsg')})"
        )
    result_code = root.findtext("header/resultCode")
    if root.tag != "response" or result_code != "00":
        raise CheckFailed(f"{what}: resultCode {result_code!r} {root.findtext('header/resultMsg')!r}")

    # 윤달도 있는 달은 항목이 둘 나오므로 평달 쪽만 남긴다.
    items = [i for i in root.iterfind("body/items/item") if (i.findtext("lunLeapmonth") or "").strip() == KASI_NON_LEAP]
    if len(items) != 1:
        raise CheckFailed(f"{what}: expected one regular-month item, got {len(items)}")
    item = items[0]

    def number(tag: str) -> int:
        text = (item.findtext(tag) or "").strip()
        if not text.isdigit():
            raise CheckFailed(f"{what}: missing or non-numeric <{tag}>: {text!r}")
        return int(text)

    if (number("lunYear"), number("lunMonth"), number("lunDay")) != (year, month, day):
        raise CheckFailed(f"{what}: response echoes a different lunar date")
    return dt.date(number("solYear"), number("solMonth"), number("solDay"))


def kasi_cross_check(key: str, tables: Dict[Holiday, List[dt.date]]) -> None:
    mismatches = []
    for holiday, dates in tables.items():
        for year, date in zip(YEARS, dates):
            kasi = kasi_solar_date(key, year, holiday.lunar_month, holiday.lunar_day)
            if kasi != date:
                mismatches.append(f"{holiday.label} {year}: {LIBRARY} {date} != KASI {kasi}")
    if mismatches:
        raise CheckFailed("KASI cross-check mismatches:\n" + "\n".join(mismatches))


def render_kotlin(info: LibraryInfo, run_date: dt.date, kasi_status: str, tables: Dict[Holiday, List[dt.date]]) -> str:
    seollal, chuseok = HOLIDAYS

    def dates_block(holiday: Holiday) -> str:
        return "\n".join(f"        LocalDate({d.year}, {d.month}, {d.day})," for d in tables[holiday])

    return f"""\
// 생성된 파일 — 손으로 고치지 않는다. tools/lunar/generate.py로 다시 만든다(tools/lunar/README.md 참고).
// Generator: tools/lunar/generate.py v{GENERATOR_VERSION}
// Source: {LIBRARY} {info.version} ({info.license}, {info.homepage}), KASI-based tables.
// Run date: {run_date.isoformat()}
// KASI cross-check: {kasi_status}
// 설 = 음력 1/1, 한가위 = 음력 8/15(윤달 아님)를 양력(그레고리력) 날짜로 바꾼 것.
package io.github.sooppark.oratio.core.liturgy.data

import kotlinx.datetime.LocalDate

internal object LunarHolidayTable {{
    /** 이 표가 다루는 양력 연도. 이 밖에서는 엔진이 설/한가위 기원 미사를 내지 않는다. */
    val years: IntRange = {FIRST_YEAR}..{LAST_YEAR}

    /** 설(음력 1/1). [years]의 연도마다 하나씩, 오름차순. */
    val {seollal.kotlin_name}: List<LocalDate> = listOf(
{dates_block(seollal)}
    )

    /** 한가위(음력 8/15). [years]의 연도마다 하나씩, 오름차순. */
    val {chuseok.kotlin_name}: List<LocalDate> = listOf(
{dates_block(chuseok)}
    )
}}
"""


def _iso_date(text: str) -> dt.date:
    try:
        return dt.datetime.strptime(text, "%Y-%m-%d").date()
    except ValueError:
        raise argparse.ArgumentTypeError(f"expected YYYY-MM-DD, got {text!r}") from None


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT, help="output .kt path (default: %(default)s)")
    parser.add_argument("--today", type=_iso_date, default=None, help="run date for the header (default: today)")
    parser.add_argument("--kasi-key", metavar="KEY", help="data.go.kr service key; cross-checks every date with KASI")
    args = parser.parse_args(argv)
    run_date = args.today or dt.date.today()

    try:
        info = library_info()
        cal = KoreanLunarCalendar()
        tables = {holiday: compute(cal, holiday) for holiday in HOLIDAYS}
        for holiday, dates in tables.items():
            check(cal, holiday, dates)

        if args.kasi_key:
            kasi_cross_check(args.kasi_key, tables)
            kasi_status = f"passed {run_date.isoformat()}"
        else:
            kasi_status = "not performed (no API key)"
    except CheckFailed as e:
        print(f"error: {e}", file=sys.stderr)
        return 1

    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_bytes(render_kotlin(info, run_date, kasi_status, tables).encode("utf-8"))

    for holiday, dates in tables.items():
        for date in dates:
            print(f"{holiday.label} {date.isoformat()}")
    print(f"wrote {args.out} (KASI cross-check: {kasi_status})", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
