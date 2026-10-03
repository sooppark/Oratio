package io.github.sooppark.oratio.core.liturgy.review

import io.github.sooppark.oratio.core.liturgy.CalendarSource
import io.github.sooppark.oratio.core.liturgy.Celebration
import io.github.sooppark.oratio.core.liturgy.CelebrationId
import io.github.sooppark.oratio.core.liturgy.LiturgicalCalendar
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.core.liturgy.VotiveKind
import io.github.sooppark.oratio.core.liturgy.VotiveMass
import io.github.sooppark.oratio.core.liturgy.VotiveMassId
import io.github.sooppark.oratio.core.liturgy.data.CalendarEntry
import io.github.sooppark.oratio.core.liturgy.data.Catalog
import io.github.sooppark.oratio.core.liturgy.data.DateRule
import io.github.sooppark.oratio.core.liturgy.data.LunarHolidayTable
import io.github.sooppark.oratio.core.liturgy.data.Tier
import io.github.sooppark.oratio.core.liturgy.ko.KoName
import io.github.sooppark.oratio.core.liturgy.ko.KoreanLiturgicalText
import io.github.sooppark.oratio.core.liturgy.ko.Label
import io.github.sooppark.oratio.core.liturgy.ko.Review
import io.github.sooppark.oratio.core.liturgy.ko.TitleTemplate
import io.github.sooppark.oratio.core.liturgy.ko.koName
import io.github.sooppark.oratio.core.liturgy.ko.koVotiveName
import kotlinx.datetime.LocalDate

/**
 * Generated part of docs/07 (between the markers): tables a person reviews against the 매일미사 by reading.
 * Deterministic: depends only on the catalog, the Korean names and the engine (no clock).
 */
internal object ReviewDocGenerator {
    const val BEGIN = "<!-- BEGIN GENERATED -->"
    const val END = "<!-- END GENERATED -->"

    private const val YEAR = 2026
    private val text = KoreanLiturgicalText
    private val catalog = Catalog.KOREA

    /** Notes a reviewer needs next to a row (oracle differences, provisional rules, open questions). */
    private val notes: Map<CelebrationId, String> = mapOf(
        CelebrationId.HOLY_SATURDAY to "색은 임시 자색(§F-8)",
        CelebrationId.HOLY_THURSDAY to "하루 전체를 성삼일로 본다(docs/04 §7-4)",
        CelebrationId.HOLY_FAMILY to "성탄이 주일인 해는 12/30(§F-4)",
        CelebrationId.IMMACULATE_HEART to "다른 의무 기념일과 겹치면 성모 우선(임시, §F-3). LitCal은 둘 다 선택 기념일",
        CelebrationId.MARY_MOTHER_OF_THE_CHURCH to "다른 의무 기념일과 겹치면 우선(CDW 2018)",
        CelebrationId.ALL_SOULS to "등급 없음, 순위 3. 테마 자색(§F-6)",
        CelebrationId.JOSEPH to "칭호에 '수호자'가 들어가는지(§F-7)",
        CelebrationId.MARY_MAGDALENE to "2016 교령으로 축일. LitCal은 아직 기념일로 표기",
        CelebrationId.KOREAN_MARTYRS to "보편 전례력은 의무 기념일, 한국은 대축일(순위 4). LitCal은 백색으로 표기",
        CelebrationId.PAUL_YUN_JI_CHUNG_AND_COMPANIONS to "교회의 어머니 기념일(성령 강림 다음 월요일)과 겹치면 생략(2023, 2034)",
        CelebrationId.IMMACULATE_CONCEPTION to "대림 주일과 겹치면 다음 날(2024·2030 12/9)",
        CelebrationId.MARTHA_MARY_AND_LAZARUS to "2021 교령으로 세 분 기념",
    )

    fun generate(): String = buildString {
        appendLine(BEGIN)
        appendLine("<!-- 이 구간은 ReviewDocTest가 생성한다. 손으로 고치지 말고 ./gradlew :core:liturgy:jvmTest -Poratio.updateReviewDoc=true 로 갱신한다. -->")
        appendLine()
        templates()
        properOfTime()
        sanctoral()
        korea()
        lunar()
        appendLine(END)
    }

