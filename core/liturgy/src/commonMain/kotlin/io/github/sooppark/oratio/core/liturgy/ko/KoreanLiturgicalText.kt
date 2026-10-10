package io.github.sooppark.oratio.core.liturgy.ko

import io.github.sooppark.oratio.core.liturgy.CalendarSource
import io.github.sooppark.oratio.core.liturgy.Celebration
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade
import io.github.sooppark.oratio.core.liturgy.DevotionMonth
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay
import io.github.sooppark.oratio.core.liturgy.LiturgicalSeason
import io.github.sooppark.oratio.core.liturgy.SundayCycle
import io.github.sooppark.oratio.core.liturgy.TemporalDay
import io.github.sooppark.oratio.core.liturgy.VotiveMass
import io.github.sooppark.oratio.core.liturgy.WeekdayCycle
import kotlinx.datetime.DayOfWeek

/**
 * 머리글에 보여 주는 하루의 제목(docs/02 §8-2, docs/03 §6).
 *
 * @property primary 전례일의 이름, 없으면 시간 전례의 날("연중 제26주간 월요일").
 * @property secondary [primary]가 성인이나 성모 전례일이면 시간 전례의 날, 아니면 null이다.
 * @property notes 덧붙이는 줄: 기념("… 기념")과 기원 미사·신심 미사("설 기원 미사").
 */
data class DayTitle(val primary: String, val secondary: String?, val notes: List<String>)

/**
 * 전례력의 한국어 글(design §6). 모든 문자열은 감수 상태가 붙은 초안이다(docs/07). 싣는 문자열 중 사람이
 * 매일미사와 대조하지 않은 것이 있으면 출시 관문이 실패한다. 엔진은 이 패키지를 import하지 않는다.
 */
object KoreanLiturgicalText {

    /** "연중 시기", "파스카 성삼일", … */
    fun season(season: LiturgicalSeason): String = Label.season(season).text

    /** "녹색", "자색", "장미색", "백색", "홍색". */
    fun color(color: LiturgicalColor): String = Label.color(color).text

    /** "대축일", "축일", "기념일", "선택 기념일". */
    fun grade(grade: CelebrationGrade): String = Label.grade(grade).text

    /** 시간 전례의 날: "연중 제26주간 월요일", "부활 팔일 축제 수요일", "성탄 팔일 축제 제5일". */
    fun temporalTitle(temporal: TemporalDay): String = when (temporal) {
        is TemporalDay.Advent ->
            if (temporal.isSunday) TitleTemplate.ADVENT_SUNDAY.format(week = temporal.week)
            else TitleTemplate.ADVENT_WEEKDAY.format(week = temporal.week, dayOfWeek = temporal.dayOfWeek)
        is TemporalDay.ChristmasOctave -> TitleTemplate.CHRISTMAS_OCTAVE_DAY.format(number = temporal.day)
        is TemporalDay.ChristmasTime ->
            if (temporal.afterEpiphany) TitleTemplate.CHRISTMAS_AFTER_EPIPHANY.format(dayOfWeek = temporal.dayOfWeek)
            else TitleTemplate.CHRISTMAS_BEFORE_EPIPHANY.format(number = temporal.januaryDay)
        is TemporalDay.Lent -> when {
            temporal.week == 0 -> TitleTemplate.AFTER_ASH_WEDNESDAY.format(dayOfWeek = temporal.dayOfWeek)
            temporal.isSunday -> TitleTemplate.LENT_SUNDAY.format(week = temporal.week)
            else -> TitleTemplate.LENT_WEEKDAY.format(week = temporal.week, dayOfWeek = temporal.dayOfWeek)
        }
        is TemporalDay.HolyWeek -> TitleTemplate.HOLY_WEEK_DAY.format(dayOfWeek = temporal.dayOfWeek)
        is TemporalDay.EasterOctave -> TitleTemplate.EASTER_OCTAVE_DAY.format(dayOfWeek = temporal.dayOfWeek)
        is TemporalDay.Easter -> when {
            temporal.isSunday && temporal.week == 2 -> TitleTemplate.DIVINE_MERCY_SUNDAY.format()
            temporal.isSunday -> TitleTemplate.EASTER_SUNDAY.format(week = temporal.week)
            else -> TitleTemplate.EASTER_WEEKDAY.format(week = temporal.week, dayOfWeek = temporal.dayOfWeek)
        }
        is TemporalDay.Ordinary ->
            if (temporal.isSunday) TitleTemplate.ORDINARY_SUNDAY.format(week = temporal.week)
            else TitleTemplate.ORDINARY_WEEKDAY.format(week = temporal.week, dayOfWeek = temporal.dayOfWeek)
    }

