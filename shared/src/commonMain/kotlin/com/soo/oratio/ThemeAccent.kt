package com.soo.oratio

import com.soo.oratio.core.designsystem.OratioAccent
import com.soo.oratio.core.liturgy.LiturgicalColor

/**
 * 전례색 → 디자인 시스템 액센트(docs/03 §3-1). 전례일 머리의 배지에만 쓴다(테마 강조색은 항상 Blue). 두 core 모듈을 잇는 유일한 다리이다. `core:designsystem`은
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
