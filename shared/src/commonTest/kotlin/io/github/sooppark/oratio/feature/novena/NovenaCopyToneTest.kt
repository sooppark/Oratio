package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.app.navigation.NovenaFormMode
import io.github.sooppark.oratio.core.data.novena.MysteryCycle
import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.data.novena.NovenaDayRecord
import io.github.sooppark.oratio.core.data.novena.NovenaDayStatus
import io.github.sooppark.oratio.core.data.novena.NovenaKind
import io.github.sooppark.oratio.core.data.novena.NovenaPhase
import io.github.sooppark.oratio.core.data.novena.NovenaShift
import io.github.sooppark.oratio.core.data.novena.RecordKind
import io.github.sooppark.oratio.core.data.rosary.RosaryMystery
import io.github.sooppark.oratio.feature.pray.GuiltWords
import io.github.sooppark.oratio.feature.today.TODAY_NOVENA_NOTE
import io.github.sooppark.oratio.feature.today.todayNovenaSection
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * docs/02 §8-4 acceptance 8: 화면이 놓일 수 있는 모든 상태(목록, 입력, 모든 날의 패널을 가진 상세,
 * 오늘 영역)에서 탓하는 표현이 없다(디자인 리뷰 D-7 목록). novena와 기도일의 조합마다 화면 상태를 만들어
 * 화면이 보여 주거나 읽어 줄 모든 문자열을 훑는다.
 */
class NovenaCopyToneTest {
    /** 모든 상황의 novena: 종류 × 주기 × 이력(새로 시작, 가져옴, 1·3·10일 연속, 오늘 체크, 막힘, 마침, 보관, 예정). */
    private fun matrix(): List<Novena> = NovenaKind.entries.flatMap { kind ->
        kind.allowedCycles.flatMap { cycle ->
            val last = kind.length
            listOf(
                novena(kind = kind, cycle = cycle),
                novena(kind = kind, cycle = cycle, importedThrough = minOf(5, last - 1)),
                novena(kind = kind, cycle = cycle, onDay = 1..2),
                novena(kind = kind, cycle = cycle, onDay = 1..(last - 4).coerceAtLeast(1)),
                novena(kind = kind, cycle = cycle, onDay = listOf(1)),
                novena(kind = kind, cycle = cycle, onDay = (1..2) + 6, ack = 3),
                novena(
                    kind = kind,
                    cycle = cycle,
                    onDay = 1..2,
                    extra = listOf(NovenaDayRecord(last, RecordKind.ON_DAY, day("2026-07-03").plus(last - 1, DateTimeUnit.DAY), TEST_INSTANT)),
                ),
                novena(kind = kind, cycle = cycle, onDay = 1..last),
                novena(kind = kind, cycle = cycle, archived = true),
                novena(kind = kind, cycle = cycle, start = "2026-12-01"),
                novena(
                    kind = kind,
                    cycle = cycle,
                    onDay = 1..2,
                    shifts = listOf(NovenaShift(1, 3, day("2026-07-08")), NovenaShift(2, 4, day("2026-07-12"))),
                ),
            )
        }
    }

    /** 07-03에 시작하는 novena의 시작 전부터 끝난 한참 뒤까지의 기도일. */
    private val prayerDays: List<LocalDate> = listOf(0, 1, 2, 4, 6, 8, 9, 12, 13, 27, 28, 40, 53, 54, 60, 90)
        .map { day("2026-07-02").plus(it, DateTimeUnit.DAY) }

    private fun everyString(): List<String> = buildList {
        addAll(constants())
        NovenaPhase.entries.forEach { add(NovenaCopy.phaseDescription(it)) }
        (RosaryMystery.entries + null).forEach { mystery ->
            (NovenaPhase.entries + null).forEach { phase -> add(NovenaCopy.dailyGuide(mystery, phase)) }
        }
        MysteryCycle.entries.forEach { add(NovenaCopy.cycleName(it)); add(NovenaCopy.cycleDescription(it)) }
        NovenaKind.entries.forEach { add(NovenaCopy.kindName(it)); add(NovenaCopy.kindDescription(it)); add(NovenaCopy.dayOutOfRange(it)) }

        val novenas = matrix()
        prayerDays.forEach { p ->
            val list = novenaListUiState(novenas.mapIndexed { index, it -> it.copy(id = index + 1L) }, p)
            list.active.forEach { item ->
                addAll(listOfNotNull(item.title, item.todayLine, item.datesLine, item.spokenDatesLine, item.progressLine, item.intentionPreview))
                item.prompt?.let { addAll(listOfNotNull(it.heading, it.message, it.continueHint)) }
            }
            list.past.forEach { add(it.text); add(it.spokenText) }
            todayNovenaSection(novenas.mapIndexed { index, it -> it.copy(id = index + 1L) }, p)?.let { section ->
                section.rows.forEach { add(it.label); add(it.detail) }
                section.prompts.forEach { addAll(listOfNotNull(it.heading, it.message, it.continueHint)) }
            }
            novenas.forEach { novena ->
                (1..novena.length).forEach { d ->
                    val status = novena.status(d, p)
                    add(NovenaCopy.spokenCell(novena, d, status))
                    add(NovenaCopy.dayLine(novena, d))
                }
                add(NovenaCopy.countsLine(novena.counts(p)))
                detailStrings(novena, p)
                novena.missedRun(p)?.let { run ->
                    add(NovenaCopy.missedMessage(run, novena, p))
                    add(NovenaCopy.continueHint(run, novena, todayTicked = true))
                    add(NovenaCopy.continueHint(run, novena, todayTicked = false))
                }
            }
        }
        NovenaDayStatus.entries.forEach { add(NovenaCopy.statusWord(it)) }

        // 입력: 새로 시작과 가져오기, 경계 전후, 모든 종류의 입력.
        listOf(snapshotAt("2026-07-25T12:00"), snapshotAt("2026-07-26T02:30")).forEach { snapshot ->
            NovenaKind.entries.forEach { kind ->
                val inputs = listOf(
                    NovenaFormInput(kind),
                    NovenaFormInput(kind, dayText = "5"),
                    NovenaFormInput(kind, dayText = "99"),
                    NovenaFormInput(kind, monthText = "7", dateText = "3"),
                    NovenaFormInput(kind, monthText = "7", dateText = "30"),
                    NovenaFormInput(kind, monthText = "13", dateText = "1"),
                )
                NovenaFormMode.entries.forEach { mode ->
                    inputs.forEach { input ->
                        val form = novenaFormUiState(mode, input, snapshot, "", atCap = false)
                        addAll(listOfNotNull(form.title, form.submitLabel, form.startNote, form.problem))
                        form.summary?.let { addAll(listOf(it.datesLine, it.spokenDatesLine, it.todayLine)) }
                    }
                }
            }
        }
    }

