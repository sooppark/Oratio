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
 * 엔진 출력의 한국어 문구(설계 §6). 모든 문자열은 사람이 매일미사와 대조하기 전까지 초안이다(docs/07).
 * 이 테스트들은 초안을 고정해서, 감수를 거친 변경만 의도적으로 반영되게 한다.
 */
class KoreanLiturgicalTextTest {

    private val text = KoreanLiturgicalText

    /** 시간 전례 일의 한국어 제목을 확인한다. */
    @Test
    fun temporalTitles() {
        // when & then
        // 설계 §8.7; docs/02 §8-2 ("연중 제26주간 월요일"), docs/04 §8-3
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

    /** 시기·색·등급 어휘와 독서 주기, 성월 표시를 확인한다. */
    @Test
    fun labels() {
        // when & then
        assertEquals("연중 시기", text.season(LiturgicalSeason.ORDINARY))
        assertEquals("파스카 성삼일", text.season(LiturgicalSeason.TRIDUUM))
        assertEquals("녹색", text.color(LiturgicalColor.GREEN))
        assertEquals("홍색", text.color(LiturgicalColor.RED))
        assertEquals("대축일", text.grade(io.github.sooppark.oratio.core.liturgy.CelebrationGrade.SOLEMNITY))
        assertEquals("기념일", text.grade(io.github.sooppark.oratio.core.liturgy.CelebrationGrade.MEMORIAL))
        // 임시 주기 규칙(docs/07 F-16): 주일이나 대축일은 주일 주기, 연중 평일은 평일 주기, 그 밖에는 없다.
        assertEquals("2해", text.cycles(day("2026-09-28")))   // 연중 월요일
        assertEquals("2해", text.cycles(day("2026-10-01")))   // 기념일이 있는 연중 평일
        assertEquals("나해", text.cycles(day("2026-11-29")))  // 대림 제1주일(2027 전례력 해)
        assertEquals("", text.cycles(day("2026-12-02")))      // 대림 평일
        assertEquals("가해", text.cycles(day("2026-09-20")))  // 한국 순교자 대축일, 주일과 겹침
        assertEquals("가해", text.cycles(day("2026-04-05")))  // 부활 대축일
        assertEquals("나해", text.cycles(day("2026-12-08")))  // 평일의 대축일
        assertEquals("", text.cycles(day("2026-04-08")))      // 부활 팔일 축제 평일
        assertEquals("순교자 성월", text.devotionNote(day("2026-09-28")))
        assertEquals(null, text.devotionNote(day("2026-04-05")))
    }

    /** 오늘 화면(브랜치 D) 테스트가 쓰는 날짜들의 제목과 접근성 요약을 확인한다. */
    @Test
    fun branchDDates() {
        // when & then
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

    /** 시간 전례의 성모 기념일 둘은 성인 축일처럼 요일 줄을 유지한다. */
    @Test
    fun marianMemorialsOfTheProperOfTimeKeepTheWeekdayLine() {
        // when & then
        // DayTitle.secondary: 시간 전례의 성모 기념일 둘은 성인 축일처럼 요일 줄을 유지한다.
        // 그 밖의 시간 전례 전례일(대축일, 재의 수요일 등)에는 요일 줄이 없다(위의 2026-04-05).
        assertTitle(
            "2026-05-25",
            DayTitle("교회의 어머니 복되신 동정 마리아 기념일", "연중 제8주간 월요일", emptyList()),
        )
        assertTitle(
            "2026-06-13", // 파도바의 성 안토니오는 생략한다(docs/07 §F-3). 그래서 부가 줄도 없다
            DayTitle("티 없으신 성모 성심 기념일", "연중 제10주간 토요일", emptyList()),
        )
    }

    /** 기념 병기와 기원·신심 미사가 부가 줄(notes)에 실린다. */
    @Test
    fun notesCarryCommemorationsAndVotives() {
        // when & then
        assertTitle("2026-02-23", DayTitle("사순 제1주간 월요일", null, listOf("성 폴리카르포 주교 순교자 기념")))
        assertTitle("2026-02-17", DayTitle("연중 제6주간 화요일", null, listOf("설 기원 미사")))
        assertTitle("2026-09-25", DayTitle("연중 제25주간 금요일", null, listOf("한가위 수확 감사 미사")))
        assertTitle(
            "2026-07-05",
            DayTitle("연중 제14주일", null, listOf("한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 신심 미사")),
        )
    }

    /** 전례일 이름을 확인한다. */
    @Test
    fun celebrationNames() {
        // given
        val martyrs = day("2026-09-20").celebration!!

        // when & then
        assertName(CelebrationId.PALM_SUNDAY, "주님 수난 성지 주일", "2026-03-29")
        assertName(CelebrationId.ASH_WEDNESDAY, "재의 수요일", "2026-02-18")
        assertName(CelebrationId.ALL_SOULS, "죽은 모든 이를 기억하는 위령의 날", "2026-11-02")
        assertName(CelebrationId.HOLY_FAMILY, "예수, 마리아, 요셉의 성가정 축일", "2026-12-27")
        assertName(CelebrationId.ANNUNCIATION, "주님 탄생 예고 대축일", "2026-03-25")
        assertEquals("성 김대건 안드레아 사제와 성 정하상 바오로와 동료 순교자들", text.celebrationName(martyrs, withGrade = false))
    }

    /** 모든 이름이 있고, docs/04 항목만 자료 인용 상태다. */
    @Test
    fun everyNameIsPresentAndOnlyTheDocs04ItemsAreResearchCited() {
        // when
        val cited = CelebrationId.entries.filter { koName(it).review == Review.ResearchCited }.toSet()

        // then
        for (id in CelebrationId.entries) assertTrue(koName(id).base.isNotBlank(), "$id")
        for (id in VotiveMassId.entries) assertTrue(koVotiveName(id).base.isNotBlank(), "$id")
        assertEquals(
            setOf(CelebrationId.KOREAN_MARTYRS, CelebrationId.PAUL_YUN_JI_CHUNG_AND_COMPANIONS, CelebrationId.IMMACULATE_CONCEPTION),
            cited,
        )
        assertTrue(VotiveMassId.entries.all { koVotiveName(it).review == Review.ResearchCited })
        assertTrue(CelebrationId.entries.none { koName(it).review is Review.Compared }, "nothing is compared yet")
    }

    /** 2026·2027년의 모든 날에 제목이 있고 채우지 못한 틀이 없다. */
    @Test
    fun everyDayOf2026And2027HasATitle() {
        for (year in 2026..2027) {
            for (d in LiturgicalCalendar.daysIn(year)) {
                // when
                val title = text.title(d)

                // then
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
