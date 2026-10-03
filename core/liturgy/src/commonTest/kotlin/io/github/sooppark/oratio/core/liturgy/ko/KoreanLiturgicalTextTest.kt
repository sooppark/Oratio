package io.github.sooppark.oratio.core.liturgy.ko

import io.github.sooppark.oratio.core.liturgy.CelebrationId
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason
import io.github.sooppark.oratio.core.liturgy.VotiveMassId
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Korean text of the engine's output (design §6). Every string is a draft until a person compares it with the
 * 매일미사 (docs/07); these tests pin the drafts so a reviewed change is deliberate.
 */
class KoreanLiturgicalTextTest {

    private val text = KoreanLiturgicalText

    @Test
    fun temporalTitles() {
        // design §8.7; docs/02 §8-2 ("연중 제26주간 월요일"), docs/04 §8-3
        assertTemporal("2026-09-28", "연중 제26주간 월요일")
        assertTemporal("2026-11-29", "대림 제1주일")
        assertTemporal("2026-03-17", "사순 제4주간 화요일")
        assertTemporal("2026-03-30", "성주간 월요일")
        assertTemporal("2026-04-08", "부활 팔일 축제 수요일")
        assertTemporal("2026-04-24", "부활 제3주간 금요일")
        assertTemporal("2026-02-19", "재의 수요일 후 목요일")
        assertTemporal("2026-12-29", "성탄 팔일 축제 제5일")
        assertTemporal("2026-12-17", "대림 제3주간 목요일")
        assertTemporal("2026-01-03", "1월 3일")
        assertTemporal("2026-01-05", "주님 공현 대축일 후 월요일")
        assertTemporal("2026-04-12", "부활 제2주일 (하느님의 자비 주일)")
        assertTemporal("2026-04-19", "부활 제3주일")
        assertTemporal("2026-01-12", "연중 제1주간 월요일")
        assertTemporal("2026-09-27", "연중 제26주일")
        assertTemporal("2026-03-15", "사순 제4주일")
    }

    @Test
    fun labels() {
        assertEquals("연중 시기", text.season(LiturgicalSeason.ORDINARY))
        assertEquals("파스카 성삼일", text.season(LiturgicalSeason.TRIDUUM))
        assertEquals("녹색", text.color(LiturgicalColor.GREEN))
        assertEquals("홍색", text.color(LiturgicalColor.RED))
        assertEquals("대축일", text.grade(io.github.sooppark.oratio.core.liturgy.CelebrationGrade.SOLEMNITY))
        assertEquals("기념일", text.grade(io.github.sooppark.oratio.core.liturgy.CelebrationGrade.MEMORIAL))
        // Provisional cycle rule (docs/07 F-16): Sunday or solemnity → Sunday cycle; OT weekday → weekday cycle; else none.
        assertEquals("2해", text.cycles(day("2026-09-28")))   // OT Monday
        assertEquals("2해", text.cycles(day("2026-10-01")))   // OT weekday with a memorial
        assertEquals("나해", text.cycles(day("2026-11-29")))  // Advent I Sunday (liturgical year 2027)
        assertEquals("", text.cycles(day("2026-12-02")))      // Advent weekday
        assertEquals("가해", text.cycles(day("2026-09-20")))  // Korean martyrs, solemnity on a Sunday
        assertEquals("가해", text.cycles(day("2026-04-05")))  // Easter Sunday
        assertEquals("나해", text.cycles(day("2026-12-08")))  // solemnity on a weekday
        assertEquals("", text.cycles(day("2026-04-08")))      // Easter octave weekday
        assertEquals("순교자 성월", text.devotionNote(day("2026-09-28")))
        assertEquals(null, text.devotionNote(day("2026-04-05")))
    }

    @Test
    fun branchDDates() {
        // The dates the Today screen (branch D) shows in its tests.
        assertTitle("2026-09-28", DayTitle("연중 제26주간 월요일", null, emptyList()))
        assertTitle(
            "2026-05-29",
            DayTitle("복자 윤지충 바오로와 동료 순교자들 기념일", "연중 제8주간 금요일", emptyList()),
        )
        assertTitle(
            "2026-09-20",
            DayTitle("성 김대건 안드레아 사제와 성 정하상 바오로와 동료 순교자들 대축일", "연중 제25주일", emptyList()),
        )
        assertTitle("2026-04-05", DayTitle("주님 부활 대축일", null, emptyList()))
        assertTitle(
            "2026-12-08",
            DayTitle("한국 교회의 수호자, 원죄 없이 잉태되신 복되신 동정 마리아 대축일", "대림 제2주간 화요일", emptyList()),
        )
        assertEquals("연중 시기, 녹색, 연중 제26주간 월요일", text.accessibilitySummary(day("2026-09-28"))) // docs/02 §8-2
        assertEquals(
            "연중 시기, 홍색, 복자 윤지충 바오로와 동료 순교자들 기념일, 연중 제8주간 금요일",
            text.accessibilitySummary(day("2026-05-29")),
        )
        assertEquals("부활 시기, 백색, 주님 부활 대축일", text.accessibilitySummary(day("2026-04-05")))
    }

