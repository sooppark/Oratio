package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.DayOfWeek

/**
 * The day of the Proper of Time (temporal cycle) a date falls on: which part of the liturgical year, which week and
 * which weekday. Every date has one. A day may also carry a [Celebration] that names it instead (e.g. Palm Sunday).
 *
 * Week formulas (docs/04 §7-6): Advent `(d − advent1) / 7 + 1`; Lent `(d − Lent Sunday I) / 7 + 1`, with Ash Wednesday
 * to the following Saturday as week 0; Easter `(d − Easter) / 7 + 1`; Ordinary Time as in docs/04 §7-6.
 */
sealed interface TemporalDay {
    val dayOfWeek: DayOfWeek

    /** Week number within the part of the year, or null where weeks are not numbered. */
    val week: Int?

    /** 대림 — Advent Sunday I to December 24. [decemberDay] is 17..24 on the weekdays of December 17–24, else null. */
    data class Advent(override val week: Int, override val dayOfWeek: DayOfWeek, val decemberDay: Int?) : TemporalDay

    /** 성탄 팔일 축제 — December 25 ([day] 1) to January 1 ([day] 8). */
    data class ChristmasOctave(val day: Int, override val dayOfWeek: DayOfWeek) : TemporalDay {
        override val week: Int? get() = null
    }

    /** 성탄 시기 — January 2 to the Baptism of the Lord. [afterEpiphany] is true after the Epiphany Sunday. */
    data class ChristmasTime(val januaryDay: Int, val afterEpiphany: Boolean, override val dayOfWeek: DayOfWeek) : TemporalDay {
        override val week: Int? get() = null
    }

    /** 사순 — Ash Wednesday ([week] 0) to the Saturday before Palm Sunday ([week] 5). */
    data class Lent(override val week: Int, override val dayOfWeek: DayOfWeek) : TemporalDay

    /** 성주간 — Palm Sunday to Holy Saturday. */
    data class HolyWeek(override val dayOfWeek: DayOfWeek) : TemporalDay {
        override val week: Int? get() = null
    }

    /** 부활 팔일 축제 — Easter Sunday to the following Saturday (Easter week 1). */
    data class EasterOctave(override val dayOfWeek: DayOfWeek) : TemporalDay {
        override val week: Int get() = 1
    }

    /** 부활 시기 — Easter Sunday II ([week] 2) to Pentecost ([week] 8). */
    data class Easter(override val week: Int, override val dayOfWeek: DayOfWeek) : TemporalDay

    /** 연중 — both parts of Ordinary Time, [week] 1..34. */
    data class Ordinary(override val week: Int, override val dayOfWeek: DayOfWeek) : TemporalDay
}
