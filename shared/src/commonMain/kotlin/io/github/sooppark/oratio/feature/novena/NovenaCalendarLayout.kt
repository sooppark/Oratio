package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.Novena
import io.github.sooppark.oratio.core.designsystem.component.CalendarAgendaRow
import io.github.sooppark.oratio.core.designsystem.component.CalendarDay
import io.github.sooppark.oratio.core.designsystem.component.CalendarMonthModel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.onDay
import kotlinx.datetime.plusMonth
import kotlinx.datetime.yearMonth

/**
 * 달력 보기 (design §5-7, review S4): every month the novena's planned dates touch, in order
 * (2–3 months, more after 이어 가기), each as a Sunday-first grid model with the novena's days
 * marked as on [prayerDay]. Dates a shift left behind are plain dates.
 */
internal fun novenaCalendarMonths(novena: Novena, prayerDay: LocalDate): List<CalendarMonthModel> {
    val dayByDate = novena.plannedDates.withIndex().associate { (index, date) -> date to index + 1 }
    val last = novena.endDate.yearMonth
    return generateSequence(novena.plannedDates.first().yearMonth) { month -> if (month < last) month.plusMonth() else null }
        .map { month -> calendarMonth(month, novena, dayByDate, prayerDay) }
        .toList()
}

private fun calendarMonth(month: YearMonth, novena: Novena, dayByDate: Map<LocalDate, Int>, prayerDay: LocalDate): CalendarMonthModel {
    val dates = (1..month.numberOfDays).map { month.onDay(it) }
    val cells: List<CalendarDay?> = dates.map { date ->
        val day = dayByDate[date] ?: return@map CalendarDay(date.day.toString())
        val status = novena.status(day, prayerDay)
        CalendarDay(
            dateLabel = date.day.toString(),
            key = day,
            mark = NovenaCopy.mark(status),
            markLabel = NovenaCopy.statusWord(status),
            spokenLabel = NovenaCopy.spokenCalendarDay(novena, day, status),
        )
    }
    // Sunday first: Monday (ISO 1) has one blank before it, Sunday (ISO 7) none.
    val leading = month.firstDay.dayOfWeek.isoDayNumber % 7
    val padded = List(leading) { null } + cells
    val weeks = (padded + List((7 - padded.size % 7) % 7) { null }).chunked(7)
    val agenda = dates.mapNotNull { date ->
        val day = dayByDate[date] ?: return@mapNotNull null
        val status = novena.status(day, prayerDay)
        CalendarAgendaRow(
            key = day,
            text = NovenaCopy.agendaText(novena, day),
            mark = NovenaCopy.mark(status),
            markLabel = NovenaCopy.statusWord(status),
            spokenText = NovenaCopy.spokenAgendaText(novena, day),
        )
    }
    return CalendarMonthModel(NovenaCopy.monthTitle(month.year, month.month.number), NovenaCopy.WEEKDAYS, weeks, agenda)
}
