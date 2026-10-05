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
import io.github.sooppark.oratio.feature.today.TODAY_NOVENA_NOTE
import io.github.sooppark.oratio.feature.today.todayNovenaSection
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * docs/02 §8-4 acceptance 8: no wording that blames (design-review D-7 list), in any state the
 * screens can be in (list, form, detail with every day's panel, 오늘's section). Builds the screens' states for a matrix of novenas and prayer days and scans
 * every string they would show or speak.
 */
class NovenaCopyToneTest {
    private val forbidden = listOf(
        "실패", "끊", "놓치", "놓친", "놓쳤", "놓침", "밀림", "밀린", "밀렸", "밀려",
        "미뤘", "미룬", "늦었", "늦게", "빠뜨", "빼먹", "못 했", "못했",
    )

    /** Novenas in every situation: kinds × cycles × history (fresh, imported, runs of 1/3/10 days, ticked today, blocked, finished, archived, upcoming). */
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

    /** Prayer days from before the start to well after the end of a novena that starts 07-03. */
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

        // Forms: new and import, before and after the boundary, every kind of entry.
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

    /** Everything the detail screen shows or speaks for [novena] on [p], including every day's panel. */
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
        val strings = everyString().toSet()
        assertTrue(strings.size > 500, "the matrix produced ${strings.size} distinct strings")
        val offending = strings.flatMap { text -> forbidden.filter { it in text }.map { "\"$text\" contains \"$it\"" } }
        if (offending.isNotEmpty()) fail(offending.joinToString("\n"))
    }
}
