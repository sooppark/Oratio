package io.github.sooppark.oratio.core.liturgy.data

import io.github.sooppark.oratio.core.liturgy.CalendarSource.KOREA
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade
import io.github.sooppark.oratio.core.liturgy.CelebrationId
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor

/**
 * Proper calendar of the Church in Korea, as a patch on the General Roman Calendar (docs/04 §7-9, CBCK 매일미사).
 *
 * - 9/20 Korean Martyrs: a memorial in the General Roman Calendar, a solemnity in Korea (rank level 4) — kept even on
 *   a Sunday of Ordinary Time (2026).
 * - 5/29 Bl. Paul Yun Ji-chung and companions (beatified 2014): proper obligatory memorial (rank level 11).
 * - 12/8 Immaculate Conception, patroness of the Church in Korea: already a solemnity; only its Korean title differs.
 * - 7/5 St Andrew Kim Taegon, patron of the Korean clergy: a devotional Mass since the 2019 CBCK decision, not a
 *   celebration of the calendar — see [io.github.sooppark.oratio.core.liturgy.VotiveMassId].
 */
internal val KoreaProperCalendar: List<CalendarPatch> = listOf(
    CalendarPatch.Elevate(CelebrationId.KOREAN_MARTYRS, CelebrationGrade.SOLEMNITY),
    CalendarPatch.Add(
        CalendarEntry(
            CelebrationId.PAUL_YUN_JI_CHUNG_AND_COMPANIONS, CelebrationGrade.MEMORIAL, LiturgicalColor.RED, KOREA,
            Person.SAINT, DateRule.Fixed(5, 29),
        ),
    ),
)
