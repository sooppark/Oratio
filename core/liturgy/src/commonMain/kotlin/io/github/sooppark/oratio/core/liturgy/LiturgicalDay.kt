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
 *   Theme rule (shared): `if (rank.isFeastOrHigher) color else seasonColor`.
 * @property temporal the day of the temporal cycle (week and weekday). Always set by the engine.
 * @property celebration the celebration kept on the day (solemnity, feast, memorial, or a named day of the Proper of
 *   Time such as Palm Sunday), or null when the temporal day is kept as such.
 * @property commemorations memorials that may only be commemorated because the day is a privileged weekday
 *   (Lent, December 17–24, Christmas octave).
 * @property optionalMemorials optional memorials available on a plain weekday (P1; always empty in P0).
 * @property sundayCycle Sunday lectionary cycle of the liturgical year the date belongs to. Always set by the engine.
 * @property weekdayCycle weekday lectionary cycle of that liturgical year. Always set by the engine.
 * @property devotionMonth devotion month of the civil month (text only, docs/04 §7-10), or null.
 * @property votiveMasses votive or devotional Masses of the day (설·한가위 from the lunar table, 7/5). They never
 *   replace the day's celebration or colours.
 */
data class LiturgicalDay(
    val date: LocalDate,
    val season: LiturgicalSeason,
    val color: LiturgicalColor,
    val seasonColor: LiturgicalColor = color,
    val rank: LiturgicalRank = LiturgicalRank.WEEKDAY,
    val temporal: TemporalDay? = null,
    val celebration: Celebration? = null,
    val commemorations: List<Celebration> = emptyList(),
    val optionalMemorials: List<Celebration> = emptyList(),
    val sundayCycle: SundayCycle? = null,
    val weekdayCycle: WeekdayCycle? = null,
    val devotionMonth: DevotionMonth? = null,
    val votiveMasses: List<VotiveMass> = emptyList(),
) {
    /** Week number of the [temporal] day, or null where weeks are not numbered (see [TemporalDay.week]). */
    val week: Int? get() = temporal?.week
}
