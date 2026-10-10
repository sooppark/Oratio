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
  * 달력 보기(design §5-7, review S4): 9일기도의 예정 날짜가 닿는 모든 달을 순서대로
  * (2~3개월, 이어 가기 뒤에는 더), 각각 일요일 시작 격자 모델로 만들고 9일기도의 날을
  * [prayerDay] 기준으로 표시한다. 밀려서 비게 된 날짜는 평범한 날짜이다.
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
    // 일요일 시작: 월요일(ISO 1) 앞에는 빈칸이 하나, 일요일(ISO 7) 앞에는 없다.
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
