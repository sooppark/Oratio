package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.DayOfWeek

/**
 * 한 날짜가 속한 시간 전례(시간 전례 주기)의 날: 전례력 연도의 어느 부분, 몇째 주간, 무슨 요일인지.
 * 모든 날짜에 하나씩 있다. 어떤 날은 성지 주일처럼 이름을 대신 붙이는 [Celebration]을 함께 가질 수 있다.
 *
 * 주간 계산식(docs/04 §7-6): 대림 `(d − advent1) / 7 + 1`, 사순 `(d − 사순 제1주일) / 7 + 1`(재의 수요일부터
 * 다음 토요일까지는 0주간), 부활 `(d − 부활) / 7 + 1`, 연중은 docs/04 §7-6을 따른다.
 */
sealed interface TemporalDay {
    val dayOfWeek: DayOfWeek

    /** 전례력 해의 해당 부분 안에서의 주간 번호. 주간에 번호를 매기지 않으면 null이다. */
    val week: Int?

    /** 대림 — 대림 제1주일부터 12월 24일까지. [decemberDay]는 12월 17~24일의 평일이면 17..24, 아니면 null이다. */
    data class Advent(override val week: Int, override val dayOfWeek: DayOfWeek, val decemberDay: Int?) : TemporalDay

    /** 성탄 팔일 축제 — 12월 25일([day] 1)부터 1월 1일([day] 8)까지. */
    data class ChristmasOctave(val day: Int, override val dayOfWeek: DayOfWeek) : TemporalDay {
        override val week: Int? get() = null
    }

    /** 성탄 시기 — 1월 2일부터 주님 세례까지. [afterEpiphany]는 공현 주일 이후면 true다. */
    data class ChristmasTime(val januaryDay: Int, val afterEpiphany: Boolean, override val dayOfWeek: DayOfWeek) : TemporalDay {
        override val week: Int? get() = null
    }

    /** 사순 — 재의 수요일([week] 0)부터 성지 주일 전 토요일([week] 5)까지. */
    data class Lent(override val week: Int, override val dayOfWeek: DayOfWeek) : TemporalDay

    /** 성주간 — 성지 주일부터 성토요일까지. */
    data class HolyWeek(override val dayOfWeek: DayOfWeek) : TemporalDay {
        override val week: Int? get() = null
    }

    /** 부활 팔일 축제 — 부활 주일부터 다음 토요일(부활 1주간)까지. */
    data class EasterOctave(override val dayOfWeek: DayOfWeek) : TemporalDay {
        override val week: Int get() = 1
    }

    /** 부활 시기 — 부활 제2주일([week] 2)부터 성령 강림([week] 8)까지. */
    data class Easter(override val week: Int, override val dayOfWeek: DayOfWeek) : TemporalDay

    /** 연중 — 연중 시기의 두 부분 모두, [week] 1..34. */
    data class Ordinary(override val week: Int, override val dayOfWeek: DayOfWeek) : TemporalDay
}
