package io.github.sooppark.oratio.feature.rosary

import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.core.data.rosary.RosaryPreferences
import io.github.sooppark.oratio.core.data.rosary.RosaryProgress
import io.github.sooppark.oratio.core.data.time.PrayerDay
import io.github.sooppark.oratio.core.data.time.TodaySnapshot
import io.github.sooppark.oratio.platform.HapticAvailability
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Position and announcement copy on the bundled order (docs/02 §8-3: "몇 단 몇 번째 알"). */
class RosaryLabelsTest {
    private val order = RosaryContent.order
    private fun step(index: Int) = order.steps[index]

    @Test
    fun spokenPositionNamesSectionBeadAndPrayers() {
        assertEquals("시작 십자가, 성호경, 사도신경", spokenStep(step(0)))
        assertEquals("시작 큰 알, 주님의 기도", spokenStep(step(1)))
        assertEquals("시작 1번째 작은 알, 성모송", spokenStep(step(2)))
        assertEquals("시작 3번째 작은 알, 성모송, 영광송", spokenStep(step(4)))
        assertEquals("1단 큰 알, 주님의 기도", spokenStep(step(5)))
        assertEquals("2단 4번째 알, 성모송", spokenStep(step(20)))
        assertEquals("2단 10번째 알, 성모송, 영광송, 구원을 비는 기도", spokenStep(step(26)))
        assertEquals("마침 기도, 성모 찬송, 묵주기도를 마치는 기도, 성호경", spokenStep(step(60)))
    }

    @Test
    fun visibleTitleAndPosition() {
        assertEquals(listOf("시작", "1단", "2단", "3단", "4단", "5단", "마침"), (0 until RosarySection.COUNT).map { visibleTitle(step(order.sectionStart(it))) })
        assertEquals(
            listOf("십자가", "큰 알", "1번째 작은 알", "2번째 작은 알", "3번째 작은 알", "큰 알", "1번째 알"),
            (0..6).map { visiblePosition(step(it)) },
        )
        assertEquals("10번째 알", visiblePosition(step(15)))
        assertEquals("마침 기도", visiblePosition(step(60)))
        assertEquals(listOf("시작 기도", "시작 기도", "2단 큰 알", "2단 4번째 알", "마침 기도"), listOf(0, 3, 16, 20, 60).map { resumeLabel(step(it)) })
    }

    @Test
    fun announcementsForDecadeEndUndoAndResume() {
        val sorrowful = RosaryMystery.SORROWFUL
        assertEquals("고통의 신비를 시작해요. 시작 십자가, 성호경, 사도신경", announcement(RosaryMove.OPENED, step(0), sorrowful))
        assertEquals("고통의 신비를 이어서 바쳐요. 2단 4번째 알, 성모송", announcement(RosaryMove.OPENED, step(20), sorrowful))
        assertEquals("2단 4번째 알, 성모송", announcement(RosaryMove.ADVANCED, step(20), sorrowful))
        // The tap on decade 1's tenth bead lands on decade 2's large bead.
        assertEquals("1단을 마쳤어요. 2단 큰 알, 주님의 기도", announcement(RosaryMove.DECADE_FINISHED, step(16), sorrowful))
        assertEquals("5단을 마쳤어요. 마침 기도, 성모 찬송, 묵주기도를 마치는 기도, 성호경", announcement(RosaryMove.DECADE_FINISHED, step(60), sorrowful))
        assertEquals("한 알 되돌렸어요. 1단 10번째 알, 성모송, 영광송, 구원을 비는 기도", announcement(RosaryMove.UNDONE, step(15), sorrowful))
        assertEquals("환희의 신비를 시작해요. 시작 십자가, 성호경, 사도신경", announcement(RosaryMove.OPENED, step(0), RosaryMystery.JOYFUL))
    }

    @Test
    fun completionMessageNamesTheRecordedPrayerDay() {
        val message = completionMessage(LocalDate(2026, 10, 6))
        assertEquals("10월 6일 (화) 기도에 기록했어요.", message.text)
        // Spoken with the full weekday: "(화)" is read inconsistently by TalkBack and VoiceOver.
        assertEquals("10월 6일 화요일 기도에 기록했어요.", message.spoken)
    }

