package io.github.sooppark.oratio.core.designsystem.component

import androidx.compose.ui.graphics.compositeOver
import io.github.sooppark.oratio.core.designsystem.OratioAccent
import io.github.sooppark.oratio.core.designsystem.contrastRatio
import io.github.sooppark.oratio.core.designsystem.oratioColors
import kotlin.test.Test
import kotlin.test.assertTrue

/** 인용 카드의 빛 번짐 위에서도 글자 대비가 유지된다(docs/03 §2-5, §6-18). */
class QuoteGlowContrastTest {
    /** 번짐이 모두 겹친 가장 진한 바탕에서도 본문(ink)과 출처·라벨(inkMuted)이 4.5:1 이상이다. */
    @Test
    fun textStaysReadableOnTheDarkestGlow() {
        for (accent in OratioAccent.entries) {
            for (dark in listOf(false, true)) {
                // given: 고대비 모드는 번짐을 그리지 않으므로 일반 모드만 본다
                val colors = oratioColors(accent, dark, highContrast = false)

                // when
                val darkest = colors.accent.copy(alpha = QuoteGlowMaxAlpha).compositeOver(colors.paperRaised)

                // then
                val ink = contrastRatio(colors.ink, darkest)
                val muted = contrastRatio(colors.inkMuted, darkest)
                assertTrue(ink >= 4.5 && muted >= 4.5, "$accent dark=$dark ink=$ink muted=$muted")
            }
        }
    }
}
