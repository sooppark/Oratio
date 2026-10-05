package io.github.sooppark.oratio

import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay

/**
 * Liturgical colour → design-system accent (docs/03 §3-1). The only bridge between the two core
 * modules: `core:designsystem` does not know [LiturgicalColor] and `core:liturgy` does not know
 * [OratioAccent] (docs/04 §2). White becomes [OratioAccent.Gold] because white vanishes on paper.
 */
fun LiturgicalColor.toOratioAccent(): OratioAccent = when (this) {
    LiturgicalColor.GREEN -> OratioAccent.Green
    LiturgicalColor.VIOLET -> OratioAccent.Violet
    LiturgicalColor.ROSE -> OratioAccent.Rose
    LiturgicalColor.WHITE -> OratioAccent.Gold
    LiturgicalColor.RED -> OratioAccent.Red
}

/**
 * Theme accent of [day] (docs/03 §3-3, docs/04 §7-5): the colour the user [pinned] wins; otherwise
 * days ranked a feast or higher (UNLY 59 levels 1–8: solemnities, feasts, Sundays and the days above
 * them) take the day's own colour, and every other day — memorials, privileged weekdays, weekdays —
 * keeps the season colour.
 *
 * So the header's colour (always `day.color`) and the theme can differ: 2026-05-29, a memorial of
 * martyrs in Ordinary Time, shows 홍색 in the header on a Green theme; 2026-09-20, the Korean
 * Martyrs' solemnity, turns the theme Red. A votive Mass (설·한가위) never changes either.
 */
fun themeAccent(day: LiturgicalDay, pinned: OratioAccent? = null): OratioAccent =
    pinned ?: (if (day.rank.isFeastOrHigher) day.color else day.seasonColor).toOratioAccent()
