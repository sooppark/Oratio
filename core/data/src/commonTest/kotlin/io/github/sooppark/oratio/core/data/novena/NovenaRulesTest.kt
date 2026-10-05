package io.github.sooppark.oratio.core.data.novena

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Every write decision (docs/02 §8-4 acceptance 6, 7, 10; review S1). */
class NovenaRulesTest {
    private val now = FIXED_INSTANT

    @Test
    fun todayAndPastDaysCanBeMarkedFutureCannot() {
        val novena = testNovena(importedThrough = 2)
        val p = date("2026-07-10") // day 8
        assertEquals(NovenaDayRecord(8, RecordKind.ON_DAY, date("2026-07-10"), now), NovenaRules.recordFor(novena, 8, p, RecordKind.ON_DAY, now))
        // "그날 바쳤어요" for a past day keeps the planned date, not today.
        assertEquals(NovenaDayRecord(5, RecordKind.ON_DAY, date("2026-07-07"), now), NovenaRules.recordFor(novena, 5, p, RecordKind.ON_DAY, now))
        assertNull(NovenaRules.recordFor(novena, 9, p, RecordKind.ON_DAY, now), "future day")
        assertNull(NovenaRules.recordFor(novena, 2, p, RecordKind.ON_DAY, now), "imported day")
        assertNull(NovenaRules.recordFor(novena, 0, p, RecordKind.ON_DAY, now))
        assertNull(NovenaRules.recordFor(novena, 55, p, RecordKind.ON_DAY, now))
    }

    @Test
    fun makeupIsForPastDaysAndRecordsToday() {
        val novena = testNovena()
        val p = date("2026-07-10") // day 8
        assertEquals(NovenaDayRecord(5, RecordKind.MAKEUP, p, now), NovenaRules.recordFor(novena, 5, p, RecordKind.MAKEUP, now))
        assertNull(NovenaRules.recordFor(novena, 8, p, RecordKind.MAKEUP, now), "today is not a make-up")
        assertNull(NovenaRules.recordFor(novena, 9, p, RecordKind.MAKEUP, now))
    }

    @Test
    fun continueRecordsAShiftToToday() {
        val p = date("2026-07-17") // day 15; 12–14 not recorded
        assertEquals(
            ContinuePlan(NovenaShift(seq = 1, fromDay = 12, newDate = p), movedFrom = null),
            NovenaRules.continuePlan(testNovena(onDay = 1..11), p),
        )
        val shifted = testNovena(onDay = 1..5, shifts = listOf(NovenaShift(3, 4, date("2026-07-07"))))
        assertEquals(4, NovenaRules.continuePlan(shifted, date("2026-07-20"))?.shift?.seq)

        assertNull(NovenaRules.continuePlan(testNovena(onDay = 1..14), p), "no run")
        val blocked = testNovena(onDay = 1..11, extra = listOf(NovenaDayRecord(16, RecordKind.ON_DAY, date("2026-07-18"), now)))
        assertNull(NovenaRules.continuePlan(blocked, p), "a later day has a record")

        val continued = NovenaRules.applyContinue(testNovena(onDay = 1..11), NovenaRules.continuePlan(testNovena(onDay = 1..11), p)!!)
        assertEquals(date("2026-07-13"), continued.plannedDate(11))
        assertEquals(p, continued.plannedDate(12))
        assertEquals(date("2026-08-28"), continued.endDate)
        assertEquals(NovenaDayStatus.TODAY, continued.status(12, p))
        assertNull(continued.missedRun(p))
    }

