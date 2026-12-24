package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.novena.Novena
import com.soo.oratio.core.data.novena.NovenaKind
import com.soo.oratio.core.data.novena.NovenaLimits
import com.soo.oratio.core.data.novena.NovenaShift
import com.soo.oratio.core.data.settings.AngelusSlot
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.core.liturgy.LiturgicalCalendar
import com.soo.oratio.core.liturgy.LiturgicalSeason
import com.soo.oratio.feature.novena.day
import com.soo.oratio.feature.novena.novena
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val ALL_SLOTS = setOf(AngelusSlot.MORNING, AngelusSlot.NOON, AngelusSlot.EVENING)

private fun at(iso: String): LocalDateTime = LocalDateTime.parse(iso)

private fun plan(
    settings: AppSettings,
    from: String,
    novenas: List<Novena> = emptyList(),
    rosaryDone: Set<LocalDate> = emptySet(),
    days: Int = NovenaLimits.ROLLING_DAYS,
): List<Reminder> = planReminders(settings, novenas, rosaryDone, at(from), days)

/** 알림 시각이 있는 기도. 시작 [start], 알림 [time]. */
private fun remindedNovena(
    start: String = "2026-07-03",
    time: LocalTime = LocalTime(20, 30),
    id: Long = 1,
    kind: NovenaKind = NovenaKind.FIFTY_FOUR,
    importedThrough: Int = 0,
    onDay: Iterable<Int> = emptyList(),
    archived: Boolean = false,
    intention: String? = null,
    shifts: List<NovenaShift> = emptyList(),
): Novena = novena(
    start = start,
    kind = kind,
    importedThrough = importedThrough,
    onDay = onDay,
    archived = archived,
    intention = intention,
    shifts = shifts,
    id = id,
).copy(reminderTime = time)

/** 알림 계획(docs/02 §8-6, docs/04 §5-1): 무엇을 언제 몇 개 알릴지 정하는 순수 함수. */
class ReminderPlanTest {

    /** 삼종기도 이름은 그 날짜의 시기를 따른다: 성토요일은 "삼종기도", 부활 대축일 아침부터 "부활 삼종기도". */
    @Test
    fun angelusNameSwitchesOnEasterSunday() {
        // given: 2026년 부활 대축일은 4월 5일이다.
        val settings = AppSettings(angelusReminders = ALL_SLOTS)

        // when
        val reminders = plan(settings, from = "2026-04-04T00:00").associateBy { it.id }

        // then
        assertEquals("삼종기도", reminders.getValue("angelus-06-2026-04-04").title)
        assertEquals("삼종기도", reminders.getValue("angelus-18-2026-04-04").title)
        assertEquals("부활 삼종기도", reminders.getValue("angelus-06-2026-04-05").title)
        assertEquals("아침 부활 삼종기도 시간이에요. 잠깐 멈춰 바쳐 볼까요?", reminders.getValue("angelus-06-2026-04-05").body)
    }

    /** 부활 시기는 성령 강림 대축일 저녁까지다. 다음 날 아침부터 다시 "삼종기도"다. */
    @Test
    fun angelusNameSwitchesBackAfterPentecost() {
        // given: 2026년 성령 강림 대축일은 5월 24일이다.
        val settings = AppSettings(angelusReminders = ALL_SLOTS)

        // when
        val reminders = plan(settings, from = "2026-05-24T00:00").associateBy { it.id }

        // then
        assertEquals("부활 삼종기도", reminders.getValue("angelus-18-2026-05-24").title)
        assertEquals("삼종기도", reminders.getValue("angelus-06-2026-05-25").title)
        assertEquals("아침 삼종기도 시간이에요. 잠깐 멈춰 바쳐 볼까요?", reminders.getValue("angelus-06-2026-05-25").body)
    }

