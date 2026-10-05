#!/usr/bin/env python3
"""Generate LunarHolidayTable.kt: solar dates of 설 (lunar 1/1) and 한가위 (lunar 8/15).

Dev-time tool only. The app never computes lunar dates or calls the network at runtime; it reads the
generated Kotlin table. Conversion uses korean_lunar_calendar (KASI-based tables, offline). The optional
--kasi-key flag cross-checks every date against the KASI lunar/solar API on data.go.kr (dataset 15012679).

Exit status is non-zero on any failed check; the output file is written only when every check passes.
Python 3.9+. See tools/lunar/README.md.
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
# korean_lunar_calendar 0.4.0 has data up to lunar 2050-11-18, so 2050 is the last year it can cover.
LAST_YEAR = 2050
YEARS = range(FIRST_YEAR, LAST_YEAR + 1)

REPO_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_OUT = (
    REPO_ROOT
    / "core/liturgy/src/commonMain/kotlin/io/github/sooppark/oratio/core/liturgy/data/LunarHolidayTable.kt"
)

# 한국천문연구원 음양력 정보 (data.go.kr 15012679). getSolCalInfo = 양력일 정보: lunar date in, solar date out.
# (getLunCalInfo is the opposite direction: solar date in, lunar date out.)
KASI_ENDPOINT = "https://apis.data.go.kr/B090041/openapi/service/LrsrCldInfoService/getSolCalInfo"
KASI_NON_LEAP = "평"  # lunLeapmonth value of a regular (non-leap) month; "윤" marks a leap month.
KASI_TIMEOUT_SECONDS = 20
KASI_ATTEMPTS = 3


class Holiday(NamedTuple):
    kotlin_name: str
    label: str
    lunar_month: int
    lunar_day: int
    earliest: Tuple[int, int]  # (month, day), inclusive bound of the solar date
    latest: Tuple[int, int]
    known: Tuple[dt.date, ...]  # independently known solar dates that must match


HOLIDAYS = (
    Holiday("seollal", "설", 1, 1, (1, 20), (2, 21), (dt.date(2023, 1, 22), dt.date(2026, 2, 17))),
    Holiday("chuseok", "한가위", 8, 15, (9, 7), (10, 9), (dt.date(2023, 9, 29), dt.date(2026, 9, 25))),
)


class CheckFailed(Exception):
    """A sanity check or the KASI cross-check failed."""


class LibraryInfo(NamedTuple):
    version: str
    license: str
    homepage: str


def library_info() -> LibraryInfo:
    """Name, license and home page as recorded in the installed package metadata."""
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
    # setLunarDate signals an invalid or out-of-range date by returning False, not by raising.
    if not cal.setLunarDate(year, month, day, False):
        raise CheckFailed(f"{LIBRARY} rejected lunar {year}-{month:02d}-{day:02d} (outside its data range?)")
    return dt.date.fromisoformat(cal.SolarIsoFormat())


def compute(cal: KoreanLunarCalendar, holiday: Holiday) -> List[dt.date]:
    return [lunar_to_solar(cal, year, holiday.lunar_month, holiday.lunar_day) for year in YEARS]


def check(cal: KoreanLunarCalendar, holiday: Holiday, dates: Sequence[dt.date]) -> None:
    """Range, order and known-value checks, plus a reverse (solar -> lunar) scan of every day of each year."""
    errors = []
    for year, date in zip(YEARS, dates):
        lo = dt.date(year, *holiday.earliest)
        hi = dt.date(year, *holiday.latest)
        if not lo <= date <= hi:
            errors.append(f"{holiday.label} {year}: {date} is outside {lo}..{hi}")

        # Exactly one solar day of the year must map back to lunar M/D of a regular month, and it must be ours.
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
    # data.go.kr issues the same key in an "Encoding" (percent-encoded) and a "Decoding" (raw) form.
    # Decode first so either form works, then encode exactly once.
    return urllib.parse.quote(urllib.parse.unquote(key.strip()), safe="")


def _kasi_fetch(url: str) -> bytes:
    last_error: Optional[Exception] = None
    for attempt in range(1, KASI_ATTEMPTS + 1):
        try:
            with urllib.request.urlopen(url, timeout=KASI_TIMEOUT_SECONDS) as response:
                return response.read()
        except urllib.error.HTTPError as e:
            # data.go.kr answers key/quota errors with HTTP 4xx and an XML body; parse that for the message.
            return e.read()
        except (OSError, http.client.HTTPException) as e:  # URLError, socket timeout, reset, short read
            last_error = e
            if attempt < KASI_ATTEMPTS:
                time.sleep(attempt)
    raise CheckFailed(f"KASI request failed after {KASI_ATTEMPTS} attempts: {last_error}")


def kasi_solar_date(key: str, year: int, month: int, day: int) -> dt.date:
    """Solar date of the regular-month lunar date year-month-day according to the KASI API."""
    query = urllib.parse.urlencode({"lunYear": f"{year:04d}", "lunMonth": f"{month:02d}", "lunDay": f"{day:02d}"})
    url = f"{KASI_ENDPOINT}?{query}&ServiceKey={_service_key_param(key)}"
    body = _kasi_fetch(url)
    what = f"KASI lunar {year}-{month:02d}-{day:02d}"
    # The API never sends a DTD; refuse one rather than let the stdlib parser expand entities.
    if b"<!DOCTYPE" in body or b"<!ENTITY" in body:
        raise CheckFailed(f"{what}: unexpected DTD in response")
    try:
        root = ET.fromstring(body)
    except ET.ParseError as e:
        raise CheckFailed(f"{what}: unparsable response ({e}): {body[:200]!r}") from None

    if root.tag == "OpenAPI_ServiceResponse":  # data.go.kr gateway error (bad key, quota, ...)
        raise CheckFailed(
            f"{what}: gateway error {root.findtext('.//returnReasonCode')} "
            f"{root.findtext('.//errMsg')} ({root.findtext('.//returnAuthMsg')})"
        )
    result_code = root.findtext("header/resultCode")
    if root.tag != "response" or result_code != "00":
        raise CheckFailed(f"{what}: resultCode {result_code!r} {root.findtext('header/resultMsg')!r}")

    # A month that also has a leap version yields two items; keep the regular one.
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
// GENERATED FILE — do not edit by hand. Regenerate with tools/lunar/generate.py (see tools/lunar/README.md).
// Generator: tools/lunar/generate.py v{GENERATOR_VERSION}
// Source: {LIBRARY} {info.version} ({info.license}, {info.homepage}), KASI-based tables.
// Run date: {run_date.isoformat()}
// KASI cross-check: {kasi_status}
// 설 = lunar 1/1, 한가위 = lunar 8/15 (non-leap months), converted to solar (Gregorian) dates.
package io.github.sooppark.oratio.core.liturgy.data

import kotlinx.datetime.LocalDate

internal object LunarHolidayTable {{
    /** Solar years covered by this table. Outside it the engine emits no 설/한가위 votive. */
    val years: IntRange = {FIRST_YEAR}..{LAST_YEAR}

    /** 설 (lunar 1/1), one per year of [years], ascending. */
    val {seollal.kotlin_name}: List<LocalDate> = listOf(
{dates_block(seollal)}
    )

    /** 한가위 (lunar 8/15), one per year of [years], ascending. */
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
