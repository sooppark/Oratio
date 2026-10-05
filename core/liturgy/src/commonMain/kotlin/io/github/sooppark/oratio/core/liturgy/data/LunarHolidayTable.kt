// GENERATED FILE — do not edit by hand. Regenerate with tools/lunar/generate.py (see tools/lunar/README.md).
// Generator: tools/lunar/generate.py v1
// Source: korean_lunar_calendar 0.4.0 (MIT, https://github.com/usingsky/korean_lunar_calendar_py), KASI-based tables.
// Run date: 2026-10-03
// KASI cross-check: not performed (no API key)
// 설 = lunar 1/1, 한가위 = lunar 8/15 (non-leap months), converted to solar (Gregorian) dates.
package io.github.sooppark.oratio.core.liturgy.data

import kotlinx.datetime.LocalDate

internal object LunarHolidayTable {
    /** Solar years covered by this table. Outside it the engine emits no 설/한가위 votive. */
    val years: IntRange = 2020..2050

    /** 설 (lunar 1/1), one per year of [years], ascending. */
    val seollal: List<LocalDate> = listOf(
        LocalDate(2020, 1, 25),
        LocalDate(2021, 2, 12),
        LocalDate(2022, 2, 1),
        LocalDate(2023, 1, 22),
        LocalDate(2024, 2, 10),
        LocalDate(2025, 1, 29),
        LocalDate(2026, 2, 17),
        LocalDate(2027, 2, 7),
        LocalDate(2028, 1, 27),
        LocalDate(2029, 2, 13),
        LocalDate(2030, 2, 3),
        LocalDate(2031, 1, 23),
        LocalDate(2032, 2, 11),
        LocalDate(2033, 1, 31),
        LocalDate(2034, 2, 19),
        LocalDate(2035, 2, 8),
        LocalDate(2036, 1, 28),
        LocalDate(2037, 2, 15),
        LocalDate(2038, 2, 4),
        LocalDate(2039, 1, 24),
        LocalDate(2040, 2, 12),
        LocalDate(2041, 2, 1),
        LocalDate(2042, 1, 22),
        LocalDate(2043, 2, 10),
        LocalDate(2044, 1, 30),
        LocalDate(2045, 2, 17),
        LocalDate(2046, 2, 6),
        LocalDate(2047, 1, 26),
        LocalDate(2048, 2, 14),
        LocalDate(2049, 2, 2),
        LocalDate(2050, 1, 23),
    )

    /** 한가위 (lunar 8/15), one per year of [years], ascending. */
    val chuseok: List<LocalDate> = listOf(
        LocalDate(2020, 10, 1),
        LocalDate(2021, 9, 21),
        LocalDate(2022, 9, 10),
        LocalDate(2023, 9, 29),
        LocalDate(2024, 9, 17),
        LocalDate(2025, 10, 6),
        LocalDate(2026, 9, 25),
        LocalDate(2027, 9, 15),
        LocalDate(2028, 10, 3),
        LocalDate(2029, 9, 22),
        LocalDate(2030, 9, 12),
        LocalDate(2031, 10, 1),
        LocalDate(2032, 9, 19),
        LocalDate(2033, 9, 8),
        LocalDate(2034, 9, 27),
        LocalDate(2035, 9, 16),
        LocalDate(2036, 10, 4),
        LocalDate(2037, 9, 24),
        LocalDate(2038, 9, 13),
        LocalDate(2039, 10, 2),
        LocalDate(2040, 9, 21),
        LocalDate(2041, 9, 10),
        LocalDate(2042, 9, 28),
        LocalDate(2043, 9, 17),
        LocalDate(2044, 10, 5),
        LocalDate(2045, 9, 25),
        LocalDate(2046, 9, 15),
        LocalDate(2047, 10, 4),
        LocalDate(2048, 9, 22),
        LocalDate(2049, 9, 11),
        LocalDate(2050, 9, 30),
    )
}
