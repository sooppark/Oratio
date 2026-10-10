package com.soo.oratio.core.designsystem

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

    /** 이 배율부터 기도문 행간을 [TIGHT_LINE_RATIO]배로 줄인다. */
    const val TIGHT_LINE_FROM: Float = 1.5f

    /** 큰 배율에서의 기도문 행간(글자 크기 대비). 평소 본문은 1.7배다. */
    const val TIGHT_LINE_RATIO: Float = 1.5f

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

/**
 * 기도문 배율이 [PrayerScale.TIGHT_LINE_FROM] 이상이면 행간을 글자 크기의 [PrayerScale.TIGHT_LINE_RATIO]배까지 줄인다.
 * 글자가 커질수록 넓은 행간은 오히려 읽기를 늦춘다(고령 독자 임계 크기 연구, docs/03 §4-3).
 */
internal fun prayerLineHeight(size: Float, lineHeight: Float, scale: Float): Float =
    if (scale >= PrayerScale.TIGHT_LINE_FROM) minOf(lineHeight, size * PrayerScale.TIGHT_LINE_RATIO) else lineHeight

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
        style(family, weight, size, prayerLineHeight(size, lineHeight, scale), color, scale)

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
