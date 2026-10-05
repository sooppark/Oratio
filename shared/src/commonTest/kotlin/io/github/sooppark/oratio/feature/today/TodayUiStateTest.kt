package io.github.sooppark.oratio.feature.today

import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.settings.AppSettings
import io.github.sooppark.oratio.core.data.settings.ChecklistItem
import io.github.sooppark.oratio.core.data.time.PrayerDay
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.component.LiturgicalDayEmphasis
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason
import io.github.sooppark.oratio.core.liturgy.ko.KoreanLiturgicalText
import io.github.sooppark.oratio.feature.novena.novena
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

    /** The snapshot TodayProvider would emit at the local time [iso] in Seoul. */
    private fun snapshot(iso: String, boundary: LocalTime = three): TodaySnapshot {
        val now = LocalDateTime.parse(iso)
        return TodaySnapshot(now.date, PrayerDay.of(now, boundary), TimeZone.of("Asia/Seoul"), boundary)
    }

    private fun state(iso: String, settings: AppSettings = AppSettings(), done: Set<ChecklistItem> = emptySet()) =
        buildTodayUiState(snapshot(iso), settings, done)

    private fun TodayUiState.labels(): List<String> = checklist.rows.map { it.label }

    @Test
    fun ordinaryWeekday() {
        val date = LocalDate(2026, 10, 3)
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
                    cycles = "독서 주기 2해", // Ordinary Time weekday: the weekday cycle only (docs/07 F-16)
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
        val header = state("2026-10-03T14:00:00").header
        assertEquals("연중 시기, 녹색, 연중 제26주간 토요일", header.spokenLabel)
        // Without a celebration the component's phrase is the formatter's summary.
        assertEquals(KoreanLiturgicalText.accessibilitySummary(LiturgicalCalendar.dayOf(LocalDate(2026, 10, 3))), header.spokenLabel)
        assertEquals(
            "연중 시기, 홍색, 연중 제8주간 금요일, 복자 윤지충 바오로와 동료 순교자들, 기념일",
            state("2026-05-29T09:00:00").header.spokenLabel,
        )
    }

    @Test
    fun beforeTheBoundaryTheHeaderIsTodayAndTheChecklistYesterday() {
        val night = state("2026-10-03T02:30:00", done = emptySet())
        assertEquals(LocalDate(2026, 10, 3), night.calendarDate)
        assertEquals("10월 3일 토요일", night.dateLabel)
        assertEquals("연중 제26주간 토요일", night.header.dayLabel)
        assertEquals(LocalDate(2026, 10, 2), night.checklist.prayerDay)
        assertEquals("어제의 기도 · 10월 2일 (금)", night.checklist.title)
        assertEquals("새벽 3시까지는 어제 기도로 기록돼요", night.checklist.note)

        val morning = state("2026-10-03T03:00:00")
        assertEquals(LocalDate(2026, 10, 3), morning.checklist.prayerDay)
        assertEquals("오늘의 기도", morning.checklist.title)
        assertNull(morning.checklist.note)
        assertEquals(night.header, morning.header)
    }

    @Test
    fun easterSundayAtOneInTheMorning() {
        val night = state("2026-04-05T01:00:00")
        // Header: Easter Sunday (the calendar date) …
        assertEquals("부활 시기", night.header.seasonLabel)
        assertEquals("백색", night.header.colorLabel)
        assertEquals(OratioAccent.Gold, night.header.colorAccent)
        assertEquals("주님 부활", night.header.celebration)
        assertEquals("대축일", night.header.rankLabel)
        assertEquals(LiturgicalDayEmphasis.Solemnity, night.header.emphasis)
        // … checklist: Holy Saturday's (the prayer day), still the ordinary Angelus.
        assertEquals("어제의 기도 · 4월 4일 (토)", night.checklist.title)
        assertEquals(listOf("삼종기도", "묵주기도"), night.labels())

        val morning = state("2026-04-05T03:00:00")
        assertEquals("오늘의 기도", morning.checklist.title)
        assertEquals(listOf("부활 삼종기도", "묵주기도"), morning.labels())
    }

    @Test
    fun mondayAfterPentecostAtHalfPastMidnight() {
        val night = state("2026-05-25T00:30:00")
        // Header: Ordinary Time again (Mary, Mother of the Church, a memorial) …
        assertEquals("연중 시기", night.header.seasonLabel)
        assertEquals("백색", night.header.colorLabel)
        assertEquals("교회의 어머니 복되신 동정 마리아", night.header.celebration)
        assertEquals("기념일", night.header.rankLabel)
        assertEquals("연중 제8주간 월요일", night.header.dayLabel)
        assertEquals(LiturgicalDayEmphasis.Celebration, night.header.emphasis)
        // … checklist: still Pentecost's, so 부활 삼종기도 until 03:00.
        assertEquals("어제의 기도 · 5월 24일 (일)", night.checklist.title)
        assertEquals(listOf("부활 삼종기도", "묵주기도"), night.labels())

        assertEquals(listOf("삼종기도", "묵주기도"), state("2026-05-25T03:00:00").labels())
    }

    @Test
    fun memorialHeaderNamesItsOwnColour() {
        val header = state("2026-05-29T09:00:00").header
        assertEquals(
            TodayHeader(
                seasonLabel = "연중 시기",
                colorLabel = "홍색",
                colorAccent = OratioAccent.Red, // the swatch; the theme stays Green (ThemeAccentTest)
                dayLabel = "연중 제8주간 금요일",
                celebration = "복자 윤지충 바오로와 동료 순교자들",
                rankLabel = "기념일",
                emphasis = LiturgicalDayEmphasis.Celebration,
                notes = emptyList(),
                cycles = "독서 주기 2해", // Ordinary Time weekday: the weekday cycle only (docs/07 F-16)
            ),
            header,
        )
        assertEquals("5월 성모 성월", state("2026-05-29T09:00:00").devotion)
    }

    @Test
    fun solemnitiesAreEmphasised() {
        val martyrs = state("2026-09-20T09:00:00").header
        assertEquals("홍색", martyrs.colorLabel)
        assertEquals("성 김대건 안드레아 사제와 성 정하상 바오로와 동료 순교자들", martyrs.celebration)
        assertEquals("대축일", martyrs.rankLabel)
        assertEquals("연중 제25주일", martyrs.dayLabel)
        assertEquals(LiturgicalDayEmphasis.Solemnity, martyrs.emphasis)

        val immaculate = state("2026-12-08T09:00:00").header
        assertEquals("대림 시기", immaculate.seasonLabel)
        assertEquals("백색", immaculate.colorLabel)
        assertEquals(OratioAccent.Gold, immaculate.colorAccent)
        assertEquals("한국 교회의 수호자, 원죄 없이 잉태되신 복되신 동정 마리아", immaculate.celebration)
        assertEquals("대림 제2주간 화요일", immaculate.dayLabel)
        assertEquals(LiturgicalDayEmphasis.Solemnity, immaculate.emphasis)
        assertEquals("독서 주기 나해", immaculate.cycles) // solemnity: the Sunday cycle only
        assertNull(state("2026-12-02T09:00:00").header.cycles) // Advent weekday: no cycle shown
    }

    @Test
    fun votiveAndDevotionalMassesAreExtraLinesNotTheTitle() {
        val seollal = state("2026-02-17T09:00:00").header
        assertEquals("연중 제6주간 화요일", seollal.dayLabel)
        assertNull(seollal.celebration)
        assertEquals("녹색", seollal.colorLabel)
        assertEquals(listOf("설 기원 미사"), seollal.notes)

        val july5 = state("2026-07-05T09:00:00").header
        assertEquals("연중 제14주일", july5.dayLabel)
        assertNull(july5.celebration)
        assertNull(july5.rankLabel) // a devotional Mass, not a solemnity
        assertEquals(listOf("한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 신심 미사"), july5.notes)
    }

    @Test
    fun devotionMonthIsAWordsOnlyLine() {
        assertEquals("9월 순교자 성월", state("2026-09-28T09:00:00").devotion)
        assertEquals("11월 위령 성월", state("2026-11-02T09:00:00").devotion)
        assertNull(state("2026-04-05T09:00:00").devotion)
        // Just after midnight on 10/1 the line is October's, though the prayer day is still 9/30.
        assertEquals("10월 묵주 기도 성월", state("2026-10-01T00:30:00").devotion)
    }

    @Test
    fun checklistShowsTheEnabledItemsInOrderWithTheirRecords() {
        val settings = AppSettings(enabledChecklist = setOf(ChecklistItem.EXAMEN, ChecklistItem.ANGELUS, ChecklistItem.MORNING))
        val rows = state("2026-10-03T21:00:00", settings, done = setOf(ChecklistItem.MORNING, ChecklistItem.ROSARY)).checklist.rows
        assertEquals(
            listOf(
                TodayChecklistRow(ChecklistItem.ANGELUS, "삼종기도", done = false),
                TodayChecklistRow(ChecklistItem.MORNING, "아침기도", done = true),
                // 묵주기도 was prayed but is turned off: not shown.
                TodayChecklistRow(ChecklistItem.EXAMEN, "성찰", done = false),
            ),
            rows,
        )
        val all = state("2026-10-03T21:00:00", AppSettings(enabledChecklist = ChecklistItem.entries.toSet())).labels()
        assertEquals(listOf("삼종기도", "아침기도", "저녁기도", "묵주기도", "성찰"), all)
    }

    @Test
    fun nothingTurnedOnMeansAnEmptyChecklist() {
        val checklist = state("2026-10-03T21:00:00", AppSettings(enabledChecklist = emptySet()), done = setOf(ChecklistItem.ROSARY)).checklist
        assertTrue(checklist.rows.isEmpty())
        assertEquals("오늘의 기도", checklist.title)
    }

    @Test
    fun easterAngelusOnlyOnPrayerDaysOfEasterTime() {
        // docs/02 §8-2: 부활 삼종기도 in Easter time (Easter Sunday to Pentecost), never outside it.
        LiturgicalCalendar.daysIn(2026).forEach { day ->
            val inEasterTime = day.date in LocalDate(2026, 4, 5)..LocalDate(2026, 5, 24)
            val label = checklistLabel(ChecklistItem.ANGELUS, day.season)
            assertEquals(if (inEasterTime) "부활 삼종기도" else "삼종기도", label, day.date.toString())
        }
        ChecklistItem.entries.filter { it != ChecklistItem.ANGELUS }.forEach { item ->
            assertEquals(checklistLabel(item, LiturgicalSeason.ORDINARY), checklistLabel(item, LiturgicalSeason.EASTER))
        }
    }

    @Test
    fun headerAndChecklistAskTheCalendarForTheirOwnDays() {
        val snapshot = snapshot("2026-10-03T01:00:00")
        val asked = mutableListOf<LocalDate>()
        val fake = { date: LocalDate ->
            asked += date
            val season = if (date == snapshot.prayerDay) LiturgicalSeason.EASTER else LiturgicalSeason.ADVENT
            LiturgicalDay(date, season, LiturgicalColor.VIOLET)
        }
        val state = buildTodayUiState(snapshot, AppSettings(), emptySet(), fake)
        assertEquals(setOf(LocalDate(2026, 10, 3), LocalDate(2026, 10, 2)), asked.toSet())
        assertEquals("대림 시기", state.header.seasonLabel)
        assertEquals("부활 삼종기도", state.checklist.rows.first().label)
    }

    @Test
    fun boundaryNoteFollowsTheSetting() {
        val late = buildTodayUiState(snapshot("2026-10-03T04:00:00", LocalTime(4, 30)), AppSettings(), emptySet())
        assertEquals("새벽 4시 30분까지는 어제 기도로 기록돼요", late.checklist.note)
        assertEquals("자정", boundaryLabel(LocalTime(0, 0)))
        assertEquals("새벽 5시", boundaryLabel(LocalTime(5, 0)))
    }

    @Test
    fun dateLabels() {
        assertEquals("1월 1일 금요일", koreanDateLabel(LocalDate(2027, 1, 1)))
        assertEquals("12월 25일 금요일", koreanDateLabel(LocalDate(2026, 12, 25)))
        assertEquals("2월 29일 화요일", koreanDateLabel(LocalDate(2028, 2, 29)))
        assertEquals("10월 2일 (금)", koreanShortDateLabel(LocalDate(2026, 10, 2)))
        assertEquals("4월 5일 (일)", koreanShortDateLabel(LocalDate(2026, 4, 5)))
    }

    // ---- 진행 중인 54일·9일기도 (F3) ----

    @Test
    fun novenaRowsFollowThePrayerDay() {
        val novenas = listOf(novena(start = "2026-07-03", onDay = 1..26))
        val before = buildTodayUiState(snapshot("2026-07-30T02:59:00"), AppSettings(), emptySet(), novenas = novenas)
        assertEquals(before.checklist.prayerDay, before.novenas?.prayerDay)
        assertEquals(
            listOf(TodayNovenaRow(1, 27, "54일기도", "27일째 · 청원 · 영광의 신비", done = false)),
            before.novenas?.rows,
        )
        val after = buildTodayUiState(snapshot("2026-07-30T03:00:00"), AppSettings(), emptySet(), novenas = novenas)
        assertEquals(LocalDate(2026, 7, 30), after.novenas?.prayerDay)
        // Day 27 has no record, so 28 comes with a prompt for it, above the row.
        assertEquals(listOf(28), after.novenas?.rows?.map { it.day })
        assertEquals("어제(27일째)는 아직 기록이 없어요", after.novenas?.prompts?.single()?.message)
        val ticked = buildTodayUiState(snapshot("2026-07-30T12:00:00"), AppSettings(), emptySet(), novenas = listOf(novena(onDay = 1..28)))
        assertEquals(true, ticked.novenas?.rows?.single()?.done)
    }

    @Test
    fun noNovenaSectionWithoutActiveNovenas() {
        val at = snapshot("2026-09-10T12:00:00")
        assertNull(buildTodayUiState(at, AppSettings(), emptySet()).novenas)
        val finished = novena(start = "2026-07-03", onDay = 1..54)
        val archived = novena(start = "2026-09-01", archived = true, id = 2)
        val upcoming = novena(start = "2026-09-20", id = 3)
        assertNull(buildTodayUiState(at, AppSettings(), emptySet(), novenas = listOf(finished, archived, upcoming)).novenas)
    }

    @Test
    fun anImportedDayHasNoRow() {
        // Imported on 10/5 as day 23: days 1–22 were prayed elsewhere (가져옴).
        val imported = listOf(novena(start = "2026-09-13", importedThrough = 22))
        assertEquals(listOf(23), buildTodayUiState(snapshot("2026-10-05T12:00:00"), AppSettings(), emptySet(), novenas = imported).novenas?.rows?.map { it.day })
        // A prayer day back on 10/4 (an earlier boundary setting, another time zone) is day 22: nothing to tick there.
        assertNull(buildTodayUiState(snapshot("2026-10-04T12:00:00"), AppSettings(), emptySet(), novenas = imported).novenas)
    }

    @Test
    fun sameKindNovenasAreToldApartAndPromptsShow() {
        val at = snapshot("2026-07-17T12:00:00")
        val novenas = listOf(
            novena(start = "2026-07-03", onDay = 1..11, intention = "보이지 않아야 할 메모", id = 1),
            novena(start = "2026-07-10", onDay = 1..8, id = 2),
            novena(start = "2026-07-15", kind = NovenaKind.NINE, onDay = 1..2, id = 3),
        )
        val section = assertNotNull(buildTodayUiState(at, AppSettings(), emptySet(), novenas = novenas).novenas)
        assertEquals(listOf("54일기도 · 7월 3일 시작", "54일기도 · 7월 10일 시작", "9일기도"), section.rows.map { it.label })
        assertEquals(listOf("15일째 · 청원 · 영광의 신비", "8일째 · 청원 · 고통의 신비", "3일째"), section.rows.map { it.detail })
        assertEquals(listOf(1L), section.prompts.map { it.novenaId })
        assertEquals("54일기도 · 7월 3일 시작", section.prompts.single().heading)
        // The memo stays on the novena's own screens (provisional P15).
        val shown = section.rows.flatMap { listOf(it.label, it.detail) } + section.prompts.flatMap { listOfNotNull(it.heading, it.message, it.continueHint) }
        assertTrue(shown.none { "메모" in it })
    }
}

