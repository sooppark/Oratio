package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.LocalDate

/**
 * What the liturgical calendar says about one calendar [date]. Obtain it from [LiturgicalCalendar.dayOf].
 *
 * Skeleton scope (docs/04 §7-1): season and colour only. Next-phase properties (`seasonColor`, `rank`,
 * `celebration`, `week`, `sundayCycle`, `weekdayCycle`, `devotionMonth`) will be appended after [color]
 * with default values, so existing property reads and constructor calls keep compiling.
 *
 * @property date the civil date this describes (no time of day or time zone; see docs/04 §6-2).
 * @property season the liturgical season the date falls in.
 * @property color the colour of the day's liturgy, shown in the header. The theme accent is decided
 *   by `shared` (docs/04 §7-5) and may differ from it once memorials are added.
 * @property seasonColor the colour of the [season] (docs/04 §7-5): violet in Advent and Lent, white at Christmas
 *   and Easter, green in Ordinary Time. The Triduum has no season colour of its own, so it equals [color] there.
 */
data class LiturgicalDay(
    val date: LocalDate,
    val season: LiturgicalSeason,
    val color: LiturgicalColor,
    val seasonColor: LiturgicalColor = color,
)
