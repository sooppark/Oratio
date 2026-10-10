package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.LocalDate

/**
 * 전례력이 달력의 한 날짜 [date]에 대해 알려 주는 것. [LiturgicalCalendar.dayOf]나
 * [LiturgicalCalendar.daysIn]으로 얻는다.
 *
 * [color] 뒤의 속성은 기본값과 함께 덧붙인 것이므로(docs/04 §7-12) 앞의 세 인자만 넘기는 생성자 호출도 계속
 * 컴파일된다. 새 속성은 기본값을 달아 맨 뒤에만 덧붙인다.
 *
 * @property date 이 객체가 설명하는 달력 날짜(시각과 시간대 없음, docs/04 §6-2 참고).
 * @property season 그 날짜가 속한 전례 시기.
 * @property color 머리글에 보여 주는 그날 전례의 색. 전례일이 있으면 그 색, 없으면 [seasonColor]다.
 *   불변식: `color == celebration?.color ?: seasonColor`.
 * @property seasonColor [season]의 색(docs/04 §7-5): 대림·사순은 자색, 성탄·부활은 백색, 연중은 녹색이다.
 *   성삼일은 고유한 시기 색이 없으므로 여기서는 [color]와 같다.
 *   테마는 [rank]가 축일보다 낮은 날에 이 색을 쓴다(docs/03 §3-3).
 * @property rank 그날의 우선 순위(UNLY 59): 전례일을 지내면 그 전례일의 순위, 아니면 시간 전례일의 순위다.
 *   테마 규칙(shared): `if (rank.isFeastOrHigher) color else seasonColor`.
 * @property temporal 시간 전례 주기의 날(주간과 요일). 엔진이 항상 채운다.
 * @property celebration 그날 지내는 전례일(대축일, 축일, 기념일, 또는 성지 주일처럼 이름이 있는 시간 전례의 날).
 *   시간 전례일을 그대로 지내면 null이다.
 * @property commemorations 그날이 우선 평일이라 기념만 할 수 있는 기념일(사순, 12월 17–24일, 성탄 팔일 축제).
 * @property optionalMemorials 일반 평일에 고를 수 있는 선택 기념일(P1, P0에서는 항상 비어 있다).
 * @property sundayCycle 그 날짜가 속한 전례력 연도의 주일 독서 주기. 엔진이 항상 채운다.
 * @property weekdayCycle 그 전례력 연도의 평일 독서 주기. 엔진이 항상 채운다.
 * @property devotionMonth 그 달의 성월(글에만 쓴다, docs/04 §7-10). 없으면 null이다.
 * @property votiveMasses 그날의 기원 미사나 신심 미사(음력 표의 설·한가위, 7/5). 그날의 전례일이나 색을
 *   바꾸지 않는다.
 */
data class LiturgicalDay(
    val date: LocalDate,
    val season: LiturgicalSeason,
    val color: LiturgicalColor,
    val seasonColor: LiturgicalColor = color,
    val rank: LiturgicalRank = LiturgicalRank.WEEKDAY,
    val temporal: TemporalDay? = null,
    val celebration: Celebration? = null,
    val commemorations: List<Celebration> = emptyList(),
    val optionalMemorials: List<Celebration> = emptyList(),
    val sundayCycle: SundayCycle? = null,
    val weekdayCycle: WeekdayCycle? = null,
    val devotionMonth: DevotionMonth? = null,
    val votiveMasses: List<VotiveMass> = emptyList(),
) {
    /** [temporal] 날의 주간 번호. 주간에 번호를 매기지 않으면 null이다([TemporalDay.week] 참고). */
    val week: Int? get() = temporal?.week
}
