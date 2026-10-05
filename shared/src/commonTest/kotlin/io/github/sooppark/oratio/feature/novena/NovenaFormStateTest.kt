package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.app.navigation.NovenaFormMode
import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.NovenaDraft
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 새 기도 시작 / 진행 중인 기도 가져오기 (docs/02 §8-4 acceptance 10, review B1). */
class NovenaFormStateTest {
    private val noon = snapshotAt("2026-07-25T12:00") // prayer day 07-25 (토)

    private fun import(input: NovenaFormInput, snapshot: TodaySnapshot = noon) =
        novenaFormUiState(NovenaFormMode.IMPORT, input, snapshot, intention = "", atCap = false)

    @Test
    fun newStartsOnTheShownPrayerDay() {
        val state = novenaFormUiState(NovenaFormMode.NEW, NovenaFormInput(), noon, "어머니", atCap = false)
        assertEquals("새 기도 시작", state.title)
        assertEquals("시작하기", state.submitLabel)
        assertEquals("7월 25일 (토)부터 시작해요.", state.startNote)
        assertEquals(NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY, 1, "어머니"), state.draft)
        assertTrue(state.canSubmit)

        // 02:30: before the boundary the prayer day is still yesterday (provisional P11).
        val early = novenaFormUiState(NovenaFormMode.NEW, NovenaFormInput(), snapshotAt("2026-07-26T02:30"), "", atCap = false)
        assertEquals("새벽 3시까지는 어제 기도일로 쳐서, 7월 25일 (토)부터 시작해요.", early.startNote)