    /** 2026–2040년의 모든 날에서 "부활"이 제목과 본문에 나오는 것은 부활 시기뿐이다(연중 시기에 부활 삼종기도가 나오던 경쟁 앱 불만). */
    @Test
    fun easterNameAppearsOnlyInTheEasterSeasonFrom2026To2040() {
        // given
        val settings = AppSettings(angelusReminders = ALL_SLOTS)

        for (year in 2026..2040) {
            // when
            val reminders = plan(settings, from = "$year-01-01T00:00", days = 366)

            // then
            reminders.forEach { reminder ->
                val easter = LiturgicalCalendar.dayOf(reminder.at.date).season == LiturgicalSeason.EASTER
                assertEquals(easter, "부활" in reminder.title, "${reminder.id} 제목 '${reminder.title}'")
                assertEquals(easter, "부활" in reminder.body, "${reminder.id} 본문 '${reminder.body}'")
            }
        }
    }

    /** 삼종기도는 켠 슬롯만, 슬롯마다 앞에서 12개씩, 알림 시각은 6·12·18시다. */
    @Test
    fun angelusMakesTwelveRemindersPerEnabledSlot() {
        // given
        val settings = AppSettings(angelusReminders = setOf(AngelusSlot.MORNING, AngelusSlot.EVENING))

        // when
        val reminders = plan(settings, from = "2026-11-22T10:00")

        // then
        assertEquals(setOf("angelus-06", "angelus-18"), reminders.map { it.stream }.toSet())
        assertEquals(12, reminders.count { it.stream == "angelus-06" })
        assertEquals(12, reminders.count { it.stream == "angelus-18" })
        assertEquals(setOf(LocalTime(6, 0), LocalTime(18, 0)), reminders.map { it.at.time }.toSet())
    }

    /** 모두 꺼져 있으면 알림이 없다. */
    @Test
    fun nothingIsPlannedWhenEverythingIsOff() {
        // when & then
        assertEquals(emptyList(), plan(AppSettings(), from = "2026-11-22T10:00"))
    }

    /** 지난 시각의 알림은 뺀다: 13시에는 오늘의 아침·낮 삼종기도가 빠지고 저녁 삼종기도와 묵주기도가 남는다. */
    @Test
    fun timesBeforeNowAreDropped() {
        // given
        val settings = AppSettings(angelusReminders = ALL_SLOTS, rosaryReminder = LocalTime(20, 0))

        // when
        val today = plan(settings, from = "2026-11-22T13:00").filter { it.at.date == LocalDate(2026, 11, 22) }

        // then
        assertEquals(listOf("angelus-18-2026-11-22", "rosary-2026-11-22"), today.map { it.id })
    }

    /** 그날 묵주기도를 마쳤으면 그날의 알림만 빠지고 다음 날부터는 그대로다. */
    @Test
    fun rosaryReminderSkipsTheDayAlreadyPrayed() {
        // given
        val settings = AppSettings(rosaryReminder = LocalTime(20, 0))
        val today = LocalDate(2026, 11, 22)

        // when
        val open = plan(settings, from = "2026-11-22T10:00")
        val done = plan(settings, from = "2026-11-22T10:00", rosaryDone = setOf(today))

        // then
        assertEquals("rosary-2026-11-22", open.first().id)
        assertEquals(at("2026-11-22T20:00"), open.first().at)
        assertEquals("rosary-2026-11-23", done.first().id)
        assertEquals(12, done.size)
        assertTrue(done.none { it.id == "rosary-2026-11-22" })
    }

    /** 기도일 경계(03:00) 전의 알림 시각은 전날 기도일에 속하고 달력으로는 다음 날 그 시각에 울린다. */
    @Test
    fun rosaryReminderEarlierThanTheBoundaryBelongsToThePreviousPrayerDay() {
        // given
        val settings = AppSettings(rosaryReminder = LocalTime(1, 0))
        val prayerDay = LocalDate(2026, 11, 22)

        // when: 11월 22일 23:00은 기도일 11월 22일이다.
        val open = plan(settings, from = "2026-11-22T23:00")
        val done = plan(settings, from = "2026-11-22T23:00", rosaryDone = setOf(prayerDay))
        val afterMidnight = plan(settings, from = "2026-11-23T00:30")

        // then
        assertEquals("rosary-2026-11-22", open.first().id)
        assertEquals(at("2026-11-23T01:00"), open.first().at)
        assertEquals("rosary-2026-11-23", done.first().id)
        assertEquals(at("2026-11-24T01:00"), done.first().at)
        assertEquals("rosary-2026-11-22", afterMidnight.first().id)
    }

