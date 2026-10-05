package io.github.sooppark.oratio.core.data.novena

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Seeded random histories through [NovenaRules] (the same functions the repository uses). After
 * every step:
 * - I1 planned dates strictly increase; consecutive days are one day apart except at a shift's first day.
 * - I2 every record has `prayedOn ≥ plannedDate(day)`; an on-day record has `prayedOn == plannedDate(day)`.
 * - I3 이어 가기 moves no record except today's, which goes to the shift's first day (review S1);
 *   no other recorded day changes its date.
 * - I4 imported days stay `1..todayDay − 1` of the creation day, and no record sits on them.
 */
class NovenaInvariantsTest {
    private val now = FIXED_INSTANT

    @Test
    fun randomHistoriesKeepDatesIncreasingAndRecordsTruthful() {
        val random = Random(20261005)
        var continues = 0
        var continuesAfterTickingToday = 0
        repeat(500) { history ->
            val kind = NovenaKind.entries.random(random)
            val creationDay = if (random.nextInt(4) == 0) random.nextInt(2, kind.length + 1) else 1
            var p = LocalDate(2026, 1, 1).plus(random.nextInt(0, 2_000), DateTimeUnit.DAY)
            var novena = NovenaRules.newNovena(NovenaDraft(kind, kind.allowedCycles.random(random), creationDay), p, 1, now)!!
            checkInvariants(novena, creationDay, "history $history start")

            repeat(80) { step ->
                repeat(random.nextInt(0, 4)) {
                    val where = "history $history step $step"
                    novena = when (random.nextInt(7)) {
                        0 -> mark(novena, novena.dayOn(p), p, RecordKind.ON_DAY)
                        1 -> mark(novena, random.nextInt(1, novena.length + 1), p, RecordKind.ON_DAY)
                        2 -> mark(novena, random.nextInt(1, novena.length + 1), p, RecordKind.MAKEUP)
                        3 -> novena.records.keys.randomOrNull(random)?.let { day -> novena.copy(records = novena.records - day) } ?: novena
                        4 -> NovenaRules.continuePlan(novena, p)?.let { plan ->
                            continues++
                            if (plan.movedFrom != null) continuesAfterTickingToday++
                            continued(novena, plan, p, where)
                        } ?: novena
                        5 -> NovenaRules.acknowledgeThrough(novena, p)
                            ?.let { novena.copy(missedAcknowledgedThrough = maxOf(novena.missedAcknowledgedThrough, it)) } ?: novena
                        else -> novena
                    }
                    checkInvariants(novena, creationDay, where)
                }
                p = p.plus(if (random.nextInt(4) == 0) random.nextInt(2, 5) else 1, DateTimeUnit.DAY)
            }
        }
        // The generator really exercised 이어 가기, including after ticking today.
        assertTrue(continues > 1_000, "continues: $continues")
        assertTrue(continuesAfterTickingToday > 100, "continues after ticking today: $continuesAfterTickingToday")
    }

    @Test
    fun continuingMovesOnlyTodaysRecord() {
        // A user who often skips days and always answers 이어 가기, sometimes after ticking today first.
        val random = Random(7)
        repeat(200) { history ->
            val creationDay = 1
            var p = LocalDate(2027, 12, 1).plus(random.nextInt(0, 120), DateTimeUnit.DAY)
            var novena = NovenaRules.newNovena(NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.FOUR_DAY), p, 1, now)!!
            repeat(120) { step ->
                if (random.nextBoolean()) novena = mark(novena, novena.dayOn(p), p, RecordKind.ON_DAY)
                NovenaRules.continuePlan(novena, p)?.let { plan ->
                    val prayedBefore = novena.prayedDays()
                    novena = continued(novena, plan, p, "history $history step $step")
                    assertNull(novena.missedRun(p), "answered")
                    assertEquals(prayedBefore, novena.prayedDays(), "이어 가기 never loses a record")
                }
                checkInvariants(novena, creationDay, "history $history step $step")
                p = p.plus(random.nextInt(1, 4), DateTimeUnit.DAY)
            }
        }
    }

    private fun mark(novena: Novena, day: Int?, p: LocalDate, kind: RecordKind): Novena {
        val record = day?.let { NovenaRules.recordFor(novena, it, p, kind, now) } ?: return novena
        return novena.copy(records = novena.records + (record.day to record))
    }

    /** Applies [plan] and checks I3. */
    private fun continued(before: Novena, plan: ContinuePlan, p: LocalDate, where: String): Novena {
        val after = NovenaRules.applyContinue(before, plan)
        assertEquals(p, after.plannedDate(plan.shift.fromDay), "$where: the run's first day is today")
        before.records.values.filter { it.day != plan.movedFrom }.forEach { record ->
            assertEquals(record, after.records[record.day], "$where: day ${record.day} kept its record")
            assertEquals(before.plannedDate(record.day), after.plannedDate(record.day), "$where: day ${record.day} kept its date")
        }
        plan.movedFrom?.let { from ->
            val moved = after.records.getValue(plan.shift.fromDay)
            assertEquals(before.records.getValue(from).copy(day = plan.shift.fromDay), moved, "$where: today's record moved")
            assertNull(after.records[from], "$where: nothing left on day $from")
        }
        assertEquals(before.records.size, after.records.size, "$where: record count")
        return after
    }

    private fun checkInvariants(novena: Novena, creationDay: Int, where: String) {
        val dates = novena.plannedDates
        val shiftDays = novena.shifts.map { it.fromDay }.toSet()
        for (day in 2..novena.length) {
            val gap = dates[day - 2].daysUntil(dates[day - 1])
            if (day in shiftDays) {
                if (gap < 1) fail("$where: I1 day $day is $gap days after day ${day - 1}")
            } else if (gap != 1) {
                fail("$where: I1 day $day is $gap days after day ${day - 1} without a shift")
            }
        }
        novena.records.forEach { (day, record) ->
            assertEquals(day, record.day, "$where: key")
            if (record.prayedOn < novena.plannedDate(day)) fail("$where: I2 day $day prayed before its date")
            if (record.kind == RecordKind.ON_DAY && record.prayedOn != novena.plannedDate(day)) {
                fail("$where: I2 day $day on-day record ${record.prayedOn} ≠ planned ${novena.plannedDate(day)}")
            }
            if (day <= novena.importedThrough || day > novena.length) fail("$where: I4 record on day $day")
        }
        assertEquals(creationDay - 1, novena.importedThrough, "$where: I4 imported days")
    }
}
