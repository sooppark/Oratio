package io.github.sooppark.oratio.core.data.novena

import io.github.sooppark.oratio.core.data.time.PrayerDay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.number
import java.time.temporal.ChronoUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Independent oracles on the JVM: java.time does the date arithmetic, with algorithms different
 * from [NovenaSchedule]'s (a day-by-day walk instead of anchor + offset).
 */
class NovenaScheduleOracleTest {
    private fun LocalDate.toJava(): java.time.LocalDate = java.time.LocalDate.of(year, month.number, day)

    private fun java.time.LocalDate.toKotlin(): LocalDate = LocalDate(year, monthValue, dayOfMonth)

    @Test
    fun everyStart2020To2035MatchesJavaTime() {
        var start = java.time.LocalDate.of(2020, 1, 1)
        val last = java.time.LocalDate.of(2035, 12, 31)
        var checked = 0
        while (!start.isAfter(last)) {
            NovenaKind.entries.forEach { kind ->
                val dates = NovenaSchedule.plannedDates(start.toKotlin(), emptyList(), kind.length)
                for (n in 1..kind.length) {
                    val expected = start.plusDays((n - 1).toLong()).toKotlin()
                    assertEquals(expected, dates[n - 1], "start $start day $n")
                    assertEquals(n, NovenaSchedule.dayOn(dates, expected), "dayOn start $start day $n")
                    val phase = NovenaSchedule.phaseOf(kind, n)
                    val expectedPhase = when {
                        kind.phaseLength == null -> null
                        n <= 27 -> NovenaPhase.PETITION
                        else -> NovenaPhase.THANKSGIVING
                    }
                    assertEquals(expectedPhase, phase)
                    checked++
                }
            }
            start = start.plusDays(1)
        }
        assertEquals(5_844 * (54 + 9), checked)
    }

    @Test
    fun randomContinuationsMatchADayByDayWalk() {
        val random = Random(20261005)
        repeat(10_000) { case ->
            val kind = if (random.nextBoolean()) NovenaKind.FIFTY_FOUR else NovenaKind.NINE
            val start = java.time.LocalDate.of(2020, 1, 1).plusDays(random.nextLong(0, 5_800))
            val shifts = randomForwardShifts(random, start, kind.length)

            // Oracle: walk the calendar one date at a time; when the next day number is a shift's
            // fromDay, jump to that shift's date (the latest shift if several start at that day).
            val walked = mutableListOf<java.time.LocalDate>()
            var date = start
            for (day in 1..kind.length) {
                shifts.filter { it.fromDay == day }.maxByOrNull { it.seq }?.let { date = it.newDate.toJava() }
                walked += date
                date = date.plusDays(1)
            }

            assertEquals(walked.map { it.toKotlin() }, NovenaSchedule.plannedDates(start.toKotlin(), shifts, kind.length), "case $case")
        }
    }

    /** 0–4 shifts as 이어 가기 makes them: from a day on or after the previous shift's, to a later date. */
    private fun randomForwardShifts(random: Random, start: java.time.LocalDate, length: Int): List<NovenaShift> {
        val shifts = mutableListOf<NovenaShift>()
        var fromDay = 1
        repeat(random.nextInt(0, 5)) { index ->
            fromDay = random.nextInt(fromDay, length + 1)
            val current = NovenaSchedule.plannedDate(start.toKotlin(), shifts, fromDay).toJava()
            val newDate = current.plusDays(random.nextLong(1, 15))
            shifts += NovenaShift(seq = index + 1, fromDay = fromDay, newDate = newDate.toKotlin())
        }
        return shifts
    }

    @Test
    fun prayerDayOfMatchesJavaTimeMinusBoundary() {
        val random = Random(42)
        val boundaries = listOf(LocalTime(0, 0), LocalTime(3, 0), LocalTime(4, 30), LocalTime(5, 0))
        repeat(20_000) {
            val moment = java.time.LocalDateTime.of(2020, 1, 1, 0, 0)
                .plusMinutes(random.nextLong(0, 16L * 366 * 24 * 60))
            val boundary = boundaries[random.nextInt(boundaries.size)]
            val start = moment.toLocalDate().minusDays(random.nextLong(-3, 60))
            val dates = NovenaSchedule.plannedDates(start.toKotlin(), emptyList(), 54)

            val prayerDay = PrayerDay.of(
                LocalDateTime(moment.year, moment.monthValue, moment.dayOfMonth, moment.hour, moment.minute),
                boundary,
            )
            val oracleDate = moment.minusMinutes((boundary.hour * 60 + boundary.minute).toLong()).toLocalDate()
            val oracleDay = (ChronoUnit.DAYS.between(start, oracleDate) + 1).toInt().takeIf { it in 1..54 }

            assertEquals(oracleDay, NovenaSchedule.dayOn(dates, prayerDay), "$moment boundary $boundary start $start")
        }
    }
}
