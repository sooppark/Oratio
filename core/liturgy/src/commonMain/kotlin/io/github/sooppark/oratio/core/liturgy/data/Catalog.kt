package io.github.sooppark.oratio.core.liturgy.data

import io.github.sooppark.oratio.core.liturgy.CalendarSource
import io.github.sooppark.oratio.core.liturgy.Celebration
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade
import io.github.sooppark.oratio.core.liturgy.CelebrationId
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalRank
import io.github.sooppark.oratio.core.liturgy.internal.YearAnchors
import kotlinx.datetime.LocalDate

/** 전례일이 누구를 기리는지. 순위와 출처가 같을 때의 두 번째 우열 기준(design §3 T2): 주님, 마리아, 성인 순. */
internal enum class Person { LORD, MARY, SAINT }

/** 카탈로그 행의 출시 단계. 엔진은 [P0] 행만 낸다. */
internal enum class Tier {
    /** 지금 싣는다: 대축일, 축일, 의무 기념일(그리고 한국 고유). */
    P0,

    /** 선택 기념일과 토요일의 성모 기념 — 판정기는 다루지만 카탈로그는 아직 싣지 않는다. */
    P1,

    /** 한국어 이름을 아직 감수하지 않은 행: 데이터에는 두되 내지 않는다(출시 대비 예비). */
    HELD,
    ;

    val isEmitted: Boolean get() = this == P0
}

/** 이동하기 전, 전례일이 한 달력 연도의 어느 날에 드는지. */
internal sealed interface DateRule {
    data class Fixed(val month: Int, val day: Int) : DateRule

    /** [rule]은 docs/07에 쓰는 사람이 읽는 설명이다(예: "부활 + 56일"). */
    class Movable(val rule: String, val compute: (YearAnchors) -> LocalDate) : DateRule {
        override fun toString(): String = "Movable($rule)"
    }
}

/** 카탈로그의 한 행(design §2). [rankOverride]를 지정하지 않으면 [rank]는 등급·출처·인물에서 정해진다. */
internal data class CalendarEntry(
    val id: CelebrationId,
    val grade: CelebrationGrade?,
    val color: LiturgicalColor,
    val source: CalendarSource,
    val person: Person,
    val date: DateRule,
    val rankOverride: LiturgicalRank? = null,
    val tier: Tier = Tier.P0,
) {
    val rank: LiturgicalRank = rankOverride ?: when (grade) {
        CelebrationGrade.SOLEMNITY ->
            if (source == CalendarSource.KOREA) LiturgicalRank.PROPER_SOLEMNITY else LiturgicalRank.SOLEMNITY
        CelebrationGrade.FEAST -> when {
            person == Person.LORD -> LiturgicalRank.FEAST_OF_THE_LORD
            source == CalendarSource.KOREA -> LiturgicalRank.PROPER_FEAST
            else -> LiturgicalRank.FEAST
        }
        CelebrationGrade.MEMORIAL ->
            if (source == CalendarSource.KOREA) LiturgicalRank.PROPER_MEMORIAL else LiturgicalRank.MEMORIAL
        CelebrationGrade.OPTIONAL_MEMORIAL -> LiturgicalRank.OPTIONAL_MEMORIAL
        null -> error("$id has no grade: it needs a rankOverride")
    }

    fun dateIn(anchors: YearAnchors): LocalDate = when (date) {
        is DateRule.Fixed -> LocalDate(anchors.year, date.month, date.day)
        is DateRule.Movable -> date.compute(anchors)
    }

    fun toCelebration(transferredFrom: LocalDate? = null): Celebration =
        Celebration(id, grade, rank, color, source, transferredFrom)
}

/** 판정기가 본 달력: 찾아보기 좋게 색인한 행들. 낼 단계의 행만 색인한다. */
internal class Catalog(val entries: List<CalendarEntry>) {
    val byId: Map<CelebrationId, CalendarEntry> = entries.associateBy { it.id }

    private val emitted = entries.filter { it.tier.isEmitted }

    /** 내는 시간 전례 행(이동 전례일, 그리고 고정 날짜의 성탄과 천주의 성모 마리아). */
    val properOfTime: List<CalendarEntry> = emitted.filter { it.source == CalendarSource.PROPER_OF_TIME }

    /**
     * 대축일보다 낮은(순위 단계 > 4: 축일과 기념일) 고정 날짜 성인 전례 행 중 내는 것, `month * 100 + day` 기준.
     * 제 날짜에만 고려한다 — 축일과 기념일은 옮기지 않는다.
     */
    val dailyFixed: Map<Int, List<CalendarEntry>> = emitted
        .filter { it.date is DateRule.Fixed && it.source != CalendarSource.PROPER_OF_TIME && it.rank.level > LiturgicalRank.PROPER_SOLEMNITY.level }
        .groupBy { (it.date as DateRule.Fixed).let { d -> d.month * 100 + d.day } }

    /**
     * 대축일 단계(design §3 placeSolemnities)에서 배치하는 고정 행: 순위 단계 <= 4, 본래 날짜순.
     * 성탄과 천주의 성모 마리아는 시간 전례라 막히지 않으므로 하루의 후보군(pool)에 남는다.
     */
    val fixedSolemnities: List<CalendarEntry> = emitted
        .filter { it.date is DateRule.Fixed && it.source != CalendarSource.PROPER_OF_TIME && it.rank.level <= LiturgicalRank.PROPER_SOLEMNITY.level }
        .sortedBy { (it.date as DateRule.Fixed).let { d -> d.month * 100 + d.day } }

    companion object {
        /** 한국 교회의 달력: 시간 전례 + 보편 전례력에 한국 고유 전례력을 덧댄 것. */
        val KOREA: Catalog = Catalog(applyPatches(ProperOfTime + GeneralRomanCalendar, KoreaProperCalendar))
    }
}

/** 한 나라의 고유 전례력이 보편 전례력에 가하는 변경(design §2). */
internal sealed interface CalendarPatch {
    /** [id]를 [grade]로 올린다. 그 행은 고유 달력의 것이 된다(대축일이면 순위 단계 4). */
    data class Elevate(val id: CelebrationId, val grade: CelebrationGrade) : CalendarPatch

    data class Add(val entry: CalendarEntry) : CalendarPatch
}

internal fun applyPatches(base: List<CalendarEntry>, patches: List<CalendarPatch>): List<CalendarEntry> {
    var result = base
    for (patch in patches) {
        result = when (patch) {
            is CalendarPatch.Elevate -> {
                require(result.any { it.id == patch.id }) { "Elevate: unknown ${patch.id}" }
                result.map { if (it.id == patch.id) it.copy(grade = patch.grade, source = CalendarSource.KOREA) else it }
            }
            is CalendarPatch.Add -> {
                require(result.none { it.id == patch.entry.id }) { "Add: duplicate ${patch.entry.id}" }
                result + patch.entry
            }
        }
    }
    return result
}
