package io.github.sooppark.oratio

import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.liturgy.LiturgicalColor
import io.github.sooppark.oratio.core.liturgy.LiturgicalDay

/**
 * 전례색 → 디자인 시스템 액센트(docs/03 §3-1). 두 core 모듈을 잇는 유일한 다리이다. `core:designsystem`은
 * [LiturgicalColor]를 모르고 `core:liturgy`는 [OratioAccent]를 모른다(docs/04 §2). 흰색은 종이 위에서 사라지므로
 * [OratioAccent.Gold]가 된다.
 */
fun LiturgicalColor.toOratioAccent(): OratioAccent = when (this) {
    LiturgicalColor.GREEN -> OratioAccent.Green
    LiturgicalColor.VIOLET -> OratioAccent.Violet
    LiturgicalColor.ROSE -> OratioAccent.Rose
    LiturgicalColor.WHITE -> OratioAccent.Gold
    LiturgicalColor.RED -> OratioAccent.Red
}

/**
 * [day]의 테마 액센트(docs/03 §3-3, docs/04 §7-5). 사용자가 [pinned]한 색이 우선한다. 아니면 축일 이상의 등급인 날
 * (UNLY 59의 1–8등급: 대축일, 축일, 주일과 그 위의 날)은 그날 고유의 색을 따르고, 그 밖의 모든 날
 * — 기념일, 특별 평일, 평일 — 은 시기의 색을 유지한다.
 *
 * 그래서 머리글의 색(항상 `day.color`)과 테마가 다를 수 있다. 2026-05-29는 연중시기 순교자 기념일로 머리글에는
 * 홍색이 나오고 테마는 Green이다. 2026-09-20 한국 순교자 대축일은 테마가 Red가 된다. votive Mass(설·한가위)는
 * 어느 쪽도 바꾸지 않는다.
 */
fun themeAccent(day: LiturgicalDay, pinned: OratioAccent? = null): OratioAccent =
    pinned ?: (if (day.rank.isFeastOrHigher) day.color else day.seasonColor).toOratioAccent()
