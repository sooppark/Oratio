package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.NovenaDayStatus
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.novena.NovenaPhase
import io.github.sooppark.oratio.core.designsystem.component.NovenaMark
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class NovenaCopyTest {
    @Test
    fun dayAndStatusWords() {
        assertEquals("12일째", NovenaCopy.dayName(12))
        assertEquals(listOf("54일기도", "9일기도"), NovenaKind.entries.map(NovenaCopy::kindName))
        assertEquals(listOf("청원", "감사"), NovenaPhase.entries.map(NovenaCopy::phaseName))
        assertEquals(listOf("3일 주기", "4일 주기", "신비 안내 없음"), MysteryCycle.entries.map(NovenaCopy::cycleName))
        assertEquals(
            listOf("완료", "보충", "가져옴", "미완료", "오늘", "예정"),
            NovenaDayStatus.entries.map(NovenaCopy::statusWord),
        )
        // Every status has its own mark and its own word: two states never look or read alike.
        assertEquals(NovenaMark.entries.toSet(), NovenaDayStatus.entries.map(NovenaCopy::mark).toSet())
        assertEquals(6, NovenaDayStatus.entries.map(NovenaCopy::statusWord).toSet().size)
        assertEquals(NovenaMark.entries, NovenaCopy.legend.keys.toList())
    }

    @Test
    fun spokenCellLabel() {
        val novena = novena() // 3일 주기: day 12 → 영광
        assertEquals("12일째, 7월 14일 화요일, 청원, 영광의 신비, 미완료", NovenaCopy.spokenCell(novena, 12, NovenaDayStatus.MISSED))
        assertEquals(
            "3일째, 7월 5일 일요일, 완료",
            NovenaCopy.spokenCell(novena(kind = NovenaKind.NINE), 3, NovenaDayStatus.DONE),
        )
    }

    @Test
    fun todayLineWithPhaseAndMystery() {
        assertEquals("12일째 · 청원 · 영광의 신비", NovenaCopy.dayLine(novena(), 12))
        assertEquals("28일째 · 감사 · 환희의 신비", NovenaCopy.dayLine(novena(), 28))
        assertEquals("3일째", NovenaCopy.dayLine(novena(kind = NovenaKind.NINE), 3))
        assertEquals("2일째 · 빛의 신비", NovenaCopy.dayLine(novena(kind = NovenaKind.NINE, cycle = MysteryCycle.FOUR_DAY), 2))
        assertEquals("7월 3일 (금) 시작 · 8월 25일 (화) 마침", NovenaCopy.datesLine(novena()))
        assertEquals("54일 중 11일 바쳤어요", NovenaCopy.progressLine(novena(importedThrough = 2, onDay = 3..11)))
    }

    @Test
    fun countsLineOmitsZeros() {
        assertEquals(
            "가져옴 2일 · 완료 8일 · 미완료 1일 · 오늘 1일 · 예정 42일",
            NovenaCopy.countsLine(
                mapOf(
                    NovenaDayStatus.UPCOMING to 42,
                    NovenaDayStatus.TODAY to 1,
                    NovenaDayStatus.MISSED to 1,
                    NovenaDayStatus.DONE to 8,
                    NovenaDayStatus.IMPORTED to 2,
                    NovenaDayStatus.MADE_UP to 0,
                ),
            ),
        )
    }

    @Test
    fun spokenFormsHaveNoSymbols() {
        // Review N1: ranges and dots are read unpredictably; spoken forms say them in words.
        assertEquals("청원 · 1–27일째", NovenaCopy.sectionTitle(NovenaPhase.PETITION, 1..27))
        assertEquals("청원, 1일째부터 27일째까지", NovenaCopy.spokenSectionTitle(NovenaPhase.PETITION, 1..27))
        assertEquals("1일째부터 9일째까지", NovenaCopy.spokenSectionTitle(null, 1..9))
        assertEquals("2026년 5월 1일 – 6월 23일", NovenaCopy.dateRange(day("2026-05-01"), day("2026-06-23")))
        assertEquals("2026년 5월 1일부터 6월 23일까지", NovenaCopy.spokenDateRange(day("2026-05-01"), day("2026-06-23")))
        assertEquals("2026년 12월 1일부터 2027년 1월 23일까지", NovenaCopy.spokenDateRange(day("2026-12-01"), day("2027-01-23")))
        assertEquals("7월 3일 금요일에 시작해서 8월 25일 화요일에 마쳐요", NovenaCopy.spokenDatesLine(novena()))

        val p = day("2026-07-17") // day 15
        val spoken = listOf(
            NovenaCopy.spokenSectionTitle(NovenaPhase.THANKSGIVING, 28..54),
            NovenaCopy.spokenDateRange(day("2026-05-01"), day("2026-06-23")),
            NovenaCopy.spokenDatesLine(novena()),
            NovenaCopy.spokenCell(novena(), 12, NovenaDayStatus.MISSED),
            NovenaCopy.spokenPastLine(novena(archived = true)),
            NovenaCopy.missedMessage(novena(onDay = 1..11).missedRun(p)!!, novena(), p),
        )
        spoken.forEach { line -> listOf("–", "·", "(", "→").forEach { symbol -> assertFalse(symbol in line, "'$symbol' in \"$line\"") } }
    }

    @Test
    fun dottedLinesAreSpokenWithPauses() {
        // The visible " · " lines that have no hand-written spoken form are read through spoken().
        val novena = novena(onDay = 1..11)
        val p = day("2026-07-14") // day 12
        listOf(
            NovenaCopy.dayLine(novena, 12) to "12일째, 청원, 영광의 신비", // list card
            NovenaCopy.todayIsDay(novena, 12) to "오늘은 12일째, 청원, 영광의 신비", // form summary
            NovenaCopy.todayTitle(novena, 12) to "12일째, 청원", // detail today card
            NovenaCopy.panelDetail(novena, 12) to "청원, 영광의 신비", // day panel
            NovenaCopy.listTitle(novena, sameKindActive = true) to "54일기도, 7월 3일 시작", // list card, prompt heading
            NovenaCopy.countsLine(novena.counts(p)) to "완료 11일, 오늘 1일, 예정 42일", // detail
        ).forEach { (visible, expected) -> assertEquals(expected, visible?.let(NovenaCopy::spoken), visible) }
        assertEquals(NovenaCopy.spokenDayLine(novena, 12), NovenaCopy.spoken(NovenaCopy.dayLine(novena, 12)))
        assertEquals("9일기도", NovenaCopy.spoken(NovenaCopy.listTitle(novena(kind = NovenaKind.NINE), sameKindActive = false)))
    }

    @Test
    fun missedPromptSaysWhatEachChoiceDoes() {
        val p = day("2026-07-17") // day 15; 12–14 not recorded
        val three = novena(onDay = 1..11)
        assertEquals(
            MissedPrompt(1, null, "12일째부터 14일째까지 3일은 아직 기록이 없어요", "12일째를 오늘 바치고, 마치는 날이 8월 25일에서 8월 28일로 바뀌어요."),
            missedPrompt(three, p),
        )
        val yesterday = novena(onDay = 1..13)
        assertEquals("어제(14일째)는 아직 기록이 없어요", missedPrompt(yesterday, p)?.message)
        // 9일기도 ended 07-11 with day 9 unrecorded: one day, not yesterday.
        val afterEnd = novena(kind = NovenaKind.NINE, onDay = 1..8)
        assertEquals("9일째는 아직 기록이 없어요", missedPrompt(afterEnd, p)?.message)
        // Ticked today first (review S1): today's prayer becomes the run's first day.
        val ticked = novena(onDay = (1..11) + 15)
        assertEquals(
            "오늘 바친 기도가 12일째가 되고, 마치는 날이 8월 25일에서 8월 28일로 바뀌어요.",
            missedPrompt(ticked, p)?.continueHint,
        )
    }
}