    private fun StringBuilder.templates() {
        appendLine("## B. 제목 형식과 어휘")
        appendLine()
        appendLine("| 형식 | 2026 예 | 상태 |")
        appendLine("|---|---|---|")
        val examples = mapOf(
            TitleTemplate.ADVENT_SUNDAY to "2026-11-29", TitleTemplate.ADVENT_WEEKDAY to "2026-12-17",
            TitleTemplate.CHRISTMAS_OCTAVE_DAY to "2026-12-29", TitleTemplate.CHRISTMAS_BEFORE_EPIPHANY to "2026-01-03",
            TitleTemplate.CHRISTMAS_AFTER_EPIPHANY to "2026-01-05", TitleTemplate.AFTER_ASH_WEDNESDAY to "2026-02-19",
            TitleTemplate.LENT_SUNDAY to "2026-03-15", TitleTemplate.LENT_WEEKDAY to "2026-03-17",
            TitleTemplate.HOLY_WEEK_DAY to "2026-03-30", TitleTemplate.EASTER_OCTAVE_DAY to "2026-04-08",
            TitleTemplate.DIVINE_MERCY_SUNDAY to "2026-04-12", TitleTemplate.EASTER_SUNDAY to "2026-04-19",
            TitleTemplate.EASTER_WEEKDAY to "2026-04-24", TitleTemplate.ORDINARY_SUNDAY to "2026-09-27",
            TitleTemplate.ORDINARY_WEEKDAY to "2026-09-28", TitleTemplate.COMMEMORATION to "2026-02-23",
        )
        for (template in TitleTemplate.entries) {
            val iso = examples.getValue(template)
            val day = LiturgicalCalendar.dayOf(LocalDate.parse(iso))
            val example = if (template == TitleTemplate.COMMEMORATION) text.title(day).notes.first() else text.temporalTitle(day.temporal!!)
            appendLine("| `${template.pattern}` | $example (${link(day.date)}) | ${status(template.review)} |")
        }
        appendLine()
        appendLine("| 어휘 | 상태 |")
        appendLine("|---|---|")
        for ((group, labels) in Label.entries.groupBy { it.name.substringBefore('_').let { p -> labelGroup(p, it) } }) {
            appendLine("| $group: ${labels.joinToString(" · ") { it.text }} | ${statusOf(labels.map { it.review })} |")
        }
        appendLine()
        appendLine("- 머리글 예: ${text.accessibilitySummary(LiturgicalCalendar.dayOf(LocalDate(YEAR, 9, 28)))} / " +
            "${text.accessibilitySummary(LiturgicalCalendar.dayOf(LocalDate(YEAR, 5, 29)))} / 독서 주기 ${text.cycles(LiturgicalCalendar.dayOf(LocalDate(YEAR, 9, 28)))}")
        appendLine()
    }

    private fun labelGroup(prefix: String, label: Label): String = when (prefix) {
        "SEASON" -> "시기"
        "COLOR" -> "색"
        "GRADE" -> "등급"
        "DEVOTION" -> "성월"
        "CYCLE" -> "독서 주기"
        else -> if (label.ordinal in Label.MONDAY.ordinal..Label.SUNDAY.ordinal) "요일" else prefix
    }

    private fun StringBuilder.properOfTime() {
        val rows = catalog.entries.filter { it.source == CalendarSource.PROPER_OF_TIME }
        appendLine("## C. 시간 전례 (${rows.size})")
        appendLine()
        tableHeader()
        rows.forEach { row(it) }
        appendLine()
    }