    /** [p]일에 [novena]의 상세 화면이 보여 주거나 읽어 줄 모든 것(모든 날의 패널 포함). */
    private fun MutableList<String>.detailStrings(novena: Novena, p: LocalDate) {
        val screen = novenaDetailUiState(novena, p)
        with(screen.today) { addAll(listOfNotNull(heading, spokenHeading, title, mystery, guide, checkLabel, message)) }
        screen.today.rosary?.let { add(NovenaCopy.rosaryLabel(it)) }
        screen.prompt?.let { addAll(listOfNotNull(it.message, it.continueHint)) }
        addAll(listOf(screen.title, screen.datesLine, screen.spokenDatesLine, screen.countsLine, screen.gridLabel))
        screen.sections.forEach { section ->
            addAll(listOfNotNull(section.title, section.spokenTitle, section.supporting))
            section.cells.forEach { cell -> add(cell.spokenLabel); add(cell.markLabel); cell.actions.forEach { addAll(listOfNotNull(it.label, it.hint)) } }
        }
        screen.months.forEach { month ->
            add(month.title)
            month.weeks.flatten().filterNotNull().forEach { addAll(listOfNotNull(it.markLabel, it.spokenLabel)) }
            month.agenda.forEach { add(it.text); add(it.spokenText) }
        }
        screen.history.forEach { add(it.text); add(it.spokenText) }
        (1..novena.length).forEach { d ->
            with(dayPanel(novena, d, p)) {
                addAll(listOfNotNull(heading, spokenHeading, detail, markLabel, statusLine))
                actions.forEach { addAll(listOfNotNull(it.label, it.hint)) }
            }
        }
    }

    private fun constants(): List<String> = with(NovenaCopy) {
        listOf(
            CYCLE_IS_FIXED, MISSED_INVITATION, KEEP, KEEP_HINT, CONTINUE, CONTINUE_BLOCKED, LIST_TITLE, ACTIVE_SECTION,
            PAST_SECTION, START_NEW, IMPORT, OPEN, VIEW, EMPTY_TITLE, EMPTY_MESSAGE, CAP_NOTE, CAP_REACHED, FINISHED, ARCHIVED,
            FORM_NEW_TITLE, FORM_IMPORT_TITLE, KIND_SECTION, CYCLE_SECTION, IMPORT_SECTION, IMPORT_HELP, START_DATE_LABEL,
            MONTH_FIELD, DATE_FIELD, TODAY_DAY_PREFIX, TODAY_DAY_FIELD, DAY_DOWN, DAY_UP, INTENTION_SECTION,
            INTENTION_PLACEHOLDER, INTENTION_FIELD, INTENTION_PRIVACY, SUBMIT_NEW, SUBMIT_IMPORT, START_NOT_A_DATE,
            INTENTION_TITLE, SAVE, CLEAR_MEMO, ARCHIVED_NOTE, ROSARY_HINT, CALENDAR_VIEW, TODAY_PANEL, IMPORTED_LINE,
            PRAYED_TODAY, PRAYED_THAT_DAY, PRAYED_THAT_DAY_HINT, MADE_UP_TODAY, MADE_UP_TODAY_HINT, CLEAR_RECORD,
            HISTORY_SECTION, INTENTION_HEADING, EDIT_MEMO, WRITE_MEMO, NO_MEMO, ARCHIVE, ARCHIVE_CONFIRM, DELETE,
            DELETE_CONFIRM, CANCEL,
        ) + legend.values + WEEKDAYS + TODAY_NOVENA_NOTE
    }

    @Test
    fun noGuiltWordsInAnyState() {
        // given
        val strings = everyString().toSet()
        assertTrue(strings.size > 500, "the matrix produced ${strings.size} distinct strings")

        // when
        val offending = strings.flatMap { text -> GuiltWords.filter { it in text }.map { "\"$text\" contains \"$it\"" } }

        // then
        if (offending.isNotEmpty()) fail(offending.joinToString("\n"))
    }
}
