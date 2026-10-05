package io.github.sooppark.oratio.core.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.sooppark.oratio.core.designsystem.component.CalendarAgendaRow
import io.github.sooppark.oratio.core.designsystem.component.CalendarDay
import io.github.sooppark.oratio.core.designsystem.component.CalendarMonthModel
import io.github.sooppark.oratio.core.designsystem.component.MonthCalendar
import io.github.sooppark.oratio.core.designsystem.component.NovenaCell
import io.github.sooppark.oratio.core.designsystem.component.NovenaCellSection
import io.github.sooppark.oratio.core.designsystem.component.NovenaLegend
import io.github.sooppark.oratio.core.designsystem.component.NovenaMark
import io.github.sooppark.oratio.core.designsystem.component.NovenaProgress

// NovenaProgress and MonthCalendar in the catalog: a 54-day sample with every mark. Sample data only.

private val MarkWords = linkedMapOf(
    NovenaMark.Done to "완료",
    NovenaMark.MadeUp to "보충",
    NovenaMark.Imported to "가져옴",
    NovenaMark.Missed to "미완료",
    NovenaMark.Today to "오늘",
    NovenaMark.Upcoming to "예정",
)

/** Day 1–3 imported, 4–10 done, 11 made up, 12–13 missed, 14 today, the rest upcoming. */
private fun sampleMark(day: Int): NovenaMark = when {
    day <= 3 -> NovenaMark.Imported
    day <= 10 -> NovenaMark.Done
    day == 11 -> NovenaMark.MadeUp
    day <= 13 -> NovenaMark.Missed
    day == 14 -> NovenaMark.Today
    else -> NovenaMark.Upcoming
}

private fun sampleCell(day: Int): NovenaCell {
    val mark = sampleMark(day)
    val word = MarkWords.getValue(mark)
    return NovenaCell(day, "$day", word, "${day}일째, $word", mark)
}

private val SampleSections = listOf(
    NovenaCellSection("청원 · 1–27일째", (1..27).map(::sampleCell), spokenTitle = "청원, 1일째부터 27일째까지"),
    NovenaCellSection("감사 · 28–54일째", (28..54).map(::sampleCell), spokenTitle = "감사, 28일째부터 54일째까지"),
)

/** July 2026 starts on a Wednesday; the sample novena starts on the 3rd (day 1). */
private val SampleMonth: CalendarMonthModel = run {
    val dates: List<CalendarDay?> = List(3) { null } + (1..31).map { date ->
        val day = date - 2
        if (day >= 1) {
            val mark = sampleMark(day)
            CalendarDay("$date", key = day, mark = mark, markLabel = MarkWords.getValue(mark), spokenLabel = "7월 ${date}일, ${day}일째, ${MarkWords.getValue(mark)}")
        } else {
            CalendarDay("$date")
        }
    }
    CalendarMonthModel(
        title = "2026년 7월",
        weekdayLabels = listOf("일", "월", "화", "수", "목", "금", "토"),
        weeks = (dates + List((7 - dates.size % 7) % 7) { null }).chunked(7),
        agenda = (3..31).map { date ->
            val day = date - 2
            CalendarAgendaRow(day, "7월 ${date}일 · ${day}일째", sampleMark(day), MarkWords.getValue(sampleMark(day)))
        },
    )
}

@Composable
internal fun NovenaShowcase() {
    var selected by rememberSaveable { mutableStateOf<Int?>(14) }
    Caption("NovenaProgress — 54칸: 색 + 아이콘 + 글자. 선택: ${selected?.let { "${it}일째" } ?: "없음"}")
    NovenaProgress(SampleSections, selectedDay = selected, onDayClick = { selected = it }, modifier = Modifier.fillMaxWidth())
    NovenaLegend(MarkWords)
    Caption("MonthCalendar — 칸이 48dp보다 좁거나 글자가 크면 목록으로 바뀐다")
    MonthCalendar(SampleMonth, selectedKey = selected, onSelect = { selected = it })
    Caption("MonthCalendar — 목록 형태(강제)")
    MonthCalendar(SampleMonth, selectedKey = selected, onSelect = { selected = it }, forceAgenda = true)
}
