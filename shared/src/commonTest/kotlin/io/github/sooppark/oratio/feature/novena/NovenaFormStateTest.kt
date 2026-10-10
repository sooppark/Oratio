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
        // when
        val state = novenaFormUiState(NovenaFormMode.NEW, NovenaFormInput(), noon, "어머니", atCap = false)

        // then
        assertEquals("새 기도 시작", state.title)
        assertEquals("시작하기", state.submitLabel)
        assertEquals("7월 25일 (토)부터 시작해요.", state.startNote)
        assertEquals(NovenaDraft(NovenaKind.FIFTY_FOUR, MysteryCycle.THREE_DAY, 1, "어머니"), state.draft)
        assertTrue(state.canSubmit)

        // given: 02:30에는 경계 전이라 기도일이 아직 어제다(잠정 P11).
        val earlySnapshot = snapshotAt("2026-07-26T02:30")

        // when
        val early = novenaFormUiState(NovenaFormMode.NEW, NovenaFormInput(), earlySnapshot, "", atCap = false)

        // then
        assertEquals("새벽 3시까지는 어제 기도일로 쳐서, 7월 25일 (토)부터 시작해요.", early.startNote)

        // when & then
        assertFalse(novenaFormUiState(NovenaFormMode.NEW, NovenaFormInput(), noon, "", atCap = true).canSubmit)
    }

    @Test
    fun importDayRangeAndDerivedStart() {
        // when
        val state = import(NovenaFormInput(dayText = "23"))

        // then
        assertEquals("진행 중인 기도 가져오기", state.title)
        assertEquals("가져오기", state.submitLabel)
        assertEquals(23, state.draft?.todayDay)
        assertEquals(Pair("7", "3"), startFieldsForDay("23", NovenaKind.FIFTY_FOUR, day("2026-07-25")))

        // when & then
        listOf("1", "55", "0", "99").forEach { text ->
            assertEquals("2일째부터 54일째 사이로 적어 주세요.", import(NovenaFormInput(dayText = text)).problem, text)
            assertNull(startFieldsForDay(text, NovenaKind.FIFTY_FOUR, day("2026-07-25")), text)
        }
        assertEquals("2일째부터 9일째 사이로 적어 주세요.", import(NovenaFormInput(NovenaKind.NINE, dayText = "10")).problem)

        // when: 아직 아무것도 적지 않았다. 안내도 없고 시작할 것도 없다.
        val empty = import(NovenaFormInput())

        // then
        assertNull(empty.problem)
        assertNull(empty.draft)
        assertFalse(empty.canSubmit)
    }

    @Test
    fun importFromStartDate() {
        // when & then
        // 시작 날짜만 적으면 오늘의 일차가 나온다(리뷰 B1).
        assertEquals("23", dayForStartFields("7", "3", NovenaKind.FIFTY_FOUR, day("2026-07-25")))
        assertEquals(23, import(NovenaFormInput(monthText = "7", dateText = "3")).draft?.todayDay)
        // 해를 넘길 때: 2027-01-10에 적은 12월 20일은 지난해 12월이다.
        assertEquals("22", dayForStartFields("12", "20", NovenaKind.FIFTY_FOUR, day("2027-01-10")))
        assertEquals(Pair("12", "20"), startFieldsForDay("22", NovenaKind.FIFTY_FOUR, day("2027-01-10")))
        // 윤일.
        assertEquals("11", dayForStartFields("2", "29", NovenaKind.FIFTY_FOUR, day("2028-03-10")))
        assertEquals(Pair("2", "29"), startFieldsForDay("11", NovenaKind.FIFTY_FOUR, day("2028-03-10")))
        // 시작 날짜가 이전에 남은 일차보다 우선한다.
        assertEquals(23, import(NovenaFormInput(dayText = "5", monthText = "7", dateText = "3")).draft?.todayDay)

        // when: 날짜의 절반만 적었다. 조용히 기다린다.
        val half = import(NovenaFormInput(monthText = "7"))

        // then
        assertNull(half.problem)
        assertNull(half.draft)
    }

    @Test
    fun startDateOutOfRangeIsExplained() {
        // given
        val range = "시작한 날은 6월 2일 (화)부터 7월 24일 (금) 사이로 적어 주세요."

        // when & then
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
            // when
            val state = import(NovenaFormInput(monthText = month, dateText = date))

            // then
            assertEquals("시작한 날을 다시 확인해 주세요.", state.problem, "$month/$date")
            assertNull(state.draft)
        }
    }

    @Test
    fun anImpossibleDayNumberTypedOverAStartDateIsExplained() {
        // given: 7월 3일에서 23이 채워졌고, 그 뒤 일차 칸이 어떤 날도 가질 수 없는 숫자로 바뀌었다.
        listOf("60", "1", "0").forEach { text ->
            // when
            val state = import(NovenaFormInput(dayText = text, monthText = "7", dateText = "3"))

            // then
            assertEquals("2일째부터 54일째 사이로 적어 주세요.", state.problem, text)
            assertNull(state.summary, text)
            assertFalse(state.canSubmit, text)
        }

        // when & then
        // 바꾼 것이 아니라 비웠다면 시작 날짜가 여전히 23을 가리킨다.
        assertEquals(23, import(NovenaFormInput(dayText = "", monthText = "7", dateText = "3")).draft?.todayDay)
        // 범위를 벗어난 시작 날짜를 먼저 설명한다.
        assertEquals(
            "시작한 날은 6월 2일 (화)부터 7월 24일 (금) 사이로 적어 주세요.",
            import(NovenaFormInput(dayText = "60", monthText = "7", dateText = "25")).problem,
        )
    }

    @Test
    fun cyclesOfferedPerKind() {
        // when & then
        assertEquals(listOf(MysteryCycle.THREE_DAY, MysteryCycle.FOUR_DAY), import(NovenaFormInput(NovenaKind.FIFTY_FOUR)).cycles)
        assertEquals(
            listOf(MysteryCycle.NONE, MysteryCycle.THREE_DAY, MysteryCycle.FOUR_DAY),
            import(NovenaFormInput(NovenaKind.NINE)).cycles,
        )

        // when: 종류가 허용하지 않는 주기는 종류의 기본값으로 돌아간다.
        val state = novenaFormUiState(NovenaFormMode.NEW, NovenaFormInput(NovenaKind.FIFTY_FOUR, MysteryCycle.NONE), noon, "", false)

        // then
        assertEquals(MysteryCycle.THREE_DAY, state.cycle)
        assertEquals(MysteryCycle.THREE_DAY, state.draft?.cycle)
    }

    @Test
    fun theCycleFollowsTheKindUntilTheUserPicksOne() {
        // given
        fun new(input: NovenaFormInput) = novenaFormUiState(NovenaFormMode.NEW, input, noon, "", atCap = false)

        // when & then
        // 입력은 54일기도의 3일 주기로 열린다(P1).
        assertEquals(MysteryCycle.THREE_DAY, new(NovenaFormInput(NovenaKind.FIFTY_FOUR)).cycle)
        // 주기를 고르기 전에 9일기도로 바꾸면 9일기도의 기본값인 신비 안내 없음이 된다(P4).
        // 요약에 신비가 없으니 상세에도 묵주기도 안내가 없다.
        val nine = new(NovenaFormInput(NovenaKind.NINE))
        assertEquals(MysteryCycle.NONE, nine.cycle)
        assertEquals(MysteryCycle.NONE, nine.draft?.cycle)
        assertEquals("오늘은 1일째", nine.summary?.todayLine)
        assertEquals(MysteryCycle.NONE, import(NovenaFormInput(NovenaKind.NINE, dayText = "5")).draft?.cycle)
        // 사용자가 고른 주기는 종류가 바뀌어도 그 종류가 허용하는 동안 유지된다.
        assertEquals(MysteryCycle.THREE_DAY, new(NovenaFormInput(NovenaKind.NINE, MysteryCycle.THREE_DAY)).cycle)
        assertEquals(MysteryCycle.FOUR_DAY, new(NovenaFormInput(NovenaKind.NINE, MysteryCycle.FOUR_DAY)).draft?.cycle)
        // 9일기도에서 신비 안내 없음을 고른 뒤 54일기도로 갔다 돌아오면 3일 주기, 다시 신비 안내 없음이 된다.
        assertEquals(MysteryCycle.THREE_DAY, new(NovenaFormInput(NovenaKind.FIFTY_FOUR, MysteryCycle.NONE)).cycle)
        assertEquals(MysteryCycle.NONE, new(NovenaFormInput(NovenaKind.NINE, MysteryCycle.NONE)).cycle)
    }

    @Test
    fun summaryLine() {
        // when
        val imported = import(NovenaFormInput(dayText = "23")).summary

        // then
        assertEquals("7월 3일 (금) 시작 · 8월 25일 (화) 마침", imported?.datesLine)
        assertEquals("7월 3일 금요일에 시작해서 8월 25일 화요일에 마쳐요", imported?.spokenDatesLine)
        assertEquals("오늘은 23일째 · 청원 · 고통의 신비", imported?.todayLine)

        // when
        val nine = novenaFormUiState(NovenaFormMode.NEW, NovenaFormInput(NovenaKind.NINE), noon, "", false).summary

        // then
        assertEquals("7월 25일 (토) 시작 · 8월 2일 (일) 마침", nine?.datesLine)
        assertEquals("오늘은 1일째", nine?.todayLine)
        assertNull(import(NovenaFormInput(dayText = "60")).summary)
    }
}
