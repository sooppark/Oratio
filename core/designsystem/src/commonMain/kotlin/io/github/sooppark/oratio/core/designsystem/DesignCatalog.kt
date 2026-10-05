package io.github.sooppark.oratio.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sooppark.oratio.core.designsystem.component.OratioCard
import io.github.sooppark.oratio.core.designsystem.component.OratioChip
import io.github.sooppark.oratio.core.designsystem.component.OratioToggle
import io.github.sooppark.oratio.core.designsystem.component.readIconLicense
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

/**
 * Design-system catalog — a verification harness, **not a product screen** (docs/03 §8).
 *
 * Owns its own state and wraps its own [OratioTheme], so every toggle works without the host:
 * accent (5, with text labels), dark, high contrast, prayer scale 0.9–2.0 in 0.1 steps and the
 * U+2060 line-break fix (type specimens only). Shows every product component of the `component`
 * package in the current theme (working toggles), neutral and accent swatches with measured
 * contrast, every type style, a line-break before/after comparison, spacing and shape samples and
 * the bundled font and icon licences. All sample sentences are self-written placeholders.
 *
 * All catalog text is drawn with [OratioText], so Korean breaks only between words; the one
 * exception is the "보정 전" side of the comparison.
 *
 * Applies `safeDrawingPadding` itself and paints the paper background edge to edge.
 */
@Composable
fun DesignCatalog(initialAccent: OratioAccent, modifier: Modifier = Modifier) {
    val systemDark = isSystemInDarkTheme()
    var accent by rememberSaveable(initialAccent) { mutableStateOf(initialAccent) }
    var dark by rememberSaveable { mutableStateOf(systemDark) }
    var highContrast by rememberSaveable { mutableStateOf(false) }
    var scalePercent by rememberSaveable { mutableStateOf(100) }
    var fixLineBreaks by rememberSaveable { mutableStateOf(true) }

    OratioTheme(accent = accent, darkTheme = dark, highContrast = highContrast, prayerScale = scalePercent / 100f) {
        val theme = OratioTheme
        Box(modifier.fillMaxSize().background(theme.colors.paper)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = theme.spacing.screenHorizontal, vertical = theme.spacing.xl),
                verticalArrangement = Arrangement.spacedBy(theme.spacing.sm),
            ) {
                Header(accent, dark, highContrast, scalePercent, fixLineBreaks)

                SectionTitle("전례색 accent")
                FlowRow(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
                ) {
                    OratioAccent.entries.forEach { option ->
                        OratioChip(
                            label = accentLabel(option),
                            selected = option == accent,
                            onClick = { accent = option },
                            swatch = oratioColors(option, dark, highContrast).accent,
                        )
                    }
                }

                SectionTitle("표시 설정")
                OratioToggle("다크 모드 (밤 기도)", dark, { dark = it })
                OratioToggle("고대비 모드", highContrast, { highContrast = it })
                OratioToggle("줄바꿈 보정 (U+2060)", fixLineBreaks, { fixLineBreaks = it })
                Caption("줄바꿈 보정 토글은 타이포그래피 예문에만 적용된다. 나머지 문구는 늘 어절 단위로 줄을 바꾼다.")
                Stepper(
                    label = "기도문 배율",
                    valueText = "$scalePercent%",
                    canDecrease = scalePercent > MIN_PERCENT,
                    canIncrease = scalePercent < MAX_PERCENT,
                    onDecrease = { scalePercent = (scalePercent - STEP_PERCENT).coerceAtLeast(MIN_PERCENT) },
                    onIncrease = { scalePercent = (scalePercent + STEP_PERCENT).coerceAtMost(MAX_PERCENT) },
                )

                ComponentShowcase()
                NeutralSwatches()
                AccentSets(current = accent)
                TypeSpecimens(fixLineBreaks)
                LineBreakComparison()
                SpacingAndShapes()
                Licenses()
            }
        }
    }
}

