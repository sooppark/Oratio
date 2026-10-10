package io.github.sooppark.oratio.core.data.novena

import io.github.sooppark.oratio.core.data.time.PrayerDay
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 파생 상태를 검증한다: 날의 상태, 기록이 없는 날 안내, 진행 중 자리, 03:00 기도일(docs/02 §8-4). */
class NovenaStatusTest {

    /** 날의 상태는 기록, 가져오기, 오늘을 따른다. */
    @Test
    fun statusFollowsRecordsImportAndToday() {
        // given: 시작 07-03, 기도일 07-08은 6일차다.
        val novena = testNovena(
            importedThrough = 2,
            onDay = listOf(3),
            extra = listOf(NovenaDayRecord(4, RecordKind.MAKEUP, date("2026-07-08"), FIXED_INSTANT)),
        )
        val p = date("2026-07-08")

        // when & then
        assertEquals(
            listOf(
                NovenaDayStatus.IMPORTED, NovenaDayStatus.IMPORTED, NovenaDayStatus.DONE, NovenaDayStatus.MADE_UP,
                NovenaDayStatus.MISSED, NovenaDayStatus.TODAY, NovenaDayStatus.UPCOMING,
            ),
            (1..7).map { novena.status(it, p) },
        )
        assertEquals(NovenaDayStatus.UPCOMING, novena.status(54, p))
    }

    /** 기록이 없는 구간은 끝에 이어진 기록 없는 날들이다. */
    @Test
    fun missedRunIsTheTrailingUnrecordedDays() {
        // given: 1–11일을 바쳤고 12–14일은 아니며, 기도일 07-17은 15일차다.
        val novena = testNovena(onDay = 1..11)

        // when
        val run = novena.missedRun(date("2026-07-17"))

        // then
        assertEquals(MissedRun(12..14, canContinue = true, endDateIfContinued = date("2026-08-28")), run)

        // given: 앞쪽의 빈 날은 미완료로 남고 묻지 않는다. 끝에 이어진 구간만 센다.
        val withGap = testNovena(onDay = (1..5) + (7..11))

        // when & then
        assertEquals(12..14, withGap.missedRun(date("2026-07-17"))?.days)
        assertEquals(NovenaDayStatus.MISSED, withGap.status(6, date("2026-07-17")))

        // when & then: 묻지 않는 경우다. 어제까지 모두 기록했거나 첫날이 오늘이다.
        assertNull(testNovena(onDay = 1..14).missedRun(date("2026-07-17")))
        assertNull(testNovena().missedRun(date("2026-07-03")))
        // 가져온 날은 빠진 날이 아니다.
        assertNull(testNovena(importedThrough = 22).missedRun(date("2026-07-25")))
        assertEquals(23..23, testNovena(importedThrough = 22).missedRun(date("2026-07-26"))?.days)
    }

    /** 빠진 날을 그대로 두면 그 날들은 더 묻지 않는다. */
    @Test
    fun keepingMissedDaysStopsAskingForThoseDays() {
        // given
        val kept = testNovena(onDay = 1..11, ack = 14)

        // when & then
        assertNull(kept.missedRun(date("2026-07-17")))
        // 다음 날에는 새로 지난 날(15)만 묻고, 12–14는 미완료로 남는다.
        assertEquals(15..15, kept.missedRun(date("2026-07-18"))?.days)
        assertEquals(NovenaDayStatus.MISSED, kept.status(12, date("2026-07-18")))
    }

    /** 이후 날에 기록이 없으면 이어 가기를 제안한다. */
    @Test
    fun continueIsOfferedUnlessALaterDayHasARecord() {
        // given
        val p = date("2026-07-17") // 15일차

        // when & then: 오늘을 먼저 표시해도 이어 가기는 사라지지 않는다(리뷰 S1).
        val tickedToday = testNovena(onDay = (1..11) + 15)
        assertEquals(MissedRun(12..14, canContinue = true, endDateIfContinued = date("2026-08-28")), tickedToday.missedRun(p))

        // given: 규칙 밖에서 쓴 이후 날의 기록은 이어 가기를 막는다.
        val laterRecord = testNovena(
            onDay = 1..11,
            extra = listOf(NovenaDayRecord(16, RecordKind.ON_DAY, date("2026-07-18"), FIXED_INSTANT)),
        )

        // when & then
        assertFalse(laterRecord.missedRun(p)!!.canContinue)

        // given: 오늘 날짜의 보충도 막는다.
        val makeupToday = testNovena(onDay = 1..11, extra = listOf(NovenaDayRecord(15, RecordKind.MAKEUP, p, FIXED_INSTANT)))

        // when & then
        assertFalse(makeupToday.missedRun(p)!!.canContinue)
    }

