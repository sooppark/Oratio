package io.github.sooppark.oratio.core.data.novena

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 모든 쓰기 결정을 검증한다(docs/02 §8-4 인수 조건 6, 7, 10, 리뷰 S1). */
class NovenaRulesTest {
    private val now = FIXED_INSTANT

    /** 오늘과 지난 날은 표시할 수 있고 미래는 할 수 없다. */
    @Test
    fun todayAndPastDaysCanBeMarkedFutureCannot() {
        // given
        val novena = testNovena(importedThrough = 2)
        val p = date("2026-07-10") // 8일차

        // when & then
        assertEquals(NovenaDayRecord(8, RecordKind.ON_DAY, date("2026-07-10"), now), NovenaRules.recordFor(novena, 8, p, RecordKind.ON_DAY, now))
        // 지난 날의 "그날 바쳤어요"는 오늘이 아니라 계획한 날짜를 남긴다.
        assertEquals(NovenaDayRecord(5, RecordKind.ON_DAY, date("2026-07-07"), now), NovenaRules.recordFor(novena, 5, p, RecordKind.ON_DAY, now))
        assertNull(NovenaRules.recordFor(novena, 9, p, RecordKind.ON_DAY, now), "future day")
        assertNull(NovenaRules.recordFor(novena, 2, p, RecordKind.ON_DAY, now), "imported day")
        assertNull(NovenaRules.recordFor(novena, 0, p, RecordKind.ON_DAY, now))
        assertNull(NovenaRules.recordFor(novena, 55, p, RecordKind.ON_DAY, now))
    }

    /** 보충은 지난 날에 하고 오늘 날짜로 기록한다. */
    @Test
    fun makeupIsForPastDaysAndRecordsToday() {
        // given
        val novena = testNovena()
        val p = date("2026-07-10") // 8일차

        // when & then
        assertEquals(NovenaDayRecord(5, RecordKind.MAKEUP, p, now), NovenaRules.recordFor(novena, 5, p, RecordKind.MAKEUP, now))
        assertNull(NovenaRules.recordFor(novena, 8, p, RecordKind.MAKEUP, now), "today is not a make-up")
        assertNull(NovenaRules.recordFor(novena, 9, p, RecordKind.MAKEUP, now))
    }

    /** 이어 가기는 오늘로 일정 이동을 기록한다. */
    @Test
    fun continueRecordsAShiftToToday() {
        // given
        val p = date("2026-07-17") // 15일차이며 12–14일은 기록이 없다

        // when & then
        assertEquals(
            ContinuePlan(NovenaShift(seq = 1, fromDay = 12, newDate = p), movedFrom = null),
            NovenaRules.continuePlan(testNovena(onDay = 1..11), p),
        )
        val shifted = testNovena(onDay = 1..5, shifts = listOf(NovenaShift(3, 4, date("2026-07-07"))))
        assertEquals(4, NovenaRules.continuePlan(shifted, date("2026-07-20"))?.shift?.seq)

        assertNull(NovenaRules.continuePlan(testNovena(onDay = 1..14), p), "no run")
        val blocked = testNovena(onDay = 1..11, extra = listOf(NovenaDayRecord(16, RecordKind.ON_DAY, date("2026-07-18"), now)))
        assertNull(NovenaRules.continuePlan(blocked, p), "a later day has a record")

        // when
        val continued = NovenaRules.applyContinue(testNovena(onDay = 1..11), NovenaRules.continuePlan(testNovena(onDay = 1..11), p)!!)

        // then
        assertEquals(date("2026-07-13"), continued.plannedDate(11))
        assertEquals(p, continued.plannedDate(12))
        assertEquals(date("2026-08-28"), continued.endDate)
        assertEquals(NovenaDayStatus.TODAY, continued.status(12, p))
        assertNull(continued.missedRun(p))
    }

    /** 오늘을 먼저 표시한 뒤 이어 가면 오늘 기록이 새 날에 남는다. */
    @Test
    fun continueAfterTickingTodayKeepsTodaysRecordOnTheNewDay() {
        // given
        val p = date("2026-07-17") // 15일차
        val tickedToday = testNovena(onDay = (1..11) + 15)

        // when
        val plan = NovenaRules.continuePlan(tickedToday, p)

        // then
        assertEquals(ContinuePlan(NovenaShift(1, 12, p), movedFrom = 15), plan)

        // when
        val continued = NovenaRules.applyContinue(tickedToday, plan!!)

        // then
        assertEquals(NovenaDayRecord(12, RecordKind.ON_DAY, p, now), continued.records[12])
        assertNull(continued.records[15])
        assertEquals(p, continued.plannedDate(12))
        assertEquals(NovenaDayStatus.DONE, continued.status(12, p))
        assertEquals(NovenaDayStatus.UPCOMING, continued.status(13, p))
        assertEquals(12, continued.dayOn(p))
        assertEquals(date("2026-08-28"), continued.endDate)
        assertNull(continued.missedRun(p))
    }

    /** 그대로 두기는 구간의 마지막 날까지 답한 것으로 한다. */
    @Test
    fun keepMissedAnswersThroughTheRunsLastDay() {
        // when & then
        assertEquals(14, NovenaRules.acknowledgeThrough(testNovena(onDay = 1..11), date("2026-07-17")))
        assertNull(NovenaRules.acknowledgeThrough(testNovena(onDay = 1..14), date("2026-07-17")))
    }

    /** 초안과 의향을 검증하고 정규화한다. */
    @Test
    fun draftValidation() {
        // given
        val fiftyFour = NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY)

        // when & then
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
        // 서로게이트 쌍을 반으로 자르지 않는다. 500–501번째 글자에 걸친 이모지는 통째로 버린다.
        val emoji = "🙏"
        assertEquals("가".repeat(499), NovenaRules.normalizeIntention("가".repeat(499) + emoji)?.text)
        assertEquals("가".repeat(498) + emoji, NovenaRules.normalizeIntention("가".repeat(498) + emoji + emoji)?.text)
        assertEquals("Intention(…)", Intention("비밀").toString())
    }

    /** 새로 시작한 기도와 가져온 기도를 만든다. */
    @Test
    fun newAndImportedNovenas() {
        // given
        val p = date("2026-07-25")

        // when
        val fresh = NovenaRules.newNovena(NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.FOUR_DAY, intention = " 감사 "), p, id = 7, now = now)!!

        // then
        assertEquals(p, fresh.startDate)
        assertEquals(0, fresh.importedThrough)
        assertEquals(Intention("감사"), fresh.intention)
        assertEquals(1, fresh.dayOn(p))

        // when
        val imported = NovenaRules.newNovena(NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY, todayDay = 23), p, id = 8, now = now)!!

        // then
        assertEquals(date("2026-07-03"), imported.startDate)
        assertEquals(22, imported.importedThrough)
        assertEquals(23, imported.dayOn(p))
        assertEquals((1..22).map { NovenaDayStatus.IMPORTED }, (1..22).map { imported.status(it, p) })
        assertEquals(NovenaDayStatus.TODAY, imported.status(23, p))

        // when & then
        assertNull(NovenaRules.newNovena(NovenaDraft(NovenaKind.NINE, MysteryCycle.NONE, todayDay = 10), p, id = 9, now = now))
    }
}
