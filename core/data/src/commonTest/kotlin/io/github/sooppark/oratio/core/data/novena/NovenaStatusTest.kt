package io.github.sooppark.oratio.core.data.novena

import io.github.sooppark.oratio.core.data.time.PrayerDay
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Derived state: day status, the 기록이 없는 날 prompt, active slots and the 03:00 prayer day (docs/02 §8-4). */
class NovenaStatusTest {

    @Test
    fun statusFollowsRecordsImportAndToday() {
        // S 07-03; prayer day 07-08 is day 6.
        val novena = testNovena(
            importedThrough = 2,
            onDay = listOf(3),
            extra = listOf(NovenaDayRecord(4, RecordKind.MAKEUP, date("2026-07-08"), FIXED_INSTANT)),
        )
        val p = date("2026-07-08")
        assertEquals(
            listOf(
                NovenaDayStatus.IMPORTED, NovenaDayStatus.IMPORTED, NovenaDayStatus.DONE, NovenaDayStatus.MADE_UP,
                NovenaDayStatus.MISSED, NovenaDayStatus.TODAY, NovenaDayStatus.UPCOMING,
            ),
            (1..7).map { novena.status(it, p) },
        )
        assertEquals(NovenaDayStatus.UPCOMING, novena.status(54, p))
    }

    @Test
    fun missedRunIsTheTrailingUnrecordedDays() {
        // Days 1–11 prayed, 12–14 not; the prayer day 07-17 is day 15.
        val novena = testNovena(onDay = 1..11)
        val run = novena.missedRun(date("2026-07-17"))
        assertEquals(MissedRun(12..14, canContinue = true, endDateIfContinued = date("2026-08-28")), run)

        // An earlier gap stays 미완료 and is not asked about: only the trailing run counts.
        val withGap = testNovena(onDay = (1..5) + (7..11))
        assertEquals(12..14, withGap.missedRun(date("2026-07-17"))?.days)
        assertEquals(NovenaDayStatus.MISSED, withGap.status(6, date("2026-07-17")))

        // Nothing to ask about: everything recorded up to yesterday, or the first day is today.
        assertNull(testNovena(onDay = 1..14).missedRun(date("2026-07-17")))
        assertNull(testNovena().missedRun(date("2026-07-03")))
        // Imported days are never missing.
        assertNull(testNovena(importedThrough = 22).missedRun(date("2026-07-25")))
        assertEquals(23..23, testNovena(importedThrough = 22).missedRun(date("2026-07-26"))?.days)
    }

    @Test
    fun keepingMissedDaysStopsAskingForThoseDays() {
        val kept = testNovena(onDay = 1..11, ack = 14)
        assertNull(kept.missedRun(date("2026-07-17")))
        // The next day, only the newly passed day (15) is asked about; 12–14 stay 미완료.
        assertEquals(15..15, kept.missedRun(date("2026-07-18"))?.days)
        assertEquals(NovenaDayStatus.MISSED, kept.status(12, date("2026-07-18")))
    }

    @Test
    fun continueIsOfferedUnlessALaterDayHasARecord() {
        val p = date("2026-07-17") // day 15
        // Ticking today first does not take 이어 가기 away (review S1).
        val tickedToday = testNovena(onDay = (1..11) + 15)
        assertEquals(MissedRun(12..14, canContinue = true, endDateIfContinued = date("2026-08-28")), tickedToday.missedRun(p))
        // A record on a later day (written behind the rules' back) blocks it.
        val laterRecord = testNovena(
            onDay = 1..11,
            extra = listOf(NovenaDayRecord(16, RecordKind.ON_DAY, date("2026-07-18"), FIXED_INSTANT)),
        )
        assertFalse(laterRecord.missedRun(p)!!.canContinue)
        // So does a make-up on today's day.
        val makeupToday = testNovena(onDay = 1..11, extra = listOf(NovenaDayRecord(15, RecordKind.MAKEUP, p, FIXED_INSTANT)))
        assertFalse(makeupToday.missedRun(p)!!.canContinue)
    }

    @Test
    fun aRunAfterTheLastDayKeepsTheNovenaActive() {
        // 9-day novena 07-03..07-11, days 8–9 not recorded, the prayer day is the day after the end.
        val novena = testNovena(kind = NovenaKind.NINE, onDay = 1..7)
        val p = date("2026-07-12")
        assertEquals(date("2026-07-11"), novena.endDate)
        assertTrue(novena.isActive(p))
        assertEquals(MissedRun(8..9, canContinue = true, endDateIfContinued = date("2026-07-13")), novena.missedRun(p))
        assertNull(novena.dayOn(p))
    }

    @Test
    fun finishedArchivedAndSlotRules() {
        val p = date("2026-09-01")
        assertFalse(testNovena(onDay = 1..54).isActive(p), "every day prayed, end passed")
        assertTrue(testNovena(onDay = 1..54).isActive(date("2026-08-25")), "the last day itself")
        assertFalse(testNovena(onDay = 1..50, ack = 54).isActive(p), "ended, remaining days set aside by 보충하기")
        assertTrue(testNovena(onDay = 1..50).isActive(p), "ended with an unanswered run")
        assertFalse(testNovena(archived = true).isActive(date("2026-07-10")), "archived")
        assertTrue(testNovena(start = "2026-10-01").isActive(date("2026-09-20")), "starts later")
    }

    @Test
    fun countsPerStatus() {
        val novena = testNovena(
            importedThrough = 2,
            onDay = 3..10,
            extra = listOf(NovenaDayRecord(12, RecordKind.MAKEUP, date("2026-07-15"), FIXED_INSTANT)),
        )
        val p = date("2026-07-15") // day 13
        assertEquals(
            mapOf(
                NovenaDayStatus.IMPORTED to 2,
                NovenaDayStatus.DONE to 8,
                NovenaDayStatus.MISSED to 1,
                NovenaDayStatus.MADE_UP to 1,
                NovenaDayStatus.TODAY to 1,
                NovenaDayStatus.UPCOMING to 41,
            ),
            novena.counts(p),
        )
        assertEquals(11, novena.prayedDays())
    }

    @Test
    fun prayerDayBoundaryDecidesTheDay() {
        val novena = testNovena()
        val three = LocalTime(3, 0)
        fun dayAt(iso: String) = novena.dayOn(PrayerDay.of(LocalDateTime.parse(iso), three))

        assertEquals(27, dayAt("2026-07-30T02:59"))
        assertEquals(NovenaPhase.PETITION, novena.phase(27))
        assertEquals(28, dayAt("2026-07-30T03:00"))
        assertEquals(NovenaPhase.THANKSGIVING, novena.phase(28))
        assertEquals(27, dayAt("2026-07-29T23:59"))
        assertEquals(27, dayAt("2026-07-30T00:00"))
    }

    @Test
    fun movedBoundaryIsRespected() {
        val novena = testNovena()
        fun dayAt(iso: String, boundary: LocalTime) = novena.dayOn(PrayerDay.of(LocalDateTime.parse(iso), boundary))

        assertEquals(27, dayAt("2026-07-30T04:29", LocalTime(4, 30)))
        assertEquals(28, dayAt("2026-07-30T04:30", LocalTime(4, 30)))
        assertEquals(28, dayAt("2026-07-30T00:00", LocalTime(0, 0)))
        assertEquals(27, dayAt("2026-07-29T23:59", LocalTime(0, 0)))
    }
}
