package com.soo.oratio.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.em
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

    /** 이 배율부터 기도문 행간을 [TIGHT_LINE_RATIO]배로 줄인다. */
    const val TIGHT_LINE_FROM: Float = 1.5f

    /** 큰 배율에서의 기도문 행간(글자 크기 대비). 평소 본문은 1.7배다. */
    const val TIGHT_LINE_RATIO: Float = 1.5f

    /** [scale]을 [MIN]..[MAX]로 제한하며, NaN이면 [DEFAULT]로 되돌린다. */
    fun coerce(scale: Float): Float = if (scale.isNaN()) DEFAULT else scale.coerceIn(MIN, MAX)
}

/**
 * docs/03 §4-2의 글자 스타일. 모두 Pretendard다(2026-10-11 Serene Tech 개편으로 명조를 뺐다).
 *
 * - 제목 스타일([prayerDisplay], [titleLarge], [titleMedium])만 자간을 조금 좁힌다. 본문 자간은 0이다(KRDS).
 * - 기도문 스타일([prayerDisplay], [prayerBody], [prayerResponse], [rubric])은 글자 크기와 줄 높이에
 *   테마의 기도문 배율(0.9–2.0)을 곱한다. UI 스타일은 시스템 글자 배율만 따른다(평범한 `sp`다).
 * - 스타일은 기본 글자색을 가진다(ink. rubric = inkMuted이며, 고대비 모드에서는 ink다).
 *   그래서 `BasicText(text, style = …)`가 추가 인자 없이도 두 테마에서 읽힌다.
 * - 모든 스타일에 `ko-KR`을 붙인다(스크린 리더 언어와 CJK 글리프 선택).
 */
@Immutable
class OratioTypography internal constructor(
    /** SemiBold 28/36, 자간 −0.025em — 기도문 제목. */
    val prayerDisplay: TextStyle,
    /** Regular 20/34 — 기도문 본문. */
    val prayerBody: TextStyle,
    /** SemiBold 20/34 — 응답(색만이 아니라 굵기로도 구별한다). */
    val prayerResponse: TextStyle,
    /** Regular 14/20, inkMuted — 기도문 안의 지시문. */
    val rubric: TextStyle,
    /** SemiBold 24/32, 자간 −0.02em — 화면 제목. */
    val titleLarge: TextStyle,
    /** SemiBold 18/26, 자간 −0.01em — 섹션과 카드 제목. */
    val titleMedium: TextStyle,
    /** Regular 17/26 — UI 본문. */
    val bodyLarge: TextStyle,
    /** Regular 15/22 — UI 본문. */
    val bodyMedium: TextStyle,
    /** SemiBold 13/18 — 버튼, 칩, 배지. */
    val label: TextStyle,
    /** Regular 13/18 — 메타데이터(고령 사용자를 위해 12에서 키웠다). */
    val caption: TextStyle,
)

private val KoreanLocale = LocaleList("ko-KR")

/**
 * 기도문 배율이 [PrayerScale.TIGHT_LINE_FROM] 이상이면 행간을 글자 크기의 [PrayerScale.TIGHT_LINE_RATIO]배까지 줄인다.
 * 글자가 커질수록 넓은 행간은 오히려 읽기를 늦춘다(고령 독자 임계 크기 연구, docs/03 §4-3).
 */
internal fun prayerLineHeight(size: Float, lineHeight: Float, scale: Float): Float =
    if (scale >= PrayerScale.TIGHT_LINE_FROM) minOf(lineHeight, size * PrayerScale.TIGHT_LINE_RATIO) else lineHeight

internal fun oratioTypography(
    sans: FontFamily,
    ink: Color,
    inkMuted: Color,
    prayerScale: Float,
): OratioTypography {
    val scale = PrayerScale.coerce(prayerScale)

    fun style(weight: FontWeight, size: Float, lineHeight: Float, color: Color, factor: Float, tracking: Float) =
        TextStyle(
            color = color,
            fontSize = (size * factor).sp,
            fontWeight = weight,
            fontFamily = sans,
            lineHeight = (lineHeight * factor).sp,
            letterSpacing = tracking.em,
            localeList = KoreanLocale,
        )

    fun prayer(weight: FontWeight, size: Float, lineHeight: Float, color: Color = ink, tracking: Float = 0f) =
        style(weight, size, prayerLineHeight(size, lineHeight, scale), color, scale, tracking)

    fun ui(weight: FontWeight, size: Float, lineHeight: Float, tracking: Float = 0f) =
        style(weight, size, lineHeight, ink, factor = 1f, tracking)

    return OratioTypography(
        prayerDisplay = prayer(FontWeight.SemiBold, 28f, 36f, tracking = -0.025f),
        prayerBody = prayer(FontWeight.Normal, 20f, 34f),
        prayerResponse = prayer(FontWeight.SemiBold, 20f, 34f),
        rubric = prayer(FontWeight.Normal, 14f, 20f, color = inkMuted),
        titleLarge = ui(FontWeight.SemiBold, 24f, 32f, tracking = -0.02f),
        titleMedium = ui(FontWeight.SemiBold, 18f, 26f, tracking = -0.01f),
        bodyLarge = ui(FontWeight.Normal, 17f, 26f),
        bodyMedium = ui(FontWeight.Normal, 15f, 22f),
        label = ui(FontWeight.SemiBold, 13f, 18f),
        caption = ui(FontWeight.Normal, 13f, 18f),
    )
}
