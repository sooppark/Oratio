package com.soo.oratio.core.designsystem

import androidx.compose.ui.graphics.Color

/**
 * docs/03 §2-1, §2-2에서 확정한 hex 값의 원시 색 토큰이다.
 *
 * 의도적으로 internal이다. 화면은 원시 토큰이 아니라 [OratioColors]의 역할 슬롯([oratioColors]가 만든다)을
 * 읽으므로 docs/03 §2-3–§2-6의 대비 규칙을 우회할 수 없다.
 */
internal class NeutralTokens(
    val paper: Color,
    val paperRaised: Color,
    val paperSunken: Color,
    val line: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
)

/** docs/03 §2-2의 강조색 하나다. 어두운 컨테이너 hex는 일부러 없다(§2-3). */
internal class AccentTokens(
    val accentLight: Color,
    val containerLight: Color,
    val accentDark: Color,
)

internal object ColorTokens {
    // Serene Tech(2026-10-11): 회색 캔버스 위에 테두리 없는 흰 카드. 안쪽 묶음(paperSunken)은 카드 위에서만 쓴다.
    val NeutralsLight = NeutralTokens(
        paper = Color(0xFFF2F4F6),
        paperRaised = Color(0xFFFFFFFF),
        paperSunken = Color(0xFFF2F4F6),
        line = Color(0xFFE5E8EB),
        ink = Color(0xFF191F28),
        inkMuted = Color(0xFF4E5968),
        inkSubtle = Color(0xFF7E8894),
    )

    val NeutralsDark = NeutralTokens(
        paper = Color(0xFF17171C),
        paperRaised = Color(0xFF212128),
        paperSunken = Color(0xFF101014),
        line = Color(0xFF2E2E36),
        ink = Color(0xFFECEEF1),
        inkMuted = Color(0xFFB0B8C1),
        inkSubtle = Color(0xFF6B7684),
    )

    fun neutrals(darkTheme: Boolean): NeutralTokens = if (darkTheme) NeutralsDark else NeutralsLight

    fun accent(accent: OratioAccent): AccentTokens = when (accent) {
        OratioAccent.Blue -> AccentTokens(Color(0xFF1B64DA), Color(0xFFE8F3FF), Color(0xFF5A9CF8))
        OratioAccent.Green -> AccentTokens(Color(0xFF2F6B4A), Color(0xFFE3EFE6), Color(0xFF7FB592))
        OratioAccent.Violet -> AccentTokens(Color(0xFF5E3F86), Color(0xFFECE5F4), Color(0xFFB7A1DA))
        OratioAccent.Rose -> AccentTokens(Color(0xFFA8506F), Color(0xFFF7E4EA), Color(0xFFE39AB3))
        OratioAccent.Gold -> AccentTokens(Color(0xFF8A6A1F), Color(0xFFF4EBD2), Color(0xFFD9B75F))
        OratioAccent.Red -> AccentTokens(Color(0xFF9E2F2F), Color(0xFFF6E1DE), Color(0xFFE08A80))
    }
}
