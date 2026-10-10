package io.github.sooppark.oratio.feature.novena

import io.github.sooppark.oratio.core.data.novena.NovenaDraft
import kotlinx.datetime.LocalDate

/**
 * 새 기도/가져오기 폼에서 사용자가 하는 일. 필드(종류, 주기, 텍스트) 자체는 일시적인 입력이라
 * 화면 안에 둔다(saveable Compose 상태, docs/04 §2-7). 완성된 draft만 인텐트이다.
 */
internal sealed interface NovenaFormIntent {
    /**
     * [prayerDay](폼이 보여 주는 기도일)에 [draft]를 시작한다. 저장 중이거나 기도가 만들어진 뒤의
     * 두 번째 탭은 무시한다.
     */
    data class Submitted(val draft: NovenaDraft, val prayerDay: LocalDate) : NovenaFormIntent

    data object BackClicked : NovenaFormIntent
}

/** 폼이 Route에 요청하는 일회성 일. */
internal sealed interface NovenaFormEffect {
    /** 기도 [novenaId]가 저장되었다. 폼을 떠나 그것을 연다. */
    data class Created(val novenaId: Long) : NovenaFormEffect

    data object NavigateBack : NovenaFormEffect
}