    private fun StringBuilder.sanctoral() {
        val rows = catalog.entries
            .filter { it.source == CalendarSource.GENERAL_ROMAN && it.id != CelebrationId.IMMACULATE_CONCEPTION }
            .sortedBy { (it.date as DateRule.Fixed).let { d -> d.month * 100 + d.day } }
        appendLine("## D. 보편 전례력 성인 축일 (${rows.size})")
        appendLine()
        appendLine("대축일·위령의 날·축일·의무 기념일. 선택 기념일은 P1이라 아직 싣지 않는다. 12/8은 E에 있다.")
        appendLine()
        for ((month, monthRows) in rows.groupBy { (it.date as DateRule.Fixed).month }) {
            appendLine("### ${month}월")
            appendLine()
            tableHeader()
            monthRows.forEach { row(it) }
            appendLine()
        }
    }

    private fun StringBuilder.korea() {
        val rows = catalog.entries.filter { it.source == CalendarSource.KOREA || it.id == CelebrationId.IMMACULATE_CONCEPTION }
            .sortedBy { (it.date as DateRule.Fixed).let { d -> d.month * 100 + d.day } }
        appendLine("## E. 한국 고유 전례일과 신심·기원 미사")
        appendLine()
        tableHeader()
        rows.forEach { row(it) }
        for (id in VotiveMassId.entries) votiveRow(id)
        appendLine()
    }

    private fun StringBuilder.lunar() {
        appendLine("### E-1. 설·한가위 표 ${LunarHolidayTable.years.first}–${LunarHolidayTable.years.last} (tools/lunar 생성, KASI 대조 전)")
        appendLine()
        appendLine("기원 미사는 그날 순위가 5단계 이하일 때만 제시한다(임시 규칙, §F-1). '겹침'은 주일이나 축일 이상인 날.")
        appendLine()
        appendLine("| 연도 | 설 | 그날 | 설 기원 미사 | 한가위 | 그날 | 한가위 수확 감사 미사 |")
        appendLine("|---|---|---|---|---|---|---|")
        for ((i, year) in LunarHolidayTable.years.withIndex()) {
            val s = LiturgicalCalendar.dayOf(LunarHolidayTable.seollal[i])
            val c = LiturgicalCalendar.dayOf(LunarHolidayTable.chuseok[i])
            appendLine("| $year | ${s.date} | ${dayLabel(s)} | ${offered(s, VotiveMassId.SEOLLAL)} | ${c.date} | ${dayLabel(c)} | ${offered(c, VotiveMassId.CHUSEOK)} |")
        }
        appendLine()
    }

    private fun dayLabel(day: LiturgicalDay): String {
        val title = text.title(day).primary
        return if (day.rank.isFeastOrHigher) "**겹침** $title (순위 ${day.rank.level})" else title
    }

    private fun offered(day: LiturgicalDay, id: VotiveMassId): String =
        if (day.votiveMasses.any { it.id == id }) "제시" else "**제외**"

    private fun StringBuilder.tableHeader() {
        appendLine("| 날짜/규칙 | key | 등급(순위) | 색 | 출처 | 한국어 이름(초안) | $YEAR 거행일 | 상태 | 메모 |")
        appendLine("|---|---|---|---|---|---|---|---|---|")
    }

    private fun StringBuilder.row(entry: CalendarEntry) {
        val celebration = entry.toCelebration()
        val name = koName(entry.id)
        val rule = when (val d = entry.date) {
            is DateRule.Fixed -> "${d.month}/${d.day}"
            is DateRule.Movable -> d.rule
        }
        val grade = (entry.grade?.let(text::grade) ?: "—") + " (${entry.rank.level})"
        val observed = LiturgicalCalendar.observedDate(entry.id, YEAR)
        val (observedCell, memo) = observedAndMemo(entry, observed)
        val memoAll = listOfNotNull(memo, notes[entry.id]).joinToString(" ")
        appendLine(
            "| $rule | `${entry.id.key}` | $grade | ${text.color(entry.color)} | ${source(entry.source)} | " +
                "${text.celebrationName(celebration)} | $observedCell | ${status(name.review)} | $memoAll |",
        )
    }