    /**
     * 전례일의 이름: "… 대축일", "… 기념일", 또는 그날 고유의 이름("주님 수난 성지 주일"). [withGrade]가
     * false이면 등급 말을 뺀다(등급을 따로 보여 주는 머리글용).
     */
    fun celebrationName(celebration: Celebration, withGrade: Boolean = true): String {
        val name = koName(celebration.id)
        val grade = celebration.grade
        return when {
            !withGrade || grade == null -> if (grade == null) name.full ?: name.base else name.base
            else -> name.full ?: "${name.base} ${grade(grade)}"
        }
    }

    /** 기원 미사나 신심 미사의 줄: "설 기원 미사", "… 신심 미사". */
    fun votiveName(votive: VotiveMass): String = koVotiveName(votive.id).let { it.full ?: it.base }

    /** 머리글 카드에 보여 주는 성월 글("순교자 성월"). 없으면 null이다. 색은 아니다(docs/03 §3-4). */
    fun devotionNote(day: LiturgicalDay): String? = day.devotionMonth?.let { Label.devotion(it).text }

    /** [day]의 머리글 제목([DayTitle] 참고). */
    fun title(day: LiturgicalDay): DayTitle {
        val temporal = day.temporal?.let(::temporalTitle) ?: ""
        val celebration = day.celebration
        val primary = celebration?.let { celebrationName(it) } ?: temporal
        val showTemporal = celebration != null &&
            (celebration.source != CalendarSource.PROPER_OF_TIME || celebration.grade == CelebrationGrade.MEMORIAL)
        val notes = day.commemorations.map { TitleTemplate.COMMEMORATION.format(name = celebrationName(it, withGrade = false)) } +
            day.votiveMasses.map(::votiveName)
        return DayTitle(primary, temporal.takeIf { showTemporal }, notes)
    }

    /**
     * [day]에 적용되는 독서 주기. 해당이 없으면 ""이다(임시 규칙, docs/07 F-16):
     * 주일과 대축일로 지내는 날 → 주일 주기("가해"), 연중 평일 → 평일 주기("2해"),
     * 그 밖에는 "" — 다른 시기의 평일(부활 팔일 축제와 성주간 포함)과 연중이 아닌 때의 축일·기념일은
     * 해마다 같은 독서를 쓴다.
     */
    fun cycles(day: LiturgicalDay): String {
        val isSunday = day.temporal?.isSunday ?: (day.date.dayOfWeek == DayOfWeek.SUNDAY)
        val label = when {
            isSunday || day.celebration?.grade == CelebrationGrade.SOLEMNITY ->
                day.sundayCycle?.let { Label.sundayCycle(it).text }
            day.season == LiturgicalSeason.ORDINARY -> day.weekdayCycle?.let { Label.weekdayCycle(it).text }
            else -> null
        }
        return label.orEmpty()
    }

    /** 화면 낭독기가 머리글에서 읽는 한 구절: "연중 시기, 녹색, 연중 제26주간 월요일" (docs/02 §8-2). */
    fun accessibilitySummary(day: LiturgicalDay): String {
        val title = title(day)
        return listOfNotNull(season(day.season), color(day.color), title.primary, title.secondary).joinToString(", ")
    }

    private val TemporalDay.isSunday: Boolean get() = dayOfWeek == DayOfWeek.SUNDAY
}

/** 제목 형식(design §1 표). `{w}` 주간, `{n}` 번호, `{요일}` 요일. 모두 초안이다(docs/07 §B). */
internal enum class TitleTemplate(val pattern: String, val review: Review = Review.Draft) {
    ADVENT_SUNDAY("대림 제{w}주일"),
    ADVENT_WEEKDAY("대림 제{w}주간 {요일}"),
    CHRISTMAS_OCTAVE_DAY("성탄 팔일 축제 제{n}일"),
    CHRISTMAS_BEFORE_EPIPHANY("1월 {n}일"),
    CHRISTMAS_AFTER_EPIPHANY("주님 공현 대축일 후 {요일}"),
    AFTER_ASH_WEDNESDAY("재의 수요일 후 {요일}"),
    LENT_SUNDAY("사순 제{w}주일"),
    LENT_WEEKDAY("사순 제{w}주간 {요일}"),
    HOLY_WEEK_DAY("성주간 {요일}"),
    EASTER_OCTAVE_DAY("부활 팔일 축제 {요일}"),
    DIVINE_MERCY_SUNDAY("부활 제2주일 (하느님의 자비 주일)"),
    EASTER_SUNDAY("부활 제{w}주일"),
    EASTER_WEEKDAY("부활 제{w}주간 {요일}"),
    ORDINARY_SUNDAY("연중 제{w}주일"),
    ORDINARY_WEEKDAY("연중 제{w}주간 {요일}"),
    COMMEMORATION("{이름} 기념"),
    ;

