package io.github.sooppark.oratio.core.designsystem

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
    val NeutralsLight = NeutralTokens(
        paper = Color(0xFFFAF7F0),
        paperRaised = Color(0xFFFFFDF8),
        paperSunken = Color(0xFFF2EDE2),
        line = Color(0xFFE3DACB),
        ink = Color(0xFF2A2521),
        inkMuted = Color(0xFF5F564D),
        inkSubtle = Color(0xFF8A8075),
    )

    val NeutralsDark = NeutralTokens(
        paper = Color(0xFF1A1714),
        paperRaised = Color(0xFF24201B),
        paperSunken = Color(0xFF121010),
        line = Color(0xFF3A342D),
        ink = Color(0xFFEFE8DA),
        inkMuted = Color(0xFFBDB3A3),
        inkSubtle = Color(0xFF8E8577),
    )

    fun neutrals(darkTheme: Boolean): NeutralTokens = if (darkTheme) NeutralsDark else NeutralsLight

    fun accent(accent: OratioAccent): AccentTokens = when (accent) {
        OratioAccent.Green -> AccentTokens(Color(0xFF2F6B4A), Color(0xFFE3EFE6), Color(0xFF7FB592))
        OratioAccent.Violet -> AccentTokens(Color(0xFF5E3F86), Color(0xFFECE5F4), Color(0xFFB7A1DA))
        OratioAccent.Rose -> AccentTokens(Color(0xFFA8506F), Color(0xFFF7E4EA), Color(0xFFE39AB3))
        OratioAccent.Gold -> AccentTokens(Color(0xFF8A6A1F), Color(0xFFF4EBD2), Color(0xFFD9B75F))
        OratioAccent.Red -> AccentTokens(Color(0xFF9E2F2F), Color(0xFFF6E1DE), Color(0xFFE08A80))
    }
}