    /** 54일기도 알림은 일차를 제목에 넣고, 가져온 날과 이미 기록한 날은 건너뛰며, 신비·구간 안내를 본문에 쓴다. */
    @Test
    fun novenaRemindersCarryTheDayAndSkipImportedAndRecordedDays() {
        // given: 7월 3일 시작, 1–5일차 가져옴, 8일차(7월 10일)는 이미 기록했다.
        val prayer = remindedNovena(importedThrough = 5, onDay = listOf(8))

        // when
        val reminders = plan(AppSettings(), from = "2026-07-10T12:00", novenas = listOf(prayer))

        // then
        assertEquals("novena-1-d9", reminders.first().id)
        assertEquals(at("2026-07-11T20:30"), reminders.first().at)
        assertEquals("54일기도 9일째", reminders.first().title)
        assertTrue("묵주기도 5단" in reminders.first().body, reminders.first().body)
        assertEquals(12, reminders.size)
        assertEquals("novena-1-d20", reminders.last().id)
    }

    /** 오늘 기록하지 않았으면 오늘 알림 시각이 지나기 전까지 오늘의 일차가 첫 알림이다. */
    @Test
    fun todaysNovenaDayIsTheFirstReminderUntilItIsRecorded() {
        // given
        val open = remindedNovena()
        val recorded = remindedNovena(onDay = listOf(8))

        // when
        val before = plan(AppSettings(), from = "2026-07-10T12:00", novenas = listOf(open))
        val after = plan(AppSettings(), from = "2026-07-10T12:00", novenas = listOf(recorded))

        // then
        assertEquals("novena-1-d8", before.first().id)
        assertEquals("novena-1-d9", after.first().id)
    }

    /** 마지막 일차 뒤에는 알림이 없다: 54일기도의 54일째는 8월 25일이다. */
    @Test
    fun novenaRemindersEndOnTheLastDay() {
        // given
        val prayer = remindedNovena(start = "2026-07-03")

        // when
        val reminders = plan(AppSettings(), from = "2026-08-20T12:00", novenas = listOf(prayer))

        // then
        assertEquals((49..54).map { "novena-1-d$it" }, reminders.map { it.id })
        assertEquals(at("2026-08-25T20:30"), reminders.last().at)
    }

    /** 이어 가기로 일정이 밀렸으면 밀린 날짜에 알린다. */
    @Test
    fun shiftedNovenaUsesItsPlannedDates() {
        // given: 10일차(원래 7월 12일)를 7월 20일로 옮겼다.
        val prayer = remindedNovena(shifts = listOf(NovenaShift(seq = 1, fromDay = 10, newDate = day("2026-07-20"))))

        // when
        val reminders = plan(AppSettings(), from = "2026-07-12T00:00", novenas = listOf(prayer))

        // then
        assertEquals("novena-1-d10", reminders.first().id)
        assertEquals(at("2026-07-20T20:30"), reminders.first().at)
        assertEquals(at("2026-07-21T20:30"), reminders[1].at)
    }

    /** 알림 시각이 없거나 보관한 기도는 알림이 없다. */
    @Test
    fun novenaWithoutATimeOrArchivedMakesNoReminders() {
        // given
        val noTime = novena(start = "2026-07-03", id = 1)
        val archived = remindedNovena(archived = true)

        // when & then
        assertEquals(emptyList(), plan(AppSettings(), from = "2026-07-10T12:00", novenas = listOf(noTime, archived)))
    }