    @Test
    fun marianMemorialsOfTheProperOfTimeKeepTheWeekdayLine() {
        // DayTitle.secondary: the two Marian memorials of the Proper of Time keep the weekday line, like a saint's day.
        // The other Proper of Time celebrations (solemnities, Ash Wednesday, …) have none (2026-04-05 above).
        assertTitle(
            "2026-05-25",
            DayTitle("교회의 어머니 복되신 동정 마리아 기념일", "연중 제8주간 월요일", emptyList()),
        )
        assertTitle(
            "2026-06-13", // Anthony of Padua is left out (docs/07 §F-3), so no note either
            DayTitle("티 없으신 성모 성심 기념일", "연중 제10주간 토요일", emptyList()),
        )
    }

    @Test
    fun notesCarryCommemorationsAndVotives() {
        assertTitle("2026-02-23", DayTitle("사순 제1주간 월요일", null, listOf("성 폴리카르포 주교 순교자 기념")))
        assertTitle("2026-02-17", DayTitle("연중 제6주간 화요일", null, listOf("설 기원 미사")))
        assertTitle("2026-09-25", DayTitle("연중 제25주간 금요일", null, listOf("한가위 수확 감사 미사")))
        assertTitle(
            "2026-07-05",
            DayTitle("연중 제14주일", null, listOf("한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 신심 미사")),
        )
    }

    @Test
    fun celebrationNames() {
        assertName(CelebrationId.PALM_SUNDAY, "주님 수난 성지 주일", "2026-03-29")
        assertName(CelebrationId.ASH_WEDNESDAY, "재의 수요일", "2026-02-18")
        assertName(CelebrationId.ALL_SOULS, "죽은 모든 이를 기억하는 위령의 날", "2026-11-02")
        assertName(CelebrationId.HOLY_FAMILY, "예수, 마리아, 요셉의 성가정 축일", "2026-12-27")
        assertName(CelebrationId.ANNUNCIATION, "주님 탄생 예고 대축일", "2026-03-25")
        val martyrs = day("2026-09-20").celebration!!
        assertEquals("성 김대건 안드레아 사제와 성 정하상 바오로와 동료 순교자들", text.celebrationName(martyrs, withGrade = false))
    }

    @Test
    fun everyNameIsPresentAndOnlyTheDocs04ItemsAreResearchCited() {
        for (id in CelebrationId.entries) assertTrue(koName(id).base.isNotBlank(), "$id")
        for (id in VotiveMassId.entries) assertTrue(koVotiveName(id).base.isNotBlank(), "$id")
        val cited = CelebrationId.entries.filter { koName(it).review == Review.ResearchCited }.toSet()
        assertEquals(
            setOf(CelebrationId.KOREAN_MARTYRS, CelebrationId.PAUL_YUN_JI_CHUNG_AND_COMPANIONS, CelebrationId.IMMACULATE_CONCEPTION),
            cited,
        )
        assertTrue(VotiveMassId.entries.all { koVotiveName(it).review == Review.ResearchCited })
        assertTrue(CelebrationId.entries.none { koName(it).review is Review.Compared }, "nothing is compared yet")
    }

    @Test
    fun everyDayOf2026And2027HasATitle() {
        for (year in 2026..2027) {
            for (d in LiturgicalCalendar.daysIn(year)) {
                val title = text.title(d)
                assertTrue(title.primary.isNotBlank(), "${d.date}")
                assertTrue(title.primary.none { it == '{' || it == '}' }, "unfilled template on ${d.date}: ${title.primary}")
                assertTrue(text.accessibilitySummary(d).isNotBlank())
            }
        }
    }

    private fun day(iso: String) = LiturgicalCalendar.dayOf(LocalDate.parse(iso))

    private fun assertTemporal(iso: String, expected: String) {
        assertEquals(expected, text.temporalTitle(day(iso).temporal!!), iso)
    }

    private fun assertTitle(iso: String, expected: DayTitle) {
        assertEquals(expected, text.title(day(iso)), iso)
    }

    private fun assertName(id: CelebrationId, expected: String, iso: String) {
        val celebration = day(iso).celebration
        assertEquals(id, celebration?.id, iso)
        assertEquals(expected, text.celebrationName(celebration!!), iso)
    }
}