        assertFalse(novenaFormUiState(NovenaFormMode.NEW, NovenaFormInput(), noon, "", atCap = true).canSubmit)
    }

    @Test
    fun importDayRangeAndDerivedStart() {
        val state = import(NovenaFormInput(dayText = "23"))
        assertEquals("진행 중인 기도 가져오기", state.title)
        assertEquals("가져오기", state.submitLabel)
        assertEquals(23, state.draft?.todayDay)
        assertEquals(Pair("7", "3"), startFieldsForDay("23", NovenaKind.FIFTY_FOUR, day("2026-07-25")))

        listOf("1", "55", "0", "99").forEach { text ->
            assertEquals("2일째부터 54일째 사이로 적어 주세요.", import(NovenaFormInput(dayText = text)).problem, text)
            assertNull(startFieldsForDay(text, NovenaKind.FIFTY_FOUR, day("2026-07-25")), text)
        }
        assertEquals("2일째부터 9일째 사이로 적어 주세요.", import(NovenaFormInput(NovenaKind.NINE, dayText = "10")).problem)
        // Nothing typed yet: no complaint, nothing to start.
        val empty = import(NovenaFormInput())
        assertNull(empty.problem)
        assertNull(empty.draft)
        assertFalse(empty.canSubmit)
    }

    @Test
    fun importFromStartDate() {
        // Typing only the start date gives today's day number (review B1).
        assertEquals("23", dayForStartFields("7", "3", NovenaKind.FIFTY_FOUR, day("2026-07-25")))
        assertEquals(23, import(NovenaFormInput(monthText = "7", dateText = "3")).draft?.todayDay)
        // Across the new year: 12월 20일 typed on 2027-01-10 is last December.
        assertEquals("22", dayForStartFields("12", "20", NovenaKind.FIFTY_FOUR, day("2027-01-10")))
        assertEquals(Pair("12", "20"), startFieldsForDay("22", NovenaKind.FIFTY_FOUR, day("2027-01-10")))
        // A leap day.
        assertEquals("11", dayForStartFields("2", "29", NovenaKind.FIFTY_FOUR, day("2028-03-10")))
        assertEquals(Pair("2", "29"), startFieldsForDay("11", NovenaKind.FIFTY_FOUR, day("2028-03-10")))
        // The start date wins over a day number left from before.
        assertEquals(23, import(NovenaFormInput(dayText = "5", monthText = "7", dateText = "3")).draft?.todayDay)
        // Only half of the date: wait quietly.
        val half = import(NovenaFormInput(monthText = "7"))
        assertNull(half.problem)
        assertNull(half.draft)
    }

    @Test
    fun startDateOutOfRangeIsExplained() {
        val range = "시작한 날은 6월 2일 (화)부터 7월 24일 (금) 사이로 적어 주세요."
        assertEquals(range, import(NovenaFormInput(monthText = "7", dateText = "25")).problem, "today is a new novena, not an import")
        assertNull(dayForStartFields("7", "25", NovenaKind.FIFTY_FOUR, day("2026-07-25")), "today fills in no day number")
        assertEquals(range, import(NovenaFormInput(monthText = "6", dateText = "1")).problem, "54 days back")
        assertNull(dayForStartFields("6", "1", NovenaKind.FIFTY_FOUR, day("2026-07-25")))
        assertEquals(54, import(NovenaFormInput(monthText = "6", dateText = "2")).draft?.todayDay, "the earliest start")
        assertEquals(
            "시작한 날은 7월 17일 (금)부터 7월 24일 (금) 사이로 적어 주세요.",
            import(NovenaFormInput(NovenaKind.NINE, monthText = "7", dateText = "15")).problem,
        )
        listOf("13" to "1", "6" to "31", "0" to "5").forEach { (month, date) ->
            val state = import(NovenaFormInput(monthText = month, dateText = date))
            assertEquals("시작한 날을 다시 확인해 주세요.", state.problem, "$month/$date")
            assertNull(state.draft)
        }
    }

    @Test
    fun anImpossibleDayNumberTypedOverAStartDateIsExplained() {
        // 23 filled in 7월 3일; then the day field was changed to a number no day can have.
        listOf("60", "1", "0").forEach { text ->
            val state = import(NovenaFormInput(dayText = text, monthText = "7", dateText = "3"))
            assertEquals("2일째부터 54일째 사이로 적어 주세요.", state.problem, text)
            assertNull(state.summary, text)
            assertFalse(state.canSubmit, text)
        }
        // Emptied rather than changed: the start date still says 23.
        assertEquals(23, import(NovenaFormInput(dayText = "", monthText = "7", dateText = "3")).draft?.todayDay)
        // A start date out of range is explained first.
        assertEquals(
            "시작한 날은 6월 2일 (화)부터 7월 24일 (금) 사이로 적어 주세요.",
            import(NovenaFormInput(dayText = "60", monthText = "7", dateText = "25")).problem,
        )
    }

    @Test
    fun cyclesOfferedPerKind() {
        assertEquals(listOf(MysteryCycle.THREE_DAY, MysteryCycle.FOUR_DAY), import(NovenaFormInput(NovenaKind.FIFTY_FOUR)).cycles)
        assertEquals(
            listOf(MysteryCycle.NONE, MysteryCycle.THREE_DAY, MysteryCycle.FOUR_DAY),
            import(NovenaFormInput(NovenaKind.NINE)).cycles,
        )
        // A cycle the kind does not allow falls back to the kind's default.
        val state = novenaFormUiState(NovenaFormMode.NEW, NovenaFormInput(NovenaKind.FIFTY_FOUR, MysteryCycle.NONE), noon, "", false)
        assertEquals(MysteryCycle.THREE_DAY, state.cycle)
        assertEquals(MysteryCycle.THREE_DAY, state.draft?.cycle)
    }

    @Test
    fun theCycleFollowsTheKindUntilTheUserPicksOne() {
        fun new(input: NovenaFormInput) = novenaFormUiState(NovenaFormMode.NEW, input, noon, "", atCap = false)
        // The form opens on 54일기도: 3일 주기 (P1).
        assertEquals(MysteryCycle.THREE_DAY, new(NovenaFormInput(NovenaKind.FIFTY_FOUR)).cycle)
        // Switching to 9일기도 before picking a cycle gives 9일기도's default, 신비 안내 없음 (P4):
        // no mystery in the summary, so no rosary guidance on the detail.
        val nine = new(NovenaFormInput(NovenaKind.NINE))
        assertEquals(MysteryCycle.NONE, nine.cycle)
        assertEquals(MysteryCycle.NONE, nine.draft?.cycle)
        assertEquals("오늘은 1일째", nine.summary?.todayLine)
        assertEquals(MysteryCycle.NONE, import(NovenaFormInput(NovenaKind.NINE, dayText = "5")).draft?.cycle)
        // A cycle the user picked stays when the kind changes, while the kind allows it.
        assertEquals(MysteryCycle.THREE_DAY, new(NovenaFormInput(NovenaKind.NINE, MysteryCycle.THREE_DAY)).cycle)
        assertEquals(MysteryCycle.FOUR_DAY, new(NovenaFormInput(NovenaKind.NINE, MysteryCycle.FOUR_DAY)).draft?.cycle)
        // 신비 안내 없음 picked for 9일기도, then 54일기도 and back: 3일 주기, then 신비 안내 없음 again.
        assertEquals(MysteryCycle.THREE_DAY, new(NovenaFormInput(NovenaKind.FIFTY_FOUR, MysteryCycle.NONE)).cycle)
        assertEquals(MysteryCycle.NONE, new(NovenaFormInput(NovenaKind.NINE, MysteryCycle.NONE)).cycle)
    }

    @Test
    fun summaryLine() {
        val imported = import(NovenaFormInput(dayText = "23")).summary
        assertEquals("7월 3일 (금) 시작 · 8월 25일 (화) 마침", imported?.datesLine)
        assertEquals("7월 3일 금요일에 시작해서 8월 25일 화요일에 마쳐요", imported?.spokenDatesLine)
        assertEquals("오늘은 23일째 · 청원 · 고통의 신비", imported?.todayLine)

        val nine = novenaFormUiState(NovenaFormMode.NEW, NovenaFormInput(NovenaKind.NINE), noon, "", false).summary
        assertEquals("7월 25일 (토) 시작 · 8월 2일 (일) 마침", nine?.datesLine)
        assertEquals("오늘은 1일째", nine?.todayLine)
        assertNull(import(NovenaFormInput(dayText = "60")).summary)
    }
}