// Prayer scale handled as integer percent so 0.1 steps never drift (0.9 + 0.1 * n).
private val MIN_PERCENT = (PrayerScale.MIN * 100).roundToInt()
private val MAX_PERCENT = (PrayerScale.MAX * 100).roundToInt()
private val STEP_PERCENT = (PrayerScale.STEP * 100).roundToInt()

private fun accentLabel(accent: OratioAccent): String = when (accent) {
    OratioAccent.Green -> "Green · 녹색"
    OratioAccent.Violet -> "Violet · 자색"
    OratioAccent.Rose -> "Rose · 장미색"
    OratioAccent.Gold -> "Gold · 금색"
    OratioAccent.Red -> "Red · 홍색"
}

@Composable
private fun Header(accent: OratioAccent, dark: Boolean, highContrast: Boolean, scalePercent: Int, fixLineBreaks: Boolean) {
    val theme = OratioTheme
    OratioText("Oratio 디자인 카탈로그", style = theme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    Caption("검증용 하네스입니다. 제품 화면이 아니며, 예문은 모두 직접 쓴 자리표시 문장입니다.")
    OratioCard(Modifier.fillMaxWidth()) {
        OratioText("현재 색: ${accentLabel(accent)}", style = theme.typography.bodyLarge)
        OratioText(
            listOf(
                if (dark) "다크" else "라이트",
                if (highContrast) "고대비" else "기본 대비",
                "기도문 배율 $scalePercent%",
                "줄바꿈 보정 ${if (fixLineBreaks) "켜짐" else "꺼짐"}",
            ).joinToString(" · "),
            style = theme.typography.bodyMedium,
            color = theme.colors.inkMuted,
        )
    }
}

@Composable
private fun NeutralSwatches() {
    val theme = OratioTheme
    val c = theme.colors
    SectionTitle("Neutral 토큰")
    Caption(if (c.isHighContrast) "고대비: inkMuted→ink, inkSubtle→inkMuted, line→inkSubtle 값으로 바뀐다." else "대비는 paper 기준.")
    listOf(
        Triple("paper", c.paper, "배경"),
        Triple("paperRaised", c.paperRaised, "카드·시트"),
        Triple("paperSunken", c.paperSunken, "그룹 배경"),
        Triple("line", c.line, "장식 구분선 전용"),
        Triple("ink", c.ink, "본문"),
        Triple("inkMuted", c.inkMuted, "보조 텍스트"),
        Triple("inkSubtle", c.inkSubtle, "비활성·경계 전용 (텍스트 금지)"),
    ).forEach { (name, color, usage) ->
        Row(
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm),
        ) {
            Swatch(color)
            Column(Modifier.weight(1f)) {
                OratioText("$name · $usage", style = theme.typography.label)
                OratioText(
                    "${color.hex()} · paper 대비 ${formatRatio(contrastRatio(color, c.paper))}",
                    style = theme.typography.caption,
                    color = c.inkMuted,
                )
            }
        }
    }
}