    /** 마지막 날 뒤에 기록 없는 구간이 있으면 기도는 계속 진행 중이다. */
    @Test
    fun aRunAfterTheLastDayKeepsTheNovenaActive() {
        // given: 9일 기도 07-03~07-11이고 8–9일은 기록이 없으며, 기도일은 끝난 다음 날이다.
        val novena = testNovena(kind = NovenaKind.NINE, onDay = 1..7)
        val p = date("2026-07-12")

        // when & then
        assertEquals(date("2026-07-11"), novena.endDate)
        assertTrue(novena.isActive(p))
        assertEquals(MissedRun(8..9, canContinue = true, endDateIfContinued = date("2026-07-13")), novena.missedRun(p))
        assertNull(novena.dayOn(p))
    }

    /** 끝났거나 보관한 기도와 자리 규칙을 확인한다. */
    @Test
    fun finishedArchivedAndSlotRules() {
        // given
        val p = date("2026-09-01")

        // when & then
        assertFalse(testNovena(onDay = 1..54).isActive(p), "every day prayed, end passed")
        assertTrue(testNovena(onDay = 1..54).isActive(date("2026-08-25")), "the last day itself")
        assertFalse(testNovena(onDay = 1..50, ack = 54).isActive(p), "ended, remaining days set aside by 보충하기")
        assertTrue(testNovena(onDay = 1..50).isActive(p), "ended with an unanswered run")
        assertFalse(testNovena(archived = true).isActive(date("2026-07-10")), "archived")
        assertTrue(testNovena(start = "2026-10-01").isActive(date("2026-09-20")), "starts later")
    }

    /** 상태별로 날 수를 센다. */
    @Test
    fun countsPerStatus() {
        // given
        val novena = testNovena(
            importedThrough = 2,
            onDay = 3..10,
            extra = listOf(NovenaDayRecord(12, RecordKind.MAKEUP, date("2026-07-15"), FIXED_INSTANT)),
        )
        val p = date("2026-07-15") // 13일차

        // when & then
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

    /** 기도일 경계가 날을 정한다. */
    @Test
    fun prayerDayBoundaryDecidesTheDay() {
        // given
        val novena = testNovena()
        val three = LocalTime(3, 0)
        fun dayAt(iso: String) = novena.dayOn(PrayerDay.of(LocalDateTime.parse(iso), three))

        // when & then
        assertEquals(27, dayAt("2026-07-30T02:59"))
        assertEquals(NovenaPhase.PETITION, novena.phase(27))
        assertEquals(28, dayAt("2026-07-30T03:00"))
        assertEquals(NovenaPhase.THANKSGIVING, novena.phase(28))
        assertEquals(27, dayAt("2026-07-29T23:59"))
        assertEquals(27, dayAt("2026-07-30T00:00"))
    }

    /** 옮긴 경계를 따른다. */
    @Test
    fun movedBoundaryIsRespected() {
        // given
        val novena = testNovena()
        fun dayAt(iso: String, boundary: LocalTime) = novena.dayOn(PrayerDay.of(LocalDateTime.parse(iso), boundary))

        // when & then
        assertEquals(27, dayAt("2026-07-30T04:29", LocalTime(4, 30)))
        assertEquals(28, dayAt("2026-07-30T04:30", LocalTime(4, 30)))
        assertEquals(28, dayAt("2026-07-30T00:00", LocalTime(0, 0)))
        assertEquals(27, dayAt("2026-07-29T23:59", LocalTime(0, 0)))
    }
}
