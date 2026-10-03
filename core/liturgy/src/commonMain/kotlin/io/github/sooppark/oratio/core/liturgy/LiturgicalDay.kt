package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.LocalDate

/**
 * What the liturgical calendar says about one calendar [date]. Obtain it from [LiturgicalCalendar.dayOf] or
 * [LiturgicalCalendar.daysIn].
 *
 * Properties after [color] were appended with default values (docs/04 §7-12), so constructor calls with the first
 * three arguments keep compiling. New properties are only ever appended, with defaults.
 *
 * @property date the civil date this describes (no time of day or time zone; see docs/04 §6-2).
 * @property season the liturgical season the date falls in.
 * @property color the colour of the day's liturgy, shown in the header: the celebration's colour when there is one,
 *   else [seasonColor]. Invariant: `color == celebration?.color ?: seasonColor`.
 * @property seasonColor the colour of the [season] (docs/04 §7-5): violet in Advent and Lent, white at Christmas
 *   and Easter, green in Ordinary Time. The Triduum has no season colour of its own, so it equals [color] there.
 *   The theme uses it on days whose [rank] is below a feast (docs/03 §3-3).
 * @property rank the day's precedence (UNLY 59): the celebration's rank when one is kept, else the temporal day's.
 * @property temporal the day of the temporal cycle (week and weekday). Always set by the engine.
 * @property sundayCycle Sunday lectionary cycle of the liturgical year the date belongs to. Always set by the engine.
 * @property weekdayCycle weekday lectionary cycle of that liturgical year. Always set by the engine.
 * @property devotionMonth devotion month of the civil month (text only, docs/04 §7-10), or null.
 */
data class LiturgicalDay(
    val date: LocalDate,
    val season: LiturgicalSeason,
    val color: LiturgicalColor,
    val seasonColor: LiturgicalColor = color,
    val rank: LiturgicalRank = LiturgicalRank.WEEKDAY,
    val temporal: TemporalDay? = null,
    val sundayCycle: SundayCycle? = null,
    val weekdayCycle: WeekdayCycle? = null,
    val devotionMonth: DevotionMonth? = null,
) {
    /** Week number of the [temporal] day, or null where weeks are not numbered (see [TemporalDay.week]). */
    val week: Int? get() = temporal?.week
}