@Composable
private fun AccentSets(current: OratioAccent) {
    val theme = OratioTheme
    val base = theme.colors
    SectionTitle("Accent 세트")
    Caption("라이트 모드에서 accent 글자를 paperSunken 위에 쓰지 않는다 (Rose 4.45, Gold 4.32:1).")
    OratioAccent.entries.forEach { accent ->
        val c = oratioColors(accent, base.isDark, base.isHighContrast)
        OratioCard(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) {
            OratioText(
                accentLabel(accent) + if (accent == current) " (현재)" else "",
                style = theme.typography.label,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(theme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(theme.spacing.xs),
            ) {
                ContrastSample("onAccent", content = c.onAccent, surface = c.accent)
                ContrastSample("onAccentContainer", content = c.onAccentContainer, surface = c.accentContainer)
                ContrastSample("accent / paper", content = c.accent, surface = c.paper)
                ContrastSample("accent / paperRaised", content = c.accent, surface = c.paperRaised)
            }
            Caption("accent ${c.accent.hex()} · container ${c.accentContainer.hex()} · onAccent ${c.onAccent.hex()}")
        }
    }
}

private class Specimen(
    val name: String,
    val spec: String,
    val sample: String,
    val style: (OratioTypography) -> TextStyle,
)

private val Specimens = listOf(
    Specimen("prayerDisplay", "Serif SemiBold 28/40 · 배율 적용", "아침을 여는 감사") { it.prayerDisplay },
    Specimen(
        "prayerBody",
        "Serif Regular 20/34 · 배율 적용",
        "고요한 마음으로 오늘 하루를 시작하며, 받은 것들을 하나씩 떠올려 감사를 드립니다.",
    ) { it.prayerBody },
    Specimen("prayerResponse", "Serif SemiBold 20/34 · 배율 적용", "응답: 함께 고요히 마음을 모읍니다.") { it.prayerResponse },
    Specimen("rubric", "Sans Regular 14/20 · inkMuted · 배율 적용", "(모두 잠시 침묵하며 숨을 고른다)") { it.rubric },
    Specimen("titleLarge", "Sans SemiBold 22/30", "오늘의 기도") { it.titleLarge },
    Specimen("titleMedium", "Sans SemiBold 18/26", "이번 주 기록") { it.titleMedium },
    Specimen("bodyLarge", "Sans Regular 17/26", "알림 시간을 바꾸면 내일부터 적용됩니다.") { it.bodyLarge },
    Specimen("bodyMedium", "Sans Regular 15/22", "기록은 이 기기에만 저장됩니다.") { it.bodyMedium },
    Specimen("label", "Sans Medium 13/18", "시작하기") { it.label },
    Specimen("caption", "Sans Regular 12/16", "3분 전 · 2026년 10월 2일") { it.caption },
)

@Composable
private fun TypeSpecimens(fixLineBreaks: Boolean) {
    val theme = OratioTheme
    SectionTitle("타이포그래피")
    Caption("기도문 스타일만 기도문 배율(${formatOneDecimal(theme.prayerScale)}×)을 따르고, UI 스타일은 시스템 글꼴 배율만 따른다.")
    Specimens.forEach { specimen ->
        val style = specimen.style(theme.typography)
        Column(Modifier.fillMaxWidth()) {
            Caption(
                "${specimen.name} · ${specimen.spec} → " +
                    "${formatOneDecimal(style.fontSize.value)}/${formatOneDecimal(style.lineHeight.value)}sp",
            )
            OratioText(specimen.sample, style, keepKoreanWords = fixLineBreaks)
        }
    }
    Caption("굵기 확인 (CMP-8542: iOS에서도 굵기 차이가 보여야 한다)")
    val serif = theme.typography.prayerBody
    val sans = theme.typography.bodyLarge
    OratioCard(Modifier.fillMaxWidth()) {
        OratioText("Serif Regular 가나다 Aa 123", style = serif.copy(fontWeight = FontWeight.Normal))
        OratioText("Serif SemiBold 가나다 Aa 123", style = serif.copy(fontWeight = FontWeight.SemiBold))
        OratioText("Sans Regular 가나다 Aa 123", style = sans.copy(fontWeight = FontWeight.Normal))
        OratioText("Sans Medium 가나다 Aa 123", style = sans.copy(fontWeight = FontWeight.Medium))
        OratioText("Sans SemiBold 가나다 Aa 123", style = sans.copy(fontWeight = FontWeight.SemiBold))
    }
}

private const val ComparisonParagraph =
    "저녁 바람이 창문을 두드리면 하루 동안 마음에 쌓인 걱정을 하나씩 내려놓고, " +
        "고마웠던 순간들을 천천히 떠올리며 조용히 숨을 고릅니다. " +
        "내일도 서로를 너그럽게 바라볼 수 있기를 바랍니다."

private const val LongWordSample = "기도시간알림설정화면에서한번에길게이어쓴어절도넘치지않는지확인합니다 그다음 어절"

@Composable
private fun LineBreakComparison() {
    val theme = OratioTheme
    val style = theme.typography.prayerBody
    SectionTitle("줄바꿈 비교")
    Caption("같은 문단을 보정 전/후로 표시한다. 보정 후에는 어절(공백) 경계에서만 줄이 바뀌어야 한다.")
    OratioCard(Modifier.fillMaxWidth()) {
        Caption("보정 전 (원문)")
        OratioText(ComparisonParagraph, style, keepKoreanWords = false)
    }
    OratioCard(Modifier.fillMaxWidth()) {
        Caption("보정 후 (U+2060)")
        OratioText(ComparisonParagraph, style)
    }
    OratioCard(Modifier.fillMaxWidth()) {
        Caption("긴 어절 (보정 후) — 한 줄보다 긴 어절이 잘리거나 넘치지 않는지 확인")
        OratioText(LongWordSample, style)
    }
}

@Composable
private fun SpacingAndShapes() {
    val theme = OratioTheme
    val s = theme.spacing
    SectionTitle("간격 (4pt 그리드)")
    listOf(
        "xxs" to s.xxs, "xs" to s.xs, "sm" to s.sm, "md" to s.md,
        "lg · 화면 여백" to s.lg, "xl" to s.xl, "xxl" to s.xxl, "xxxl · 터치 영역" to s.xxxl,
    ).forEach { (name, value) -> SpacingBar(name, value) }

    SectionTitle("모양 · 테두리")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(s.sm),
        verticalArrangement = Arrangement.spacedBy(s.sm),
    ) {
        listOf(
            "small 8" to theme.shapes.small,
            "medium 12 · 카드" to theme.shapes.medium,
            "large 20 · 시트" to theme.shapes.large,
            "pill" to theme.shapes.pill,
        ).forEach { (name, shape) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(width = 96.dp, height = 56.dp)
                        .background(theme.colors.paperRaised, shape)
                        .border(OratioElevation.CardBorder, theme.colors.inkSubtle, shape),
                )
                Caption(name)
            }
        }
    }
    OratioCard(Modifier.fillMaxWidth()) {
        OratioText("카드: medium 모양 + line 1dp 테두리, 그림자 없음", style = theme.typography.bodyMedium)
        Caption("그림자는 시트·다이얼로그에만 쓴다.")
    }
}