    private fun StringBuilder.votiveRow(id: VotiveMassId) {
        val name: KoName = koVotiveName(id)
        val sample = when (id) {
            VotiveMassId.SEOLLAL -> LunarHolidayTable.seollal[YEAR - LunarHolidayTable.years.first]
            VotiveMassId.CHUSEOK -> LunarHolidayTable.chuseok[YEAR - LunarHolidayTable.years.first]
            VotiveMassId.ANDREW_KIM_TAEGON_DEVOTIONAL -> LocalDate(YEAR, 7, 5)
        }
        val votive: VotiveMass = LiturgicalCalendar.dayOf(sample).votiveMasses.single { it.id == id }
        val rule = when (id) {
            VotiveMassId.SEOLLAL -> "음력 1/1"
            VotiveMassId.CHUSEOK -> "음력 8/15"
            VotiveMassId.ANDREW_KIM_TAEGON_DEVOTIONAL -> "7/5"
        }
        val kind = if (votive.kind == VotiveKind.DEVOTIONAL) "신심 미사" else "기원 미사(선택)"
        val memo = when (id) {
            VotiveMassId.ANDREW_KIM_TAEGON_DEVOTIONAL -> "2019 추계 총회 결정, 대축일 아님. 주일과 겹칠 때 머리글(§F-2)"
            else -> "그날 전례일 제목 아래 한 줄로 표시(임시, §F-1)"
        }
        appendLine(
            "| $rule | `${id.key}` | $kind | ${text.color(votive.color)} | 한국 | ${text.votiveName(votive)} | " +
                "${link(sample)} | ${status(name.review)} | $memo |",
        )
    }

    /** The year's date with its 매일미사 link, or why it is not kept and where to compare instead. */
    private fun observedAndMemo(entry: CalendarEntry, observed: LocalDate?): Pair<String, String?> {
        if (observed != null) {
            val day = LiturgicalCalendar.dayOf(observed)
            val celebration: Celebration? = day.celebration?.takeIf { it.id == entry.id }
            val memo = when {
                celebration?.transferredFrom != null -> "$YEAR: ${celebration.transferredFrom}에서 이동."
                celebration == null -> "$YEAR: ${text.title(day).primary}에 기념만."
                else -> null
            }
            return link(observed) to memo
        }
        val natural = when (val d = entry.date) {
            is DateRule.Fixed -> LocalDate(YEAR, d.month, d.day)
            is DateRule.Movable -> d.compute(io.github.sooppark.oratio.core.liturgy.internal.YearAnchors(YEAR))
        }
        val impeding = text.title(LiturgicalCalendar.dayOf(natural)).primary
        val next = (YEAR + 1..YEAR + 10).firstNotNullOfOrNull { LiturgicalCalendar.observedDate(entry.id, it) }
        val nextCell = next?.let { "다음 거행 ${link(it)}" } ?: ""
        return "— ($natural $impeding)" to "$YEAR 생략. $nextCell".trim()
    }

    private fun link(date: LocalDate): String {
        val compact = date.toString().replace("-", "")
        return "[$date](https://missa.cbck.or.kr/DailyMissa/$compact)"
    }

    private fun source(source: CalendarSource): String = when (source) {
        CalendarSource.PROPER_OF_TIME -> "시간 전례"
        CalendarSource.GENERAL_ROMAN -> "보편"
        CalendarSource.KOREA -> "한국"
    }

    fun status(review: Review): String = when (review) {
        Review.Draft -> "감수 필요"
        Review.ResearchCited -> "감수 필요 (자료 인용 docs/04 §7-9)"
        is Review.Compared -> "확인 ${review.on} ${review.by}"
    }

    private fun statusOf(reviews: List<Review>): String =
        if (reviews.all { it is Review.Compared }) "확인" else "감수 필요"

    /** Every emitted Korean string with its review status (the release gate's input). */
    fun shippedStrings(): List<Pair<String, Review>> = buildList {
        catalog.entries.filter { it.tier == Tier.P0 }.forEach { add("celebration ${it.id.key}" to koName(it.id).review) }
        VotiveMassId.entries.forEach { add("votive ${it.key}" to koVotiveName(it).review) }
        TitleTemplate.entries.forEach { add("template ${it.name}" to it.review) }
        Label.entries.forEach { add("label ${it.name}" to it.review) }
    }
}