    fun format(week: Int? = null, number: Int? = null, dayOfWeek: DayOfWeek? = null, name: String? = null): String {
        var text = pattern
        if (week != null) text = text.replace("{w}", week.toString())
        if (number != null) text = text.replace("{n}", number.toString())
        if (dayOfWeek != null) text = text.replace("{요일}", Label.weekday(dayOfWeek).text)
        if (name != null) text = text.replace("{이름}", name)
        return text
    }
}

/** 포매터의 어휘. 각각 감수 상태가 붙는다(docs/07 §B). */
internal enum class Label(val text: String, val review: Review = Review.Draft) {
    SEASON_ADVENT("대림 시기"),
    SEASON_CHRISTMAS("성탄 시기"),
    SEASON_ORDINARY("연중 시기"),
    SEASON_LENT("사순 시기"),
    SEASON_TRIDUUM("파스카 성삼일"),
    SEASON_EASTER("부활 시기"),
    COLOR_GREEN("녹색"),
    COLOR_VIOLET("자색"),
    COLOR_ROSE("장미색"),
    COLOR_WHITE("백색"),
    COLOR_RED("홍색"),
    GRADE_SOLEMNITY("대축일"),
    GRADE_FEAST("축일"),
    GRADE_MEMORIAL("기념일"),
    GRADE_OPTIONAL_MEMORIAL("선택 기념일"),
    MONDAY("월요일"),
    TUESDAY("화요일"),
    WEDNESDAY("수요일"),
    THURSDAY("목요일"),
    FRIDAY("금요일"),
    SATURDAY("토요일"),
    SUNDAY("주일"),
    DEVOTION_ST_JOSEPH("성 요셉 성월"),
    DEVOTION_MARY("성모 성월"),
    DEVOTION_SACRED_HEART("예수 성심 성월"),
    DEVOTION_MARTYRS("순교자 성월"),
    DEVOTION_ROSARY("묵주 기도 성월"),
    DEVOTION_HOLY_SOULS("위령 성월"),
    CYCLE_A("가해"),
    CYCLE_B("나해"),
    CYCLE_C("다해"),
    CYCLE_I("1해"),
    CYCLE_II("2해"),
    ;

    companion object {
        fun season(s: LiturgicalSeason): Label = when (s) {
            LiturgicalSeason.ADVENT -> SEASON_ADVENT
            LiturgicalSeason.CHRISTMAS -> SEASON_CHRISTMAS
            LiturgicalSeason.ORDINARY -> SEASON_ORDINARY
            LiturgicalSeason.LENT -> SEASON_LENT
            LiturgicalSeason.TRIDUUM -> SEASON_TRIDUUM
            LiturgicalSeason.EASTER -> SEASON_EASTER
        }

        fun color(c: LiturgicalColor): Label = when (c) {
            LiturgicalColor.GREEN -> COLOR_GREEN
            LiturgicalColor.VIOLET -> COLOR_VIOLET
            LiturgicalColor.ROSE -> COLOR_ROSE
            LiturgicalColor.WHITE -> COLOR_WHITE
            LiturgicalColor.RED -> COLOR_RED
        }

        fun grade(g: CelebrationGrade): Label = when (g) {
            CelebrationGrade.SOLEMNITY -> GRADE_SOLEMNITY
            CelebrationGrade.FEAST -> GRADE_FEAST
            CelebrationGrade.MEMORIAL -> GRADE_MEMORIAL
            CelebrationGrade.OPTIONAL_MEMORIAL -> GRADE_OPTIONAL_MEMORIAL
        }

        fun weekday(d: DayOfWeek): Label = when (d) {
            DayOfWeek.MONDAY -> MONDAY
            DayOfWeek.TUESDAY -> TUESDAY
            DayOfWeek.WEDNESDAY -> WEDNESDAY
            DayOfWeek.THURSDAY -> THURSDAY
            DayOfWeek.FRIDAY -> FRIDAY
            DayOfWeek.SATURDAY -> SATURDAY
            DayOfWeek.SUNDAY -> SUNDAY
        }

        fun devotion(m: DevotionMonth): Label = when (m) {
            DevotionMonth.ST_JOSEPH -> DEVOTION_ST_JOSEPH
            DevotionMonth.MARY -> DEVOTION_MARY
            DevotionMonth.SACRED_HEART -> DEVOTION_SACRED_HEART
            DevotionMonth.MARTYRS -> DEVOTION_MARTYRS
            DevotionMonth.ROSARY -> DEVOTION_ROSARY
            DevotionMonth.HOLY_SOULS -> DEVOTION_HOLY_SOULS
        }

        fun sundayCycle(c: SundayCycle): Label = when (c) {
            SundayCycle.A -> CYCLE_A
            SundayCycle.B -> CYCLE_B
            SundayCycle.C -> CYCLE_C
        }

        fun weekdayCycle(c: WeekdayCycle): Label = when (c) {
            WeekdayCycle.I -> CYCLE_I
            WeekdayCycle.II -> CYCLE_II
        }
    }
}