    @Test
    fun orderSummaryAndItsSpokenFormHasNoArrows() {
        val lines = orderSummaryLines(order.summary)
        assertEquals(
            listOf(
                "시작 · 성호경 → 사도신경 → 주님의 기도 → 성모송 3번 → 영광송",
                "1–5단 · 주님의 기도 → 성모송 10번 → 영광송 → 구원을 비는 기도",
                "마침 · 성모 찬송 → 묵주기도를 마치는 기도 → 성호경",
            ),
            lines.map { it.text },
        )
        assertEquals(
            listOf(
                "시작, 성호경, 사도신경, 주님의 기도, 성모송 3번, 영광송",
                "1단부터 5단까지, 주님의 기도, 성모송 10번, 영광송, 구원을 비는 기도",
                "마침, 성모 찬송, 묵주기도를 마치는 기도, 성호경",
            ),
            lines.map { it.spoken },
        )
        lines.forEach { line -> listOf("→", "·", "–").forEach { assertFalse(it in line.spoken, line.spoken) } }
    }

    @Test
    fun noCopyUsesGuiltWords() {
        val generated = order.steps.flatMap { step ->
            listOf(visibleTitle(step), visiblePosition(step), spokenStep(step), resumeLabel(step)) +
                RosaryMove.entries.flatMap { move -> RosaryMystery.entries.map { announcement(move, step, it) } }
        } + orderSummaryLines(order.summary).flatMap { listOf(it.text, it.spoken) } +
            completionMessage(LocalDate(2026, 10, 6)).let { listOf(it.text, it.spoken) }
        assertNoGuiltWords(generated + RosaryCopy.ALL + startScreenCopy() + prayingScreenCopy())
    }

    /** Every string of the start screen across night/day, in progress or not, from another day, confirming, each device state. */
    private fun startScreenCopy(): List<String> {
        val inProgress = RosaryProgress(RosaryMystery.SORROWFUL, section = 2, bead = 4, prayerDay = LocalDate(2026, 10, 2))
        return listOf(snapshotAt("2026-10-03T01:00"), snapshotAt("2026-10-04T08:00")).flatMap { snapshot ->
            listOf(null, inProgress).flatMap { progress ->
                HapticAvailability.entries.flatMap { availability ->
                    listOf(true, false).flatMap { confirming ->
                        val state = buildRosaryStartUiState(
                            snapshot, progress, RosaryPreferences(), prayedToday = true,
                            RosaryStartChoices(confirming = confirming, availability = availability), requested = RosaryMystery.LUMINOUS,
                        )
                        with(state) {
                            listOfNotNull(
                                resume?.position, resume?.dayNote?.text, resume?.dayNote?.spoken, prayedTitle, setTitle,
                                setSupporting, boundaryNote, startLabel, confirmation, hapticsDescription,
                            ) + choices.map { it.label }
                        }
                    }
                }
            }
        }
    }

    /** Every string of the praying screen on every step, on and off its record day, and when completed. */
    private fun prayingScreenCopy(): List<String> {
        val day = LocalDate(2026, 10, 2)
        return order.steps.indices.flatMap { index ->
            listOf(day, LocalDate(2026, 10, 3)).flatMap { now ->
                val state = buildRosaryPrayingUiState(PrayingSession.Active(RosaryMystery.GLORIOUS, index, RosaryMove.ADVANCED, day), now)
                    as RosaryPrayingUiState.Praying
                listOf(state.eyebrow, state.title, state.position, state.spokenState, state.advanceLabel, state.advanceActionLabel, state.hint)
            }
        } + (buildRosaryPrayingUiState(PrayingSession.Finished(RosaryMystery.GLORIOUS, day), day) as RosaryPrayingUiState.Completed)
            .let { listOf(it.mysteryLabel, it.message.text, it.message.spoken) }
    }

    private fun snapshotAt(local: String): TodaySnapshot {
        val dateTime = LocalDateTime.parse(local)
        val boundary = LocalTime(3, 0)
        return TodaySnapshot(dateTime.date, PrayerDay.of(dateTime, boundary), Seoul, boundary)
    }
}