@Composable
private fun SpacingBar(name: String, value: Dp) {
    val theme = OratioTheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.sm),
    ) {
        OratioText("${formatOneDecimal(value.value).removeSuffix(".0")}dp", style = theme.typography.label, modifier = Modifier.width(48.dp))
        Box(Modifier.width(value).height(12.dp).background(theme.colors.accent))
        Caption(name)
    }
}

@Composable
private fun Licenses() {
    val theme = OratioTheme
    val lines by produceState<List<String>?>(initialValue = null) {
        // Each source is read on its own, so one missing file never hides the others.
        val fonts = readOrReport("글꼴") {
            readFontLicenses().map { license ->
                val copyright = license.text.lineSequence().firstOrNull { "Copyright" in it || "©" in it }?.trim()
                "${license.fontName} — OFL 1.1 · ${license.text.length}자\n${copyright.orEmpty()}"
            }
        }
        val icons = readOrReport("아이콘") {
            readIconLicense().let { text ->
                listOf("Material Symbols 아이콘 — ${text.lineSequence().firstOrNull { it.isNotBlank() }?.trim()} · ${text.length}자")
            }
        }
        value = fonts + icons
    }
    SectionTitle("폰트·아이콘 라이선스 (앱과 함께 배포)")
    OratioCard(Modifier.fillMaxWidth()) {
        val current = lines
        if (current == null) {
            Caption("읽는 중…")
        } else {
            current.forEach { OratioText(it, style = theme.typography.bodyMedium) }
        }
    }
}

private suspend fun readOrReport(what: String, read: suspend () -> List<String>): List<String> = try {
    read()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    listOf("$what 라이선스 파일을 읽지 못했습니다: ${e.message}")
}
