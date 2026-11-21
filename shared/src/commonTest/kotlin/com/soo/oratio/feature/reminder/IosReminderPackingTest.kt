package com.soo.oratio.feature.reminder

import com.soo.oratio.core.data.novena.Novena
import com.soo.oratio.core.data.novena.NovenaLimits
import com.soo.oratio.core.data.settings.AngelusSlot
import com.soo.oratio.core.data.settings.AppSettings
import com.soo.oratio.feature.novena.novena
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val ALL_SLOTS = setOf(AngelusSlot.MORNING, AngelusSlot.NOON, AngelusSlot.EVENING)

private fun at(iso: String): LocalDateTime = LocalDateTime.parse(iso)

private fun pack(
    settings: AppSettings,
    now: String,
    novenas: List<Novena> = emptyList(),
    rosaryDone: Set<LocalDate> = emptySet(),
    limit: Int = NovenaLimits.IOS_PENDING_NOTIFICATION_LIMIT,
): List<IosRequest> {
    val reminders = planReminders(settings, novenas, rosaryDone, at(now))
    return packForIos(reminders, at(now), limit = limit)
}

/** 계획 날짜([now] 기준) 5일 전에 시작해 알림 시각이 있는 기도. */
private fun remindedNovena(id: Long, now: String): Novena =
    novena(start = at(now).date.minus(5, DateTimeUnit.DAY).toString(), id = id).copy(reminderTime = LocalTime(20, 30))

private val IosRequest.dated: IosTrigger.Dated? get() = trigger as? IosTrigger.Dated

/** iOS 요청 묶기(docs/02 §8-6 P3): 반복 트리거 하나로 같은 알림을 만들 수 있는 흐름은 반복 요청으로, 아니면 날짜 지정으로. */
class IosReminderPackingTest {

    /** 평소에는 삼종기도 3개와 묵주기도 1개가 반복 요청 하나씩이라 끊기지 않는다. */
    @Test
    fun usualWeekPacksAngelusAndRosaryAsFourRepeatingRequests() {
        // given
        val settings = AppSettings(angelusReminders = ALL_SLOTS, rosaryReminder = LocalTime(20, 0))

        // when
        val requests = pack(settings, now = "2026-11-22T10:00")

        // then
        assertEquals(listOf("angelus-06", "angelus-12", "angelus-18", "rosary"), requests.map { it.id })
        assertEquals(
            listOf(LocalTime(6, 0), LocalTime(12, 0), LocalTime(18, 0), LocalTime(20, 0)).map { IosTrigger.Daily(it) },
            requests.map { it.trigger },
        )
        assertEquals("묵주기도", requests.last().title)
    }

    /** 기도는 일차마다 문구가 달라서 늘 날짜 지정 요청이다. */
    @Test
    fun novenaIsAlwaysDated() {
        // given
        val now = "2026-11-22T10:00"

        // when
        val requests = pack(AppSettings(), now = now, novenas = listOf(remindedNovena(1, now)))

        // then
        assertEquals(NovenaLimits.ROLLING_DAYS, requests.size)
        assertTrue(requests.all { it.dated != null })
        assertEquals(requests.map { it.dated!!.at }.sorted(), requests.map { it.dated!!.at })
    }

    /** 오늘 묵주기도를 이미 마쳤으면 반복 트리거가 오늘 저녁에도 울리므로 날짜 지정 요청으로 바뀐다. 삼종기도는 그대로다. */
    @Test
    fun rosaryDoneTodayBecomesDatedRequests() {
        // given
        val settings = AppSettings(angelusReminders = ALL_SLOTS, rosaryReminder = LocalTime(20, 0))

        // when
        val requests = pack(settings, now = "2026-11-22T10:00", rosaryDone = setOf(LocalDate(2026, 11, 22)))

        // then
        assertEquals(3, requests.count { it.trigger is IosTrigger.Daily })
        val rosary = requests.filter { it.stream == "rosary" }
        assertEquals(NovenaLimits.ROLLING_DAYS, rosary.size)
        assertTrue(rosary.all { it.dated != null })
        assertEquals(at("2026-11-23T20:00"), rosary.first().dated!!.at)
    }

    /** 알림 시각이 지나고 나면 다음 동기화에서 묵주기도가 다시 반복 요청이 된다. */
    @Test
    fun rosaryBecomesRepeatingAgainAfterItsTimePassed() {
        // given
        val settings = AppSettings(rosaryReminder = LocalTime(20, 0))

        // when
        val requests = pack(settings, now = "2026-11-22T21:00", rosaryDone = setOf(LocalDate(2026, 11, 22)))

        // then
        assertEquals(listOf(IosTrigger.Daily(LocalTime(20, 0))), requests.map { it.trigger })
        assertEquals("rosary", requests.single().id)
    }

    /** 앞 7일 안에 부활 시기 경계가 있으면 이름이 달라져 날짜 지정 요청이 되고, 경계 앞뒤 이름이 정확하다. */
    @Test
    fun seasonChangeInsideTheWindowMakesDatedRequests() {
        // given: 2026년 부활 대축일은 4월 5일이다.
        val settings = AppSettings(angelusReminders = setOf(AngelusSlot.MORNING))

        // when
        val requests = pack(settings, now = "2026-04-01T10:00")

        // then
        assertTrue(requests.all { it.dated != null })
        assertEquals(NovenaLimits.ROLLING_DAYS, requests.size)
        assertEquals("삼종기도", requests.first { it.id == "angelus-06-2026-04-04" }.title)
        assertEquals("부활 삼종기도", requests.first { it.id == "angelus-06-2026-04-05" }.title)
    }

