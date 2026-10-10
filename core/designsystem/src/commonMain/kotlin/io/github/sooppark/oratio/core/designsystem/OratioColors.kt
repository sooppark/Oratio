package io.github.sooppark.oratio.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * 현재 테마의 색 역할이다(docs/03 §2).
 *
 * 슬롯은 원시 토큰이 아니라 **역할**이다. 고대비 모드(§2-6)에서는 중립색 역할마다 한 단계 더 어두운 토큰이 채워진다.
 * [inkMuted]에는 ink, [inkSubtle]에는 inkMuted, [line]에는 inkSubtle이 들어가고 강조색 묶음은 그대로다. 쓰임은 다음과 같다.
 * - [ink] / [inkMuted]: 글자(모든 종이 표면 위에서 ≥ 4.5:1).
 * - [inkSubtle]: 비활성 상태와 상호작용 경계에만 쓴다(≥ 3:1). 안내문·본문에는 쓰지 않는다.
 * - [line]: 장식용 구분선에만 쓴다.
 * - [accent] 글자: 라이트 모드의 [paperSunken] 위에는 쓰지 않는다(Rose/Gold는 4.5:1 미만, §2-4).
 * - [accentContainer]: 종이와 거의 구별되지 않으므로(1.11–1.17:1) 선택된
 *   컨테이너에는 반드시 아이콘이나 글자를 함께 쓴다.
 *
 * 인스턴스는 [oratioColors]가 만들며, 값은 §2-5의 대비 테스트가 검증한다.
 */
@Immutable
class OratioColors internal constructor(
    val paper: Color,
    val paperRaised: Color,
    val paperSunken: Color,
    val line: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val isDark: Boolean,
    val isHighContrast: Boolean,
)

/**
 * 라이트·다크 모드(선택적으로 고대비)에서 [accent]의 색 역할을 만든다.
 *
 * 강조색 묶음은 docs/03 §2-3을 따르며 새 hex 값을 만들지 않는다.
 * - onAccent = paperRaised(라이트) / paper(다크)
 * - accentContainer = 컨테이너(라이트) / paperRaised(다크 — 밤에는 색 입힌 표면을 쓰지 않는다)
 * - onAccentContainer = ink(라이트) / accent(다크)
 */
fun oratioColors(
    accent: OratioAccent,
    darkTheme: Boolean,
    highContrast: Boolean = false,
): OratioColors {
    val neutrals = ColorTokens.neutrals(darkTheme)
    val tokens = ColorTokens.accent(accent)
    val accentColor = if (darkTheme) tokens.accentDark else tokens.accentLight
    return OratioColors(
        paper = neutrals.paper,
        paperRaised = neutrals.paperRaised,
        paperSunken = neutrals.paperSunken,
        line = if (highContrast) neutrals.inkSubtle else neutrals.line,
        ink = neutrals.ink,
        inkMuted = if (highContrast) neutrals.ink else neutrals.inkMuted,
        inkSubtle = if (highContrast) neutrals.inkMuted else neutrals.inkSubtle,
        accent = accentColor,
        onAccent = if (darkTheme) neutrals.paper else neutrals.paperRaised,
        accentContainer = if (darkTheme) neutrals.paperRaised else tokens.containerLight,
        onAccentContainer = if (darkTheme) accentColor else neutrals.ink,
        isDark = darkTheme,
        isHighContrast = highContrast,
    )
}