    /** 알림은 정한 시각(21:00)에 울리고 자정에 울리지 않는다(9일기도 알림이 자정에 울리던 경쟁 앱 불만). */
    @Test
    fun novenaRemindersRingAtTheChosenTimeNotAtMidnight() {
        // given
        val prayer = remindedNovena(time = LocalTime(21, 0), kind = NovenaKind.NINE, start = "2026-11-20")

        // when
        val reminders = plan(AppSettings(), from = "2026-11-22T12:00", novenas = listOf(prayer))

        // then
        assertTrue(reminders.isNotEmpty())
        assertTrue(reminders.all { it.at.time == LocalTime(21, 0) })
        assertEquals("9일기도 3일째", reminders.first().title)
    }

    /** 알림 글에는 지향 메모가 들어가지 않는다(docs/02 §8-4 P15). */
    @Test
    fun noReminderTextContainsTheIntention() {
        // given
        val memo = "아버지의 회복을 위하여"
        val prayer = remindedNovena(intention = memo)

        // when
        val reminders = plan(AppSettings(rosaryReminder = LocalTime(20, 0)), from = "2026-07-10T12:00", novenas = listOf(prayer))

        // then
        assertTrue(reminders.isNotEmpty())
        reminders.forEach { assertTrue(memo !in it.title && memo !in it.body, it.id) }
    }

    /** id는 모두 다르고, 종류마다 접두사가 달라 서로 섞이지 않으며, 흐름 이름이 id의 앞부분이다. */
    @Test
    fun idsAreUniqueAndKindsNeverMix() {
        // given
        val settings = AppSettings(angelusReminders = ALL_SLOTS, rosaryReminder = LocalTime(20, 0))
        val novenas = listOf(remindedNovena(id = 1), remindedNovena(id = 2, start = "2026-07-05"))

        // when
        val reminders = plan(settings, from = "2026-07-10T12:00", novenas = novenas)

        // then
        assertEquals(reminders.size, reminders.map { it.id }.toSet().size)
        reminders.forEach { reminder ->
            assertTrue(reminder.id.startsWith("${reminder.stream}-"), reminder.id)
            val prefix = when (reminder.kind) {
                ReminderKind.ANGELUS -> "angelus-"
                ReminderKind.ROSARY -> "rosary"
                ReminderKind.NOVENA -> "novena-"
            }
            assertTrue(reminder.id.startsWith(prefix), "${reminder.kind} ${reminder.id}")
        }
    }

    /** 계획은 시각순이고, 같은 시각이면 id순이다. 같은 입력은 같은 결과를 낸다. */
    @Test
    fun planIsSortedAndDeterministic() {
        // given
        val settings = AppSettings(angelusReminders = ALL_SLOTS, rosaryReminder = LocalTime(18, 0))
        val novenas = listOf(remindedNovena(time = LocalTime(18, 0)))

        // when
        val first = plan(settings, from = "2026-07-10T12:00", novenas = novenas)
        val second = plan(settings, from = "2026-07-10T12:00", novenas = novenas)

        // then
        assertEquals(first, second)
        assertEquals(first.sortedWith(compareBy({ it.at }, { it.id })), first)
    }

    /** 흐름마다 앞에서 [NovenaLimits.ROLLING_DAYS]개까지만 만든다. */
    @Test
    fun everyStreamIsCappedAtTheRollingWindow() {
        // given
        val settings = AppSettings(angelusReminders = ALL_SLOTS, rosaryReminder = LocalTime(20, 0))
        val novenas = listOf(remindedNovena(id = 1), remindedNovena(id = 2, start = "2026-07-05"))

        // when
        val reminders = plan(settings, from = "2026-07-10T12:00", novenas = novenas)

        // then
        assertEquals(6, reminders.groupBy { it.stream }.size)
        reminders.groupBy { it.stream }.forEach { (stream, items) -> assertEquals(NovenaLimits.ROLLING_DAYS, items.size, stream) }
    }
}
