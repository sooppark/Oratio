package com.soo.oratio.feature.today

import com.soo.oratio.core.data.novena.NovenaKind
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.data.settings.ChecklistItem
import com.soo.oratio.core.data.time.PrayerDay
import com.soo.oratio.core.data.time.TodaySnapshot
import com.soo.oratio.core.designsystem.OratioAccent
import com.soo.oratio.core.designsystem.component.LiturgicalDayEmphasis
import com.soo.oratio.core.liturgy.LiturgicalCalendar
import com.soo.oratio.core.liturgy.LiturgicalColor
import com.soo.oratio.core.liturgy.LiturgicalDay
import com.soo.oratio.core.liturgy.LiturgicalSeason
import com.soo.oratio.core.liturgy.ko.KoreanLiturgicalText
import com.soo.oratio.feature.novena.novena
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TodayUiStateTest {
    private val three = LocalTime(3, 0)

    /** 서울 현지 시각 [iso]에 TodayProvider가 내보낼 스냅숏이다. */
    private fun snapshot(iso: String, boundary: LocalTime = three): TodaySnapshot {
        val now = LocalDateTime.parse(iso)
        return TodaySnapshot(now.date, PrayerDay.of(now, boundary), TimeZone.of("Asia/Seoul"), boundary)
    }

    private fun state(iso: String, settings: AppSettings = AppSettings(), done: Set<ChecklistItem> = emptySet()) =
        buildTodayUiState(snapshot(iso), settings, done)

    private fun TodayUiState.labels(): List<String> = checklist.rows.map { it.label }

    @Test
    fun ordinaryWeekday() {
        // given
        val date = LocalDate(2026, 10, 3)

        // when & then
        assertEquals(
            TodayUiState(
                calendarDate = date,
                dateLabel = "10월 3일 토요일",
                header = TodayHeader(
                    seasonLabel = "연중 시기",
                    colorLabel = "녹색",
                    colorAccent = OratioAccent.Green,
                    dayLabel = "연중 제26주간 토요일",
                    celebration = null,
                    rankLabel = null,
                    emphasis = LiturgicalDayEmphasis.Ordinary,
                    notes = emptyList(),
                    cycles = "독서 주기 2해", // 연중 평일은 평일 주기만 보인다(docs/07 F-16)
                ),
                devotion = "10월 묵주 기도 성월",
                checklist = TodayChecklist(
                    prayerDay = date,
                    title = "오늘의 기도",
                    note = null,
                    rows = listOf(
                        TodayChecklistRow(ChecklistItem.ANGELUS, "삼종기도", done = false),
                        TodayChecklistRow(ChecklistItem.ROSARY, "묵주기도", done = false),
                    ),
                ),
                linkFailure = null,
            ),
            state("2026-10-03T14:00:00"),
        )
    }

    @Test
    fun headerIsReadAsOnePhrase() {
        // when
        val header = state("2026-10-03T14:00:00").header

        // then
        assertEquals("연중 시기, 녹색, 연중 제26주간 토요일", header.spokenLabel)
        // 축일이 없으면 컴포넌트의 문구는 포매터의 요약과 같다.
        assertEquals(KoreanLiturgicalText.accessibilitySummary(LiturgicalCalendar.dayOf(LocalDate(2026, 10, 3))), header.spokenLabel)
        assertEquals(
            "연중 시기, 홍색, 연중 제8주간 금요일, 복자 윤지충 바오로와 동료 순교자들, 기념일",
            state("2026-05-29T09:00:00").header.spokenLabel,
        )
    }

    @Test
    fun beforeTheBoundaryTheHeaderIsTodayAndTheChecklistYesterday() {
        // when
        val night = state("2026-10-03T02:30:00", done = emptySet())

        // then
        assertEquals(LocalDate(2026, 10, 3), night.calendarDate)
        assertEquals("10월 3일 토요일", night.dateLabel)
        assertEquals("연중 제26주간 토요일", night.header.dayLabel)
        assertEquals(LocalDate(2026, 10, 2), night.checklist.prayerDay)
        assertEquals("어제의 기도 · 10월 2일 (금)", night.checklist.title)
        assertEquals("새벽 3시까지는 어제 기도로 기록돼요", night.checklist.note)

        // when
        val morning = state("2026-10-03T03:00:00")

        // then
        assertEquals(LocalDate(2026, 10, 3), morning.checklist.prayerDay)
        assertEquals("오늘의 기도", morning.checklist.title)
        assertNull(morning.checklist.note)
        assertEquals(night.header, morning.header)
    }

    @Test
    fun easterSundayAtOneInTheMorning() {
        // when
        val night = state("2026-04-05T01:00:00")

        // then
        // 머리말은 부활 대축일(달력 날짜)이다 …
        assertEquals("부활 시기", night.header.seasonLabel)
        assertEquals("백색", night.header.colorLabel)
        assertEquals(OratioAccent.Gold, night.header.colorAccent)
        assertEquals("주님 부활", night.header.celebration)
        assertEquals("대축일", night.header.rankLabel)
        assertEquals(LiturgicalDayEmphasis.Solemnity, night.header.emphasis)
        // … 체크리스트는 성토요일(기도일)의 것이라 아직 평소의 삼종기도다.
        assertEquals("어제의 기도 · 4월 4일 (토)", night.checklist.title)
        assertEquals(listOf("삼종기도", "묵주기도"), night.labels())

        // when
        val morning = state("2026-04-05T03:00:00")

        // then
        assertEquals("오늘의 기도", morning.checklist.title)
        assertEquals(listOf("부활 삼종기도", "묵주기도"), morning.labels())
    }

    @Test
    fun mondayAfterPentecostAtHalfPastMidnight() {
        // when
        val night = state("2026-05-25T00:30:00")

        // then
        // 머리말은 다시 연중 시기다(교회의 어머니 복되신 동정 마리아, 기념일) …
        assertEquals("연중 시기", night.header.seasonLabel)
        assertEquals("백색", night.header.colorLabel)
        assertEquals("교회의 어머니 복되신 동정 마리아", night.header.celebration)
        assertEquals("기념일", night.header.rankLabel)
        assertEquals("연중 제8주간 월요일", night.header.dayLabel)
        assertEquals(LiturgicalDayEmphasis.Celebration, night.header.emphasis)
        // … 체크리스트는 아직 성령 강림 대축일의 것이라 03:00까지 부활 삼종기도다.
        assertEquals("어제의 기도 · 5월 24일 (일)", night.checklist.title)
        assertEquals(listOf("부활 삼종기도", "묵주기도"), night.labels())

        assertEquals(listOf("삼종기도", "묵주기도"), state("2026-05-25T03:00:00").labels())
    }

    @Test
    fun memorialHeaderNamesItsOwnColour() {
        // when
        val header = state("2026-05-29T09:00:00").header

        // then
        assertEquals(
            TodayHeader(
                seasonLabel = "연중 시기",
                colorLabel = "홍색",
                colorAccent = OratioAccent.Red, // 색 견본이다. 테마는 녹색으로 유지된다(ThemeAccentTest)
                dayLabel = "연중 제8주간 금요일",
                celebration = "복자 윤지충 바오로와 동료 순교자들",
                rankLabel = "기념일",
                emphasis = LiturgicalDayEmphasis.Celebration,
                notes = emptyList(),
                cycles = "독서 주기 2해", // 연중 평일은 평일 주기만 보인다(docs/07 F-16)
            ),
            header,
        )
        assertEquals("5월 성모 성월", state("2026-05-29T09:00:00").devotion)
    }

    @Test
    fun solemnitiesAreEmphasised() {
        // when
        val martyrs = state("2026-09-20T09:00:00").header

        // then
        assertEquals("홍색", martyrs.colorLabel)
        assertEquals("성 김대건 안드레아 사제와 성 정하상 바오로와 동료 순교자들", martyrs.celebration)
        assertEquals("대축일", martyrs.rankLabel)
        assertEquals("연중 제25주일", martyrs.dayLabel)
        assertEquals(LiturgicalDayEmphasis.Solemnity, martyrs.emphasis)

        // when
        val immaculate = state("2026-12-08T09:00:00").header

        // then
        assertEquals("대림 시기", immaculate.seasonLabel)
        assertEquals("백색", immaculate.colorLabel)
        assertEquals(OratioAccent.Gold, immaculate.colorAccent)
        assertEquals("한국 교회의 수호자, 원죄 없이 잉태되신 복되신 동정 마리아", immaculate.celebration)
        assertEquals("대림 제2주간 화요일", immaculate.dayLabel)
        assertEquals(LiturgicalDayEmphasis.Solemnity, immaculate.emphasis)
        assertEquals("독서 주기 나해", immaculate.cycles) // 대축일은 주일 주기만 보인다
        assertNull(state("2026-12-02T09:00:00").header.cycles) // 대림 평일은 주기를 보이지 않는다
    }

    @Test
    fun votiveAndDevotionalMassesAreExtraLinesNotTheTitle() {
        // when
        val seollal = state("2026-02-17T09:00:00").header

        // then
        assertEquals("연중 제6주간 화요일", seollal.dayLabel)
        assertNull(seollal.celebration)
        assertEquals("녹색", seollal.colorLabel)
        assertEquals(listOf("설 기원 미사"), seollal.notes)

        // when
        val july5 = state("2026-07-05T09:00:00").header

        // then
        assertEquals("연중 제14주일", july5.dayLabel)
        assertNull(july5.celebration)
        assertNull(july5.rankLabel) // 신심 미사이며 대축일이 아니다
        assertEquals(listOf("한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 신심 미사"), july5.notes)
    }

    @Test
    fun devotionMonthIsAWordsOnlyLine() {
        // when & then
        assertEquals("9월 순교자 성월", state("2026-09-28T09:00:00").devotion)
        assertEquals("11월 위령 성월", state("2026-11-02T09:00:00").devotion)
        assertNull(state("2026-04-05T09:00:00").devotion)
        // 10/1 자정 직후에는 기도일이 아직 9/30이지만 이 줄은 10월의 것이다.
        assertEquals("10월 묵주 기도 성월", state("2026-10-01T00:30:00").devotion)
    }

    @Test
    fun checklistShowsTheEnabledItemsInOrderWithTheirRecords() {
        // given
        val settings = AppSettings(enabledChecklist = setOf(ChecklistItem.EXAMEN, ChecklistItem.ANGELUS, ChecklistItem.MORNING))

        // when
        val rows = state("2026-10-03T21:00:00", settings, done = setOf(ChecklistItem.MORNING, ChecklistItem.ROSARY)).checklist.rows

        // then
        assertEquals(
            listOf(
                TodayChecklistRow(ChecklistItem.ANGELUS, "삼종기도", done = false),
                TodayChecklistRow(ChecklistItem.MORNING, "아침기도", done = true),
                // 묵주기도는 바쳤지만 꺼져 있으므로 보이지 않는다.
                TodayChecklistRow(ChecklistItem.EXAMEN, "성찰", done = false),
            ),
            rows,
        )

        // when
        val all = state("2026-10-03T21:00:00", AppSettings(enabledChecklist = ChecklistItem.entries.toSet())).labels()

        // then
        assertEquals(listOf("삼종기도", "아침기도", "저녁기도", "묵주기도", "성찰"), all)
    }

    @Test
    fun nothingTurnedOnMeansAnEmptyChecklist() {
        // when
        val checklist = state("2026-10-03T21:00:00", AppSettings(enabledChecklist = emptySet()), done = setOf(ChecklistItem.ROSARY)).checklist

        // then
        assertTrue(checklist.rows.isEmpty())
        assertEquals("오늘의 기도", checklist.title)
    }

    @Test
    fun easterAngelusOnlyOnPrayerDaysOfEasterTime() {
        // docs/02 §8-2: 부활 삼종기도는 부활 시기(부활 대축일부터 성령 강림까지)에만 쓰고 그 밖에는 쓰지 않는다.
        LiturgicalCalendar.daysIn(2026).forEach { day ->
            // given
            val inEasterTime = day.date in LocalDate(2026, 4, 5)..LocalDate(2026, 5, 24)

            // when
            val label = checklistLabel(ChecklistItem.ANGELUS, day.season)

            // then
            assertEquals(if (inEasterTime) "부활 삼종기도" else "삼종기도", label, day.date.toString())
        }
        ChecklistItem.entries.filter { it != ChecklistItem.ANGELUS }.forEach { item ->
            // when & then
            assertEquals(checklistLabel(item, LiturgicalSeason.ORDINARY), checklistLabel(item, LiturgicalSeason.EASTER))
        }
    }

    @Test
    fun headerAndChecklistAskTheCalendarForTheirOwnDays() {
        // given
        val snapshot = snapshot("2026-10-03T01:00:00")
        val asked = mutableListOf<LocalDate>()
        val fake = { date: LocalDate ->
            asked += date
            val season = if (date == snapshot.prayerDay) LiturgicalSeason.EASTER else LiturgicalSeason.ADVENT
            LiturgicalDay(date, season, LiturgicalColor.VIOLET)
        }

        // when
        val state = buildTodayUiState(snapshot, AppSettings(), emptySet(), fake)

        // then
        assertEquals(setOf(LocalDate(2026, 10, 3), LocalDate(2026, 10, 2)), asked.toSet())
        assertEquals("대림 시기", state.header.seasonLabel)
        assertEquals("부활 삼종기도", state.checklist.rows.first().label)
    }

    @Test
    fun boundaryNoteFollowsTheSetting() {
        // when
        val late = buildTodayUiState(snapshot("2026-10-03T04:00:00", LocalTime(4, 30)), AppSettings(), emptySet())

        // then
        assertEquals("새벽 4시 30분까지는 어제 기도로 기록돼요", late.checklist.note)
        assertEquals("자정", boundaryLabel(LocalTime(0, 0)))
        assertEquals("새벽 5시", boundaryLabel(LocalTime(5, 0)))
    }

    @Test
    fun dateLabels() {
        // when & then
        assertEquals("1월 1일 금요일", koreanDateLabel(LocalDate(2027, 1, 1)))
        assertEquals("12월 25일 금요일", koreanDateLabel(LocalDate(2026, 12, 25)))
        assertEquals("2월 29일 화요일", koreanDateLabel(LocalDate(2028, 2, 29)))
        assertEquals("10월 2일 (금)", koreanShortDateLabel(LocalDate(2026, 10, 2)))
        assertEquals("4월 5일 (일)", koreanShortDateLabel(LocalDate(2026, 4, 5)))
    }

    // ---- 진행 중인 54일·9일기도 (F3) ----

    @Test
    fun novenaRowsFollowThePrayerDay() {
        // given
        val novenas = listOf(novena(start = "2026-07-03", onDay = 1..26))

        // when
        val before = buildTodayUiState(snapshot("2026-07-30T02:59:00"), AppSettings(), emptySet(), novenas = novenas)

        // then
        assertEquals(before.checklist.prayerDay, before.novenas?.prayerDay)
        assertEquals(
            listOf(TodayNovenaRow(1, 27, "54일기도", "27일째 · 청원 · 영광의 신비", done = false)),
            before.novenas?.rows,
        )

        // when
        val after = buildTodayUiState(snapshot("2026-07-30T03:00:00"), AppSettings(), emptySet(), novenas = novenas)

        // then
        assertEquals(LocalDate(2026, 7, 30), after.novenas?.prayerDay)
        // 27일째에 기록이 없으므로, 28일째는 그 날을 묻는 안내와 함께 행 위에 나온다.
        assertEquals(listOf(28), after.novenas?.rows?.map { it.day })
        assertEquals("어제(27일째)는 아직 기록이 없어요", after.novenas?.prompts?.single()?.message)

        // when
        val ticked = buildTodayUiState(snapshot("2026-07-30T12:00:00"), AppSettings(), emptySet(), novenas = listOf(novena(onDay = 1..28)))

        // then
        assertEquals(true, ticked.novenas?.rows?.single()?.done)
    }

    @Test
    fun noNovenaSectionWithoutActiveNovenas() {
        // given
        val at = snapshot("2026-09-10T12:00:00")
        val finished = novena(start = "2026-07-03", onDay = 1..54)
        val archived = novena(start = "2026-09-01", archived = true, id = 2)
        val upcoming = novena(start = "2026-09-20", id = 3)

        // when & then
        assertNull(buildTodayUiState(at, AppSettings(), emptySet()).novenas)
        assertNull(buildTodayUiState(at, AppSettings(), emptySet(), novenas = listOf(finished, archived, upcoming)).novenas)
    }

    @Test
    fun anImportedDayHasNoRow() {
        // given: 10/5에 23일째로 가져왔다. 1~22일째는 다른 곳에서 바쳤다(가져옴).
        val imported = listOf(novena(start = "2026-09-13", importedThrough = 22))

        // when & then
        assertEquals(listOf(23), buildTodayUiState(snapshot("2026-10-05T12:00:00"), AppSettings(), emptySet(), novenas = imported).novenas?.rows?.map { it.day })
        // 기도일이 10/4로 거슬러 가면(더 이른 경계 설정, 다른 시간대) 22일째이므로 체크할 것이 없다.
        assertNull(buildTodayUiState(snapshot("2026-10-04T12:00:00"), AppSettings(), emptySet(), novenas = imported).novenas)
    }

    @Test
    fun sameKindNovenasAreToldApartAndPromptsShow() {
        // given
        val at = snapshot("2026-07-17T12:00:00")
        val novenas = listOf(
            novena(start = "2026-07-03", onDay = 1..11, intention = "보이지 않아야 할 메모", id = 1),
            novena(start = "2026-07-10", onDay = 1..8, id = 2),
            novena(start = "2026-07-15", kind = NovenaKind.NINE, onDay = 1..2, id = 3),
        )

        // when
        val section = assertNotNull(buildTodayUiState(at, AppSettings(), emptySet(), novenas = novenas).novenas)

        // then
        assertEquals(listOf("54일기도 · 7월 3일 시작", "54일기도 · 7월 10일 시작", "9일기도"), section.rows.map { it.label })
        assertEquals(listOf("15일째 · 청원 · 영광의 신비", "8일째 · 청원 · 고통의 신비", "3일째"), section.rows.map { it.detail })
        assertEquals(listOf(1L), section.prompts.map { it.novenaId })
        assertEquals("54일기도 · 7월 3일 시작", section.prompts.single().heading)
        // 메모는 그 기도의 화면에만 남는다(잠정 P15).
        val shown = section.rows.flatMap { listOf(it.label, it.detail) } + section.prompts.flatMap { listOfNotNull(it.heading, it.message, it.continueHint) }
        assertTrue(shown.none { "메모" in it })
    }

    /** 체크리스트 배지는 완료한 수와 전체 수를 글로 보인다(색에 기대지 않는다). */
    @Test
    fun checklistBadgeCountsDoneRows() {
        // given
        val rows = listOf(
            TodayChecklistRow(ChecklistItem.ANGELUS, "삼종기도", done = true),
            TodayChecklistRow(ChecklistItem.ROSARY, "묵주기도", done = false),
            TodayChecklistRow(ChecklistItem.EVENING, "저녁 기도", done = false),
        )

        // when & then
        assertEquals("1/3 완료", checklistProgressLabel(rows))
        assertEquals("0/0 완료", checklistProgressLabel(emptyList()))
    }
}
