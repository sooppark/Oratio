package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.test.assertEquals

/** ISO-8601 날짜 리터럴. 예: `date("2026-04-05")`. */
internal fun date(iso: String): LocalDate = LocalDate.parse(iso)

internal fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)

internal fun LocalDate.minusDays(days: Int): LocalDate = minus(days, DateTimeUnit.DAY)

/** [year]의 모든 날짜, 1월 1일부터 12월 31일까지. */
internal fun daysOf(year: Int): Iterable<LocalDate> = LocalDate(year, 1, 1)..LocalDate(year, 12, 31)

/**
 * [date]의 시기와 그날의 색(머리글 색)을 확인한다. 이 두 가지만 본다. 날은 순위·전례일·주기 등도 갖지만
 * 그것은 전용 테스트가 확인한다.
 */
internal fun assertDay(date: LocalDate, season: LiturgicalSeason, color: LiturgicalColor) {
    val day = LiturgicalCalendar.dayOf(date)
    assertEquals(date, day.date, "dayOf($date).date")
    assertEquals(season to color, day.season to day.color, "dayOf($date): (season, color)")
}

internal fun assertDay(iso: String, season: LiturgicalSeason, color: LiturgicalColor) {
    assertDay(date(iso), season, color)
}

/** 그날에 어떤 전례일이 있든 [date]의 시기와 시기 색을 확인한다. */
internal fun assertSeason(date: LocalDate, season: LiturgicalSeason, seasonColor: LiturgicalColor) {
    val day = LiturgicalCalendar.dayOf(date)
    assertEquals(season to seasonColor, day.season to day.seasonColor, "dayOf($date): (season, seasonColor)")
}

internal fun day(iso: String): LiturgicalDay = LiturgicalCalendar.dayOf(date(iso))

/** [iso]에 지켜지는 전례일(null이면 없음, 시간 전례일을 지킨다)과, 옮겼다면 원래 날짜를 확인한다. */
internal fun assertCelebration(iso: String, expected: CelebrationId?, transferredFrom: String? = null) {
    val celebration = day(iso).celebration
    assertEquals(expected, celebration?.id, "celebration on $iso")
    assertEquals(transferredFrom?.let(::date), celebration?.transferredFrom, "transferredFrom of $expected on $iso")
}

/** shared가 쓰는 테마 규칙(design §0, docs/03 §3-3): 축일 이상이 테마를 정하고, 나머지는 시기 색을 유지한다. */
internal fun LiturgicalDay.themeColor(): LiturgicalColor = if (rank.isFeastOrHigher) color else seasonColor

/** 반복이 많은 전수 검사용 단언이다. 메시지는 실패할 때만 만든다(미리 만들면 네이티브 테스트 시간을 잡아먹는다). */
internal inline fun check(condition: Boolean, message: () -> String) {
    if (!condition) kotlin.test.fail(message())
}

internal inline fun <T> checkEquals(expected: T, actual: T, message: () -> String) {
    if (expected != actual) kotlin.test.fail("${message()} — expected <$expected>, actual <$actual>")
}
