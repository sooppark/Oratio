package io.github.sooppark.oratio.core.liturgy.data

import io.github.sooppark.oratio.core.liturgy.CalendarSource.KOREA
import io.github.sooppark.oratio.core.liturgy.CelebrationGrade
import io.github.sooppark.oratio.core.liturgy.CelebrationId
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor

/**
 * 한국 교회의 고유 전례력. 보편 전례력에 덧대는 패치다(docs/04 §7-9, CBCK 매일미사).
 *
 * - 9/20 한국 순교 성인: 보편 전례력에서는 기념일, 한국에서는 대축일(순위 단계 4) — 연중 주일과 겹쳐도
 *   지낸다(2026).
 * - 5/29 복자 윤지충 바오로와 동료들(2014 시복): 고유 의무 기념일(순위 단계 11).
 * - 12/8 한국 교회의 수호자이신 원죄 없이 잉태되신 동정 마리아: 이미 대축일이며 한국어 제목만 다르다.
 * - 7/5 한국 성직자들의 수호자 성 김대건 안드레아: 2019 CBCK 결정 이후 신심 미사이며 달력의 전례일이
 *   아니다 — [io.github.sooppark.oratio.core.liturgy.VotiveMassId] 참고.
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
