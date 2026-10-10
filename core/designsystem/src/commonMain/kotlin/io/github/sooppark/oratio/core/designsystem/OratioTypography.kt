package io.github.sooppark.oratio.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.sp

/**
 * 앱 안 기도문 글자 배율(docs/03 §4-3). 시스템 글자 배율 위에 기도문 스타일에만 곱한다.
 * 기도문 크기 = 시스템 글자 배율 × 기도문 배율.
 */
object PrayerScale {
    const val MIN: Float = 0.9f
    const val MAX: Float = 2.0f
    const val DEFAULT: Float = 1.0f
    const val STEP: Float = 0.1f

    /** [scale]을 [MIN]..[MAX]로 제한하며, NaN이면 [DEFAULT]로 되돌린다. */
    fun coerce(scale: Float): Float = if (scale.isNaN()) DEFAULT else scale.coerceIn(MIN, MAX)
}

/**
 * docs/03 §4-2의 글자 스타일. 세리프 = Noto Serif KR, 산세리프 = Pretendard.
 *
 * - 기도문 스타일([prayerDisplay], [prayerBody], [prayerResponse], [rubric])은 글자 크기와 줄 높이에
 *   테마의 기도문 배율(0.9–2.0)을 곱한다. UI 스타일은 시스템 글자 배율만 따른다(평범한 `sp`다).
 * - 스타일은 기본 글자색을 가진다(ink. rubric = inkMuted이며, 고대비 모드에서는 ink다).
 *   그래서 `BasicText(text, style = …)`가 추가 인자 없이도 두 테마에서 읽힌다.
 * - 모든 스타일에 `ko-KR`을 붙인다(스크린 리더 언어와 CJK 글리프 선택).
 */
@Immutable
class OratioTypography internal constructor(
    /** 세리프 SemiBold 28/40 — 기도문 제목. */
    val prayerDisplay: TextStyle,
    /** 세리프 Regular 20/34 — 기도문 본문. */
    val prayerBody: TextStyle,
    /** 세리프 SemiBold 20/34 — 응답(색만이 아니라 굵기로도 구별한다). */
    val prayerResponse: TextStyle,
    /** 산세리프 Regular 14/20, inkMuted — 기도문 안의 지시문. */
    val rubric: TextStyle,
    /** 산세리프 SemiBold 22/30 — 화면 제목. */
    val titleLarge: TextStyle,
    /** 산세리프 SemiBold 18/26 — 섹션과 카드 제목. */
    val titleMedium: TextStyle,
    /** 산세리프 Regular 17/26 — UI 본문. */
    val bodyLarge: TextStyle,
    /** 산세리프 Regular 15/22 — UI 본문. */
    val bodyMedium: TextStyle,
    /** 산세리프 Medium 13/18 — 버튼, 칩. */
    val label: TextStyle,
    /** 산세리프 Regular 12/16 — 메타데이터. */
    val caption: TextStyle,
)

private val KoreanLocale = LocaleList("ko-KR")

internal fun oratioTypography(
    serif: FontFamily,
    sans: FontFamily,
    ink: Color,
    inkMuted: Color,
    prayerScale: Float,
): OratioTypography {
    val scale = PrayerScale.coerce(prayerScale)

    fun style(family: FontFamily, weight: FontWeight, size: Float, lineHeight: Float, color: Color, factor: Float) =
        TextStyle(
            color = color,
            fontSize = (size * factor).sp,
            fontWeight = weight,
            fontFamily = family,
            lineHeight = (lineHeight * factor).sp,
            localeList = KoreanLocale,
        )

    fun prayer(family: FontFamily, weight: FontWeight, size: Float, lineHeight: Float, color: Color = ink) =
        style(family, weight, size, lineHeight, color, scale)

    fun ui(weight: FontWeight, size: Float, lineHeight: Float) =
        style(sans, weight, size, lineHeight, ink, factor = 1f)

    return OratioTypography(
        prayerDisplay = prayer(serif, FontWeight.SemiBold, 28f, 40f),
        prayerBody = prayer(serif, FontWeight.Normal, 20f, 34f),
        prayerResponse = prayer(serif, FontWeight.SemiBold, 20f, 34f),
        rubric = prayer(sans, FontWeight.Normal, 14f, 20f, color = inkMuted),
        titleLarge = ui(FontWeight.SemiBold, 22f, 30f),
        titleMedium = ui(FontWeight.SemiBold, 18f, 26f),
        bodyLarge = ui(FontWeight.Normal, 17f, 26f),
        bodyMedium = ui(FontWeight.Normal, 15f, 22f),
        label = ui(FontWeight.Medium, 13f, 18f),
        caption = ui(FontWeight.Normal, 12f, 16f),
    )
}
