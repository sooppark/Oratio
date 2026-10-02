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
 * Theme accent of [day] (docs/03 §3-3, docs/04 §7-5): the colour the user [pinned] wins, otherwise
 * the day's colour.
 *
 * Skeleton rule: the engine emits no celebrations yet, so `day.color` is the season colour or the
 * Easter-cycle day's own (Palm Sunday, Good Friday, Pentecost). Next phase, when memorials arrive,
 * a memorial keeps the season colour (`seasonColor`) for the theme while the header shows the
 * memorial's colour — e.g. 2026-05-29: header 홍색, theme Green.
 */
fun themeAccent(day: LiturgicalDay, pinned: OratioAccent? = null): OratioAccent =
    pinned ?: day.color.toOratioAccent()