    @Test
    fun continueAfterTickingTodayKeepsTodaysRecordOnTheNewDay() {
        val p = date("2026-07-17") // day 15
        val tickedToday = testNovena(onDay = (1..11) + 15)
        val plan = NovenaRules.continuePlan(tickedToday, p)
        assertEquals(ContinuePlan(NovenaShift(1, 12, p), movedFrom = 15), plan)

        val continued = NovenaRules.applyContinue(tickedToday, plan!!)
        assertEquals(NovenaDayRecord(12, RecordKind.ON_DAY, p, now), continued.records[12])
        assertNull(continued.records[15])
        assertEquals(p, continued.plannedDate(12))
        assertEquals(NovenaDayStatus.DONE, continued.status(12, p))
        assertEquals(NovenaDayStatus.UPCOMING, continued.status(13, p))
        assertEquals(12, continued.dayOn(p))
        assertEquals(date("2026-08-28"), continued.endDate)
        assertNull(continued.missedRun(p))
    }

    @Test
    fun keepMissedAnswersThroughTheRunsLastDay() {
        assertEquals(14, NovenaRules.acknowledgeThrough(testNovena(onDay = 1..11), date("2026-07-17")))
        assertNull(NovenaRules.acknowledgeThrough(testNovena(onDay = 1..14), date("2026-07-17")))
    }

    @Test
    fun draftValidation() {
        val fiftyFour = NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY)
        assertNull(NovenaRules.validate(fiftyFour))
        assertNull(NovenaRules.validate(fiftyFour.copy(todayDay = 54)))
        assertEquals(DraftProblem.DAY_OUT_OF_RANGE, NovenaRules.validate(fiftyFour.copy(todayDay = 0)))
        assertEquals(DraftProblem.DAY_OUT_OF_RANGE, NovenaRules.validate(fiftyFour.copy(todayDay = 55)))
        assertEquals(DraftProblem.DAY_OUT_OF_RANGE, NovenaRules.validate(NovenaDraft(NovenaKind.NINE, MysteryCycle.NONE, todayDay = 10)))
        assertEquals(DraftProblem.CYCLE_NOT_ALLOWED, NovenaRules.validate(fiftyFour.copy(cycle = MysteryCycle.NONE)))
        assertNull(NovenaRules.validate(NovenaDraft(NovenaKind.NINE, MysteryCycle.FOUR_DAY, todayDay = 9)))

        assertNull(NovenaRules.normalizeIntention(null))
        assertNull(NovenaRules.normalizeIntention("  \n "))
        assertEquals(Intention("어머니의 건강을 위하여"), NovenaRules.normalizeIntention("  어머니의 건강을 위하여 \n"))
        assertEquals(500, NovenaRules.normalizeIntention("가".repeat(501))?.text?.length)
        // A surrogate pair is never cut in half: an emoji at characters 500–501 is dropped whole.
        val emoji = "🙏"
        assertEquals("가".repeat(499), NovenaRules.normalizeIntention("가".repeat(499) + emoji)?.text)
        assertEquals("가".repeat(498) + emoji, NovenaRules.normalizeIntention("가".repeat(498) + emoji + emoji)?.text)
        assertEquals("Intention(…)", Intention("비밀").toString())
    }

    @Test
    fun newAndImportedNovenas() {
        val p = date("2026-07-25")
        val fresh = NovenaRules.newNovena(NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.FOUR_DAY, intention = " 감사 "), p, id = 7, now = now)!!
        assertEquals(p, fresh.startDate)
        assertEquals(0, fresh.importedThrough)
        assertEquals(Intention("감사"), fresh.intention)
        assertEquals(1, fresh.dayOn(p))

        val imported = NovenaRules.newNovena(NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY, todayDay = 23), p, id = 8, now = now)!!
        assertEquals(date("2026-07-03"), imported.startDate)
        assertEquals(22, imported.importedThrough)
        assertEquals(23, imported.dayOn(p))
        assertEquals((1..22).map { NovenaDayStatus.IMPORTED }, (1..22).map { imported.status(it, p) })
        assertEquals(NovenaDayStatus.TODAY, imported.status(23, p))

        assertNull(NovenaRules.newNovena(NovenaDraft(NovenaKind.NINE, MysteryCycle.NONE, todayDay = 10), p, id = 9, now = now))
    }
}