    /** 경계가 7일 밖이면 아직 반복 요청이다. */
    @Test
    fun seasonChangeBeyondTheWindowKeepsRepeatingRequests() {
        // given
        val settings = AppSettings(angelusReminders = setOf(AngelusSlot.MORNING))

        // when
        val requests = pack(settings, now = "2026-03-20T10:00")

        // then
        assertEquals(listOf(IosTrigger.Daily(LocalTime(6, 0))), requests.map { it.trigger })
    }

    /** 켤 수 있는 모든 조합과 여러 날짜에서 요청은 64개를 넘지 않고, 한 흐름에 반복과 날짜 지정이 함께 있지 않다. */
    @Test
    fun neverMoreThanSixtyFourAndNoStreamMixesRepeatingAndDated() {
        // given
        val slotSets = (0..7).map { mask -> AngelusSlot.entries.filterIndexed { index, _ -> mask and (1 shl index) != 0 }.toSet() }
        val nows = listOf("2026-11-22T10:00", "2026-04-01T10:00", "2026-05-20T10:00")

        for (slots in slotSets) for (rosary in listOf(null, LocalTime(20, 0))) for (done in listOf(false, true))
            for (novenaCount in listOf(0, 4, 5)) for (now in nows) {
                val settings = AppSettings(angelusReminders = slots, rosaryReminder = rosary)
                val novenas = (1..novenaCount).map { remindedNovena(it.toLong(), now) }
                val rosaryDone = if (done) setOf(at(now).date) else emptySet()

                // when
                val requests = pack(settings, now = now, novenas = novenas, rosaryDone = rosaryDone)

                // then
                val label = "slots=$slots rosary=$rosary done=$done novenas=$novenaCount now=$now"
                assertTrue(requests.size <= NovenaLimits.IOS_PENDING_NOTIFICATION_LIMIT, "$label size=${requests.size}")
                assertEquals(requests.size, requests.map { it.id }.toSet().size, "$label 중복 id")
                requests.groupBy { it.stream }.forEach { (stream, items) ->
                    val repeating = items.count { it.trigger is IosTrigger.Daily }
                    assertTrue(repeating == 0 || (repeating == 1 && items.size == 1), "$label $stream 반복 $repeating / ${items.size}")
                }
            }
    }

    /** 한도를 넘으면 반복 요청은 모두 남기고 가장 이른 날짜 지정 요청부터 둔다. */
    @Test
    fun overTheLimitKeepsRepeatingRequestsAndTheEarliestDatedOnes() {
        // given: 삼종기도 3개가 경계 근처라 날짜 지정이 되고, 묵주기도도 건너뛰어 날짜 지정이며, 기도 5개가 있다(108개).
        val now = "2026-04-01T10:00"
        val settings = AppSettings(angelusReminders = ALL_SLOTS, rosaryReminder = LocalTime(20, 0))
        val novenas = (1..5).map { remindedNovena(it.toLong(), now) }
        val done = setOf(at(now).date)

        // when
        val all = pack(settings, now, novenas, done, limit = Int.MAX_VALUE)
        val limited = pack(settings, now, novenas, done)

        // then
        assertEquals(3 * 12 + 12 + 5 * 12, all.size)
        assertEquals(NovenaLimits.IOS_PENDING_NOTIFICATION_LIMIT, limited.size)
        assertEquals(all.take(NovenaLimits.IOS_PENDING_NOTIFICATION_LIMIT).map { it.id }, limited.map { it.id })
    }

    /** 반복 요청은 한도가 작아도 버리지 않는다. */
    @Test
    fun repeatingRequestsAreNeverDroppedByTheLimit() {
        // given
        val now = "2026-11-22T10:00"
        val settings = AppSettings(angelusReminders = ALL_SLOTS, rosaryReminder = LocalTime(20, 0))

        // when
        val requests = pack(settings, now, novenas = listOf(remindedNovena(1, now)), limit = 5)

        // then
        assertEquals(4, requests.count { it.trigger is IosTrigger.Daily })
        assertEquals(1, requests.count { it.trigger is IosTrigger.Dated })
    }

    /** 같은 입력은 같은 묶음을 낸다. */
    @Test
    fun samePlanGivesTheSamePackingTwice() {
        // given
        val now = "2026-11-22T10:00"
        val settings = AppSettings(angelusReminders = ALL_SLOTS, rosaryReminder = LocalTime(20, 0))
        val novenas = listOf(remindedNovena(1, now), remindedNovena(2, now))

        // when & then
        assertEquals(pack(settings, now, novenas), pack(settings, now, novenas))
    }

    /** 지금 이전의 알림은 요청에 넣지 않는다. */
    @Test
    fun remindersAtOrBeforeNowAreDropped() {
        // given
        val past = Reminder("rosary-2026-11-22", ReminderKind.ROSARY, "rosary", at("2026-11-22T09:00"), "묵주기도", "묵주기도 시간이에요.")
        val equal = past.copy(id = "rosary-2026-11-22b", at = at("2026-11-22T10:00"))
        val future = past.copy(id = "rosary-2026-11-22c", at = at("2026-11-22T10:01"))

        // when
        val requests = packForIos(listOf(past, equal, future), at("2026-11-22T10:00"))

        // then
        assertEquals(listOf("rosary-2026-11-22c"), requests.map { it.id })
    }
}
