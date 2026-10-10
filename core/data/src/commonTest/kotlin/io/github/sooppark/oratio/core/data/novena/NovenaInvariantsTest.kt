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
 * 시드를 고정한 무작위 이력을 [NovenaRules](저장소가 쓰는 것과 같은 함수)에 통과시킨다. 매 단계 뒤에 다음을 확인한다.
 * - I1 계획한 날짜는 엄격하게 늘어난다. 연속한 날은 하루 간격이며, 일정 이동의 첫날만 예외다.
 * - I2 모든 기록은 `prayedOn ≥ plannedDate(day)`이고, 그날 바친 기록은 `prayedOn == plannedDate(day)`이다.
 * - I3 이어 가기는 오늘 기록 외에는 어떤 기록도 옮기지 않으며, 오늘 기록은 일정 이동의 첫날로 간다(리뷰 S1).
 *   기록된 다른 날의 날짜는 바뀌지 않는다.
 * - I4 가져온 날은 생성한 날의 `1..todayDay − 1`로 유지되고, 그 날에는 기록이 없다.
 */
class NovenaInvariantsTest {
    private val now = FIXED_INSTANT

    /** 무작위 이력에서도 날짜는 늘어나고 기록은 사실과 맞는다. */
    @Test
    fun randomHistoriesKeepDatesIncreasingAndRecordsTruthful() {
        // given
        val random = Random(20261005)
        var continues = 0
        var continuesAfterTickingToday = 0
        repeat(500) { history ->
            // given
            val kind = NovenaKind.entries.random(random)
            val creationDay = if (random.nextInt(4) == 0) random.nextInt(2, kind.length + 1) else 1
            var p = LocalDate(2026, 1, 1).plus(random.nextInt(0, 2_000), DateTimeUnit.DAY)
            var novena = NovenaRules.newNovena(NovenaDraft(kind, kind.allowedCycles.random(random), creationDay), p, 1, now)!!
            checkInvariants(novena, creationDay, "history $history start")

            repeat(80) { step ->
                repeat(random.nextInt(0, 4)) {
                    // when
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

                    // then
                    checkInvariants(novena, creationDay, where)
                }
                p = p.plus(if (random.nextInt(4) == 0) random.nextInt(2, 5) else 1, DateTimeUnit.DAY)
            }
        }
        // then: 생성기가 오늘을 표시한 뒤의 경우를 포함해 이어 가기를 실제로 실행했다.
        assertTrue(continues > 1_000, "continues: $continues")
        assertTrue(continuesAfterTickingToday > 100, "continues after ticking today: $continuesAfterTickingToday")
    }

    /** 이어 가기는 오늘 기록만 옮긴다. */
    @Test
    fun continuingMovesOnlyTodaysRecord() {
        // given: 날을 자주 거르고 늘 이어 가기로 답하는 사용자다. 가끔 오늘을 먼저 표시한다.
        val random = Random(7)
        repeat(200) { history ->
            val creationDay = 1
            var p = LocalDate(2027, 12, 1).plus(random.nextInt(0, 120), DateTimeUnit.DAY)
            var novena = NovenaRules.newNovena(NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.FOUR_DAY), p, 1, now)!!
            repeat(120) { step ->
                // given
                if (random.nextBoolean()) novena = mark(novena, novena.dayOn(p), p, RecordKind.ON_DAY)

                // when
                NovenaRules.continuePlan(novena, p)?.let { plan ->
                    val prayedBefore = novena.prayedDays()
                    novena = continued(novena, plan, p, "history $history step $step")

                    // then
                    assertNull(novena.missedRun(p), "answered")
                    assertEquals(prayedBefore, novena.prayedDays(), "이어 가기 never loses a record")
                }

                // then
                checkInvariants(novena, creationDay, "history $history step $step")
                p = p.plus(random.nextInt(1, 4), DateTimeUnit.DAY)
            }
        }
    }

    private fun mark(novena: Novena, day: Int?, p: LocalDate, kind: RecordKind): Novena {
        val record = day?.let { NovenaRules.recordFor(novena, it, p, kind, now) } ?: return novena
        return novena.copy(records = novena.records + (record.day to record))
    }

    /** [plan]을 적용하고 I3를 확인한다. */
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
